package ng.betblocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class BlockerService : AccessibilityService() {
    private var lastBlockAt = 0L

    private fun labelOf(pkg: String): String =
        try {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(pkg, 0)
            ).toString()
        } catch (e: Exception) {
            ""
        }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString()?.lowercase() ?: return
        if (pkg == packageName.lowercase()) return

        val label = labelOf(pkg)
        DebugLog.record(this, pkg, label)

        val brand = Blocklist.brands.firstOrNull { b ->
            LockStore.isLocked(this, b.name) && b.matches(pkg, label)
        }?.name ?: return

        val now = System.currentTimeMillis()
        if (now - lastBlockAt < 800) return
        lastBlockAt = now

        performGlobalAction(GLOBAL_ACTION_HOME)
        Handler(Looper.getMainLooper()).postDelayed({
            val intent = Intent(this, LockedActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("brand", brand)
            startActivity(intent)
        }, 250)
    }

    override fun onInterrupt() {}
}