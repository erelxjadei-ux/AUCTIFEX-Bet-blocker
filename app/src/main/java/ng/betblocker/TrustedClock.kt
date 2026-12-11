package ng.betblocker

import android.content.Context
import android.os.SystemClock
import android.provider.Settings

// A clock that ignores the phone's date and time settings.
// While the phone stays on it counts real elapsed time.
// After a restart it does NOT trust the phone's date. It holds the last
// trusted time and only moves forward when InternetTime confirms the real time.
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

        val restarted = boot != savedBoot || elapsed < savedElapsed
        val result = when {
            savedTrusted == 0L -> wall
            restarted -> savedTrusted
            else -> savedTrusted + (elapsed - savedElapsed)
        }
        p.edit()
            .putLong("trusted", result)
            .putLong("elapsed", elapsed)
            .putInt("boot", boot)
            .apply()
        return result
    }

    // Called only with a time confirmed by the internet. Moves the clock forward, never back.
    @Synchronized
    fun raiseTo(c: Context, confirmed: Long) {
        val cur = now(c)
        if (confirmed > cur) {
            prefs(c).edit().putLong("trusted", confirmed).apply()
        }
    }
}