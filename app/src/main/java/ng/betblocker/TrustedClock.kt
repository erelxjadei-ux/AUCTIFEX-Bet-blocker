package ng.betblocker

import android.content.Context
import android.os.SystemClock
import android.provider.Settings

// A clock that ignores the phone's date and time settings while the phone stays on.
object TrustedClock {
    private fun prefs(c: Context) =
        c.getSharedPreferences("clock", Context.MODE_PRIVATE)

    @Synchronized
    fun now(c: Context): Long {
        val p = prefs(c)
        val wall = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        val boot = try {
            Settings.Global.getInt(c.contentResolver, Settings.Global.BOOT_COUNT, -1)
        } catch (e: Exception) {
            -1
        }
        val savedTrusted = p.getLong("trusted", 0L)
        val savedElapsed = p.getLong("elapsed", 0L)
        val savedBoot = p.getInt("boot", -2)

        val restarted = savedTrusted == 0L || boot != savedBoot || elapsed < savedElapsed
        val result = if (restarted) {
            maxOf(wall, savedTrusted)
        } else {
            savedTrusted + (elapsed - savedElapsed)
        }
        p.edit()
            .putLong("trusted", result)
            .putLong("elapsed", elapsed)
            .putInt("boot", boot)
            .apply()
        return result
    }
}