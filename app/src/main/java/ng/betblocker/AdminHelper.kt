package ng.betblocker

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings

object AdminHelper {
    private fun component(c: Context) = ComponentName(c, AdminReceiver::class.java)

    private fun dpm(c: Context) =
        c.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

    fun isActive(c: Context): Boolean = dpm(c).isAdminActive(component(c))

    fun requestIntent(c: Context): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component(c))
            .putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "This stops AUCTIFEX Bet Blocker from being uninstalled while a lock is active. " +
                    "It lets go by itself when no lock is active."
            )

    fun securitySettingsIntent(): Intent =
        Intent(Settings.ACTION_SECURITY_SETTINGS)

    // Gives up admin rights when nothing is locked, so the app can be removed freely.
    fun releaseIfIdle(c: Context) {
        if (isActive(c) && !LockStore.anyLocked(c)) {
            try {
                dpm(c).removeActiveAdmin(component(c))
            } catch (e: Exception) {
            }
        }
    }
}