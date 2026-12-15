package ng.betblocker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// Runs after the phone restarts and after the app is updated, so protection comes back by itself.
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try {
            Guard.start(context)
            LockStore.applyMaster(context)
            SiteFilterService.ensureRunning(context)
        } catch (e: Exception) {
        }
    }
}
