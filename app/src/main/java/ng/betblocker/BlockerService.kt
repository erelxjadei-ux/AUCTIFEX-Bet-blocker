package ng.betblocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

class BlockerService : AccessibilityService() {
    companion object {
        // True only while Android has really connected this service (not just the settings switch).
        @Volatile
        var connected = false
    }

    private val poller = object : Runnable {
        override fun run() {
            try {
                checkForeground()
            } catch (e: Exception) {
            }
            handler.postDelayed(this, 2000)
        }
    }

    private var lastBlockAt = 0L
    private var lastGuardAt = 0L
    private val handler = Handler(Looper.getMainLooper())

    private fun labelOf(pkg: String): String =
        try {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(pkg, 0)
            ).toString()
        } catch (e: Exception) {
            ""
        }

    private fun isSystemScreen(pkg: String): Boolean =
        pkg.contains("settings") || pkg.contains("permissioncontroller") || pkg.contains("vpndialogs")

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
        // Lets you open VPN settings while the website filter is off.
        if (text.contains("vpn") && (!SiteFilterService.isRunning || VpnGuard.windowOpen(this))) return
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

    // Blocks the app on screen if it belongs to a locked brand.
    private fun blockIfLocked(pkg: String) {
        if (pkg == packageName.lowercase()) return
        if (isSystemScreen(pkg)) return
        val label = labelOf(pkg)
        val brand = Blocklist.brands.firstOrNull { b ->
            b.matches(pkg, label) && LockStore.isLocked(this, b.name)
        }?.name ?: return

        val now = System.currentTimeMillis()
        if (now - lastBlockAt < 800) return
        lastBlockAt = now

        performGlobalAction(GLOBAL_ACTION_HOME)
        handler.postDelayed({
            val intent = Intent(this, LockedActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("brand", brand)
            startActivity(intent)
        }, 250)
    }

    // Backup check every 2 seconds, in case Android skips a screen-change event.
    private fun checkForeground() {
        if (!LockStore.anyLocked(this)) return
        val pkg = rootInActiveWindow?.packageName?.toString()?.lowercase() ?: return
        if (isSystemScreen(pkg)) guardCheck()
        blockIfLocked(pkg)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        connected = true
        handler.removeCallbacks(poller)
        handler.postDelayed(poller, 2000)
        try {
            Guard.start(this)
            LockStore.applyMaster(this)
        } catch (e: Exception) {
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        connected = false
        handler.removeCallbacks(poller)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        connected = false
        handler.removeCallbacks(poller)
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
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

        blockIfLocked(pkg)
    }

    override fun onInterrupt() {}
}