package ng.betblocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

class BlockerService : AccessibilityService() {
    private var lastBlockAt = 0L
    private var lastBlockedBrand = ""
    private var lastGuardAt = 0L
    private val handler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        // Keep the service subscribed to both app switches and window changes.
        serviceInfo = serviceInfo.apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_WINDOWS_CHANGED
            notificationTimeout = 75
        }
    }

    private fun labelOf(pkg: String): String =
        try {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(pkg, 0)
            ).toString()
        } catch (_: Exception) {
            ""
        }

    private fun isSystemScreen(pkg: String): Boolean =
        pkg.contains("settings") || pkg.contains("permissioncontroller")

    private fun collectText(node: AccessibilityNodeInfo?, sb: StringBuilder, depth: Int) {
        if (node == null || depth > 30) return
        node.text?.let { sb.append(it).append(' ') }
        node.contentDescription?.let { sb.append(it).append(' ') }
        for (i in 0 until node.childCount) {
            collectText(node.getChild(i), sb, depth + 1)
        }
    }

    // While a lock is active, settings screens that show this app are closed.
    private fun guardCheck() {
        if (!LockStore.anyLocked(this) || !AdminHelper.isActive(this)) return
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString()?.lowercase() ?: return
        if (!isSystemScreen(pkg)) return

        val sb = StringBuilder()
        collectText(root, sb, 0)
        val text = sb.toString().lowercase()
        if (!text.contains("auctifex")) return

        // Allow VPN settings while the website filter is off.
        if (text.contains("vpn") && !SiteFilterService.isRunning) return

        val now = System.currentTimeMillis()
        if (now - lastGuardAt < 1500) return
        lastGuardAt = now
        performGlobalAction(GLOBAL_ACTION_HOME)
        Toast.makeText(
            this,
            "AUCTIFEX Bet Blocker is protecting your locks",
            Toast.LENGTH_LONG
        ).show()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) return

        val pkg = event.packageName?.toString()?.lowercase() ?: return
        if (pkg == packageName.lowercase()) return

        val label = labelOf(pkg)
        DebugLog.record(this, pkg, label)
        AdminHelper.releaseIfIdle(this)

        if (isSystemScreen(pkg)) {
            listOf(300L, 800L, 1600L).forEach { delay ->
                handler.postDelayed({ guardCheck() }, delay)
            }
        }

        val customPackage = CustomBlockStore.isAppBlocked(this, pkg)
        val brand = if (customPackage) "Custom app: $pkg" else
            Blocklist.brands.firstOrNull { b ->
                b.matches(pkg, label) && LockStore.isLocked(this, b.name)
            }?.name ?: run {
                lastBlockedBrand = ""
                return
            }
        if (customPackage && !LockStore.isLocked(this, brand)) return

        val now = System.currentTimeMillis()
        if (brand == lastBlockedBrand && now - lastBlockAt < 1400L) return
        lastBlockedBrand = brand
        lastBlockAt = now

        showLockScreen(brand)
    }

    private fun showLockScreen(brand: String) {
        val intent = Intent(this, LockedActivity::class.java)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
            .putExtra("brand", brand)

        // Try the lock screen immediately. Waiting until after HOME can cause
        // some Android skins to drop the activity launch from an accessibility service.
        try {
            startActivity(intent)
        } catch (error: Exception) {
            DebugLog.record(this, "lock_launch_failed", error.javaClass.simpleName)
            // Fallback for devices that reject the first background launch.
            performGlobalAction(GLOBAL_ACTION_HOME)
            handler.postDelayed({
                try {
                    startActivity(intent)
                } catch (retryError: Exception) {
                    DebugLog.record(
                        this,
                        "lock_retry_failed",
                        retryError.javaClass.simpleName
                    )
                }
            }, 350L)
        }
    }

    override fun onInterrupt() {}
}