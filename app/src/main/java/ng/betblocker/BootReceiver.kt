package ng.betblocker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Re-checks existing protection after the phone restarts.
 * Android may still require the user to re-enable accessibility/VPN after
 * a system update or permission reset; this receiver does not bypass that.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED &&
            intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val app = context.applicationContext
        if (LockStore.anySiteLocked(app)) {
            SiteFilterService.ensureRunning(app)
        }
    }
}