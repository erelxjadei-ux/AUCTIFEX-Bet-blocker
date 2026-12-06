package ng.betblocker

import android.content.Context

object LockStore {
    private fun prefs(c: Context) =
        c.getSharedPreferences("locks", Context.MODE_PRIVATE)

    fun endTime(c: Context, brand: String): Long =
        prefs(c).getLong("app_$brand", 0L)

    fun remainingMs(c: Context, brand: String): Long =
        maxOf(0L, endTime(c, brand) - System.currentTimeMillis())

    fun isLocked(c: Context, brand: String): Boolean =
        remainingMs(c, brand) > 0

    // Starts from now, or adds on top of an existing lock. Never shortens.
    fun lockForMs(c: Context, brand: String, ms: Long) {
        if (ms <= 0) return
        val base = maxOf(System.currentTimeMillis(), endTime(c, brand))
        prefs(c).edit().putLong("app_$brand", base + ms).apply()
    }
}