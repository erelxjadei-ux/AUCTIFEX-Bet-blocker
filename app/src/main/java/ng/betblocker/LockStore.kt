package ng.betblocker

import android.content.Context

enum class ExitState { NONE, WAITING, APPROVED }

object LockStore {
    const val HOUR = 60L * 60 * 1000
    const val DAY = 24L * HOUR
    const val EXIT_WAIT = 36L * HOUR
    const val EXIT_FINAL = HOUR
    const val COOLDOWN = 24L * HOUR
    const val MIN_REASON = 20
    private const val SITE_PREFIX = "site:"

    private fun prefs(c: Context) =
        c.getSharedPreferences("locks", Context.MODE_PRIVATE)

    private fun now(c: Context): Long = TrustedClock.now(c)

        fun siteId(brand: String): String = SITE_PREFIX + brand

    // Strict mode: while it is on, emergency exits are disabled. It cannot be switched off early.
    fun strictUntil(c: Context): Long = prefs(c).getLong("strict_until", 0L)

    fun strictActive(c: Context): Boolean = strictUntil(c) > now(c)

    fun strictRemainingMs(c: Context): Long = maxOf(0L, strictUntil(c) - now(c))

    // Turns strict mode on (minimum 30 days) or adds time to it (minimum 1 hour). Never shortens.
    // Any waiting exit request is cancelled.
    fun enableStrict(c: Context, ms: Long): Boolean {
        val min = if (strictActive(c)) HOUR else 30L * DAY
        if (ms < min) return false
        val t = now(c)
        prefs(c).edit().putLong("strict_until", maxOf(t, strictUntil(c)) + ms).apply()
        allIds().forEach { id ->
            if (prefs(c).getLong("exit_start_$id", 0L) != 0L) clearExit(c, id)
        }
        return true
    }

    fun allIds(c: Context? = null): List<String> =
        Blocklist.brands.flatMap { listOf(it.name, siteId(it.name)) } +
            listOf(CustomBlockStore.CUSTOM_SITES_ID) +
            (c?.let { CustomBlockStore.apps(it).map { pkg -> "Custom app: $pkg" } } ?: emptyList())

    fun display(id: String): String =
        if (id.startsWith(SITE_PREFIX)) id.removePrefix(SITE_PREFIX) + " (websites)"
        else "$id (apps)"

    private fun clearExit(c: Context, brand: String) {
        prefs(c).edit()
            .remove("exit_start_$brand")
            .remove("exit_reason_$brand")
            .apply()
        ExitNotifier.cancel(c, brand)
    }

    // Finishes an exit request once its time is up, or drops it if the lock ended.
    private fun settle(c: Context, brand: String) {
        val p = prefs(c)
        val exitStart = p.getLong("exit_start_$brand", 0L)
        if (exitStart == 0L) return
        val t = now(c)
        val end = p.getLong("app_$brand", 0L)
        if (t >= exitStart + EXIT_WAIT + EXIT_FINAL) {
            p.edit().remove("app_$brand").remove("start_$brand").apply()
            clearExit(c, brand)
        } else if (end <= t) {
            clearExit(c, brand)
        }
    }

    fun endTime(c: Context, brand: String): Long {
        settle(c, brand)
        return prefs(c).getLong("app_$brand", 0L)
    }

    fun remainingMs(c: Context, brand: String): Long =
        maxOf(0L, endTime(c, brand) - now(c))

    fun isLocked(c: Context, brand: String): Boolean =
        remainingMs(c, brand) > 0

    fun anyLocked(c: Context): Boolean {
        val t = now(c)
        val p = prefs(c)
        return allIds(c).any { id ->
            if (p.getLong("exit_start_$id", 0L) != 0L) settle(c, id)
            p.getLong("app_$id", 0L) > t
        }
    }

    fun anySiteLocked(c: Context): Boolean =
        Blocklist.brands.any { isLocked(c, siteId(it.name)) } ||
            isLocked(c, CustomBlockStore.CUSTOM_SITES_ID)

    fun lockedSiteDomains(c: Context): List<String> =
        Blocklist.brands
            .filter { isLocked(c, siteId(it.name)) }
            .flatMap { it.domains } +
            CustomBlockStore.lockedCustomSites(c)

    fun lockedForMs(c: Context, brand: String): Long {
        val s = prefs(c).getLong("start_$brand", 0L)
        return if (s == 0L) 0L else maxOf(0L, now(c) - s)
    }

    // Starts from now, or adds on top of an existing lock. Never shortens.
    // Adding time also cancels any waiting exit request.
    fun lockForMs(c: Context, brand: String, ms: Long) {
        if (ms <= 0) return
        val t = now(c)
        val end = endTime(c, brand)
        val p = prefs(c)
        val e = p.edit()
        if (end <= t) e.putLong("start_$brand", t)
        e.putLong("app_$brand", maxOf(t, end) + ms)
        e.apply()
        if (p.getLong("exit_start_$brand", 0L) != 0L) clearExit(c, brand)
    }

    fun exitState(c: Context, brand: String): ExitState {
        settle(c, brand)
        val s = prefs(c).getLong("exit_start_$brand", 0L)
        if (s == 0L) return ExitState.NONE
        return if (now(c) < s + EXIT_WAIT) ExitState.WAITING else ExitState.APPROVED
    }

    fun exitReason(c: Context, brand: String): String =
        prefs(c).getString("exit_reason_$brand", "") ?: ""

    fun approvalRemainingMs(c: Context, brand: String): Long {
        val s = prefs(c).getLong("exit_start_$brand", 0L)
        return if (s == 0L) 0L else maxOf(0L, s + EXIT_WAIT - now(c))
    }

    fun releaseRemainingMs(c: Context, brand: String): Long {
        val s = prefs(c).getLong("exit_start_$brand", 0L)
        return if (s == 0L) 0L else maxOf(0L, s + EXIT_WAIT + EXIT_FINAL - now(c))
    }

    fun cooldownRemainingMs(c: Context, brand: String): Long =
        maxOf(0L, prefs(c).getLong("cooldown_$brand", 0L) - now(c))

    fun requestExit(c: Context, brand: String, reason: String): Boolean {
        val r = reason.trim()
        if (r.length < MIN_REASON) return false
        if (!isLocked(c, brand)) return false
        if (exitState(c, brand) != ExitState.NONE) return false
                if (cooldownRemainingMs(c, brand) > 0) return false
        if (strictActive(c)) return false

        val t = now(c)
        val name = display(brand)
        prefs(c).edit()
            .putLong("exit_start_$brand", t)
            .putString("exit_reason_$brand", r)
            .apply()
        addHistory(c, brand, r, t)
        ExitNotifier.schedule(
            c, brand, "approved", t + EXIT_WAIT,
            "Exit request approved",
            "$name: the lock lifts in 1 hour. You can still cancel."
        )
        ExitNotifier.schedule(
            c, brand, "released", t + EXIT_WAIT + EXIT_FINAL,
            "$name is unlocked",
            "Your lock has lifted."
        )
        return true
    }

    fun cancelExit(c: Context, brand: String) {
        if (exitState(c, brand) == ExitState.NONE) return
        clearExit(c, brand)
        prefs(c).edit().putLong("cooldown_$brand", now(c) + COOLDOWN).apply()
    }

    private fun addHistory(c: Context, brand: String, reason: String, t: Long) {
        val clean = reason.replace("\n", " ").replace("\t", " ")
        val old = prefs(c).getString("history", "") ?: ""
        val line = "$t\t$brand\t$clean"
        prefs(c).edit()
            .putString("history", if (old.isEmpty()) line else line + "\n" + old)
            .apply()
    }

    fun history(c: Context): List<Triple<Long, String, String>> =
        (prefs(c).getString("history", "") ?: "")
            .split("\n")
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val a = line.split("\t")
                if (a.size >= 3) Triple(a[0].toLongOrNull() ?: 0L, a[1], a.drop(2).joinToString(" "))
                else null
            }
}