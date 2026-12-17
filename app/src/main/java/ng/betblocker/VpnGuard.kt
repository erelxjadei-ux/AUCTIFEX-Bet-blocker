package ng.betblocker

import android.content.Context
import android.provider.Settings

// Helps keep the website filter on: detects Always-on VPN and Private DNS, and gives a short,
// limited window to open VPN settings while the filter is running.
object VpnGuard {
    private const val WINDOW_MS = 3L * 60 * 1000
    private const val CREDITS = 2

    private fun prefs(c: Context) = c.getSharedPreferences("vpnwin", Context.MODE_PRIVATE)

    private fun secure(c: Context, key: String): String? = try {
        Settings.Secure.getString(c.contentResolver, key)
    } catch (e: Exception) {
        null
    }

    // True when Android shows this app as the Always-on VPN. Some phones hide this setting.
    fun alwaysOn(c: Context): Boolean = secure(c, "always_on_vpn_app") == c.packageName

    fun lockdown(c: Context): Boolean = alwaysOn(c) && secure(c, "always_on_vpn_lockdown") == "1"

    fun privateDnsStrict(c: Context): Boolean = try {
        Settings.Global.getString(c.contentResolver, "private_dns_mode") == "hostname"
    } catch (e: Exception) {
        false
    }

    // Closes by itself as soon as Always-on VPN is detected, so VPN settings shut again.
    fun windowOpen(c: Context): Boolean {
        if (alwaysOn(c)) {
            prefs(c).edit().putLong("until", 0L).apply()
            return false
        }
        return System.currentTimeMillis() < prefs(c).getLong("until", 0L)
    }

    // Windows left. They come back only when no website is locked.
    fun creditsLeft(c: Context): Int {
        val p = prefs(c)
        // One-time refill after the VPN button was changed (windows were being used up by mistake).
        if (p.getInt("refill", 0) < 1) {
            p.edit().putInt("credits", CREDITS).putInt("refill", 1).apply()
        }
        if (!LockStore.anySiteLocked(c)) {
            p.edit().putInt("credits", CREDITS).apply()
            return CREDITS
        }
        return p.getInt("credits", CREDITS)
    }

    // Opens a 3-minute window to reach VPN settings (to set Always-on VPN).
    // Not offered once Always-on VPN is already on, and limited to 2 windows per lock period.
    fun openWindow(c: Context): Boolean {
        if (windowOpen(c)) return true
        if (!LockStore.anySiteLocked(c)) return true
        if (alwaysOn(c)) return false
        val left = creditsLeft(c)
        if (left <= 0) return false
        prefs(c).edit()
            .putInt("credits", left - 1)
            .putLong("until", System.currentTimeMillis() + WINDOW_MS)
            .apply()
        return true
    }
}
