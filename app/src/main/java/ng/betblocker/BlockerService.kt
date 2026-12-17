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

    // A long list of many apps (Apps screen, storage, cache) is not this app's own page.
    private fun isAppList(root: AccessibilityNodeInfo): Boolean {
        val own = StringBuilder()
        collectText(root, own, 0)
        val t = own.toString().lowercase()
        // This app's own pages have force stop / clear data / the service switch. Lists do not.
        val ownPage = listOf("force stop", "deactivate", "device admin", "use auctifex", "always-on vpn", "forget vpn", "disconnect")
        // A very long screen is a list of many apps, not this app's own page.
        if (t.length > 1800 && !t.contains("force stop")) return true
        return ownPage.none { t.contains(it) }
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
        // Only close screens where this app can be switched off, removed or changed.
        // Plain lists of apps (for example Apps, storage or cache screens) only show the name, so they stay usable.
        val risky = listOf(
            "force stop", "clear data", "deactivate", "device admin", "accessibility", "vpn",
            "restricted settings", "uninstall", "permissions"
        )
        if (risky.none { text.contains(it) }) return
        if (text.contains("auctifex") && isAppList(root)) return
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

    // While websites are locked, other VPN and proxy apps are closed. Android allows only one VPN,
    // so one of them would switch the website filter off.
    private fun isOtherVpnApp(pkg: String, label: String): Boolean {
        val l = label.lowercase()
        val words = listOf("vpn", "proxy", "windscribe", "psiphon", "tunnelbear", "onedotone", "wireguard", "shadowsocks", "v2ray")
        return words.any { pkg.contains(it) || l.replace(" ", "").contains(it) }
    }

    private fun blockVpnApp(pkg: String, label: String): Boolean {
        if (!LockStore.anySiteLocked(this)) return false
        if (!isOtherVpnApp(pkg, label)) return false
        val now = System.currentTimeMillis()
        if (now - lastBlockAt < 800) return true
        lastBlockAt = now
        performGlobalAction(GLOBAL_ACTION_HOME)
        handler.postDelayed({
            startActivity(
                Intent(this, LockedActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra("brand", "VPN app")
                    .putExtra("site", label.ifBlank { pkg } + " (VPN apps are closed while websites are locked)")
            )
        }, 250)
        return true
    }

    // Blocks the app on screen if it belongs to a locked brand.
    private fun blockIfLocked(pkg: String) {
        if (pkg == packageName.lowercase()) return
        if (isSystemScreen(pkg)) return
        val label = labelOf(pkg)
        if (blockVpnApp(pkg, label)) return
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

    private val urlIds = listOf(
        "url_bar", "url_field", "mozac_browser_toolbar_url_view", "url_bar_title",
        "location_bar_edit_text", "search_box_text", "address_bar_text", "toolbar_url_text"
    )

    private fun urlFrom(root: AccessibilityNodeInfo, pkg: String): String? {
        for (id in urlIds) {
            val nodes = try {
                root.findAccessibilityNodeInfosByViewId("$pkg:id/$id")
            } catch (e: Exception) {
                null
            }
            val t = nodes?.firstOrNull()?.text?.toString()
            if (!t.isNullOrBlank()) return t
        }
        // Unknown browser: look for any box whose id mentions url, address or omnibox.
        val budget = intArrayOf(400)
        return findUrlNode(root, 0, budget)
    }

    private fun findUrlNode(n: AccessibilityNodeInfo?, depth: Int, budget: IntArray): String? {
        if (n == null || depth > 14 || budget[0]-- <= 0) return null
        val id = n.viewIdResourceName?.lowercase() ?: ""
        if ((id.contains("url") || id.contains("address") || id.contains("omnibox")) &&
            !id.contains("hurl")
        ) {
            val t = n.text?.toString()
            if (!t.isNullOrBlank()) return t
        }
        for (i in 0 until n.childCount) {
            val r = findUrlNode(n.getChild(i), depth + 1, budget)
            if (r != null) return r
        }
        return null
    }

    // Backup for the website filter: if the browser is showing a blocked website
    // (for example because another VPN replaced the filter), close it.
    // The address is only compared in memory. It is never saved or sent.
    private fun checkBrowser(root: AccessibilityNodeInfo, pkg: String) {
        if (pkg == packageName.lowercase() || isSystemScreen(pkg)) return
        if (!LockStore.anySiteLocked(this)) return
        val text = urlFrom(root, pkg) ?: return
        if (text.contains(' ')) return
        val host = CustomBlockStore.cleanDomain(text)
        if (!host.contains('.') || host.length < 4) return
        if (!SiteRules.isBlocked(this, host)) return
        val now = System.currentTimeMillis()
        if (now - lastBlockAt < 800) return
        lastBlockAt = now
        performGlobalAction(GLOBAL_ACTION_HOME)
        handler.postDelayed({
            startActivity(
                Intent(this, LockedActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra("brand", host)
                    .putExtra("site", host)
            )
        }, 250)
    }

    // Backup check every 2 seconds, in case Android skips a screen-change event.
    private fun checkForeground() {
        if (!LockStore.anyLocked(this)) return
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString()?.lowercase() ?: return
        if (isSystemScreen(pkg)) guardCheck()
        blockIfLocked(pkg)
        checkBrowser(root, pkg)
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