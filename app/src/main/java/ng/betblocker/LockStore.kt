package ng.betblocker

import android.content.Context

object LockStore {
    private const val DAY = 24L * 60 * 60 * 1000

    private fun prefs(c: Context) =
        c.getSharedPreferences("locks", Context.MODE_PRIVATE)

    fun endTime(c: Context, brand: String): Long =
        prefs(c).getLong("app_$brand", 0L)

    fun remainingMs(c: Context, brand: String): Long =
        maxOf(0L, endTime(c, brand) - System.currentTimeMillis())

    fun isLocked(c: Context, brand: String): Boolean =
        remainingMs(c, brand) > 0

    // Locks start from now, or are added on top of an existing lock. Never shortened.
    fun lock(c: Context, brand: String, days: Int) {
        val base = maxOf(System.currentTimeMillis(), endTime(c, brand))
        prefs(c).edit().putLong("app_$brand", base + days * DAY).apply()
    }

    fun lockedPackages(c: Context): Set<String> =
        Blocklist.brands
            .filter { isLocked(c, it.name) }
            .flatMap { it.packages }
            .map { it.lowercase() }
            .toSet()
}