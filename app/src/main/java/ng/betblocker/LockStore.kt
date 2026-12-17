package ng.betblocker

import android.content.Context

// Locks cannot be lifted early. They can only be extended.
object LockStore {
    const val HOUR = 60L * 60 * 1000
    const val DAY = 24L * HOUR
    const val MIN_DAYS = 30L
    private const val SITE_PREFIX = "site:"

    private fun prefs(c: Context) =
        c.getSharedPreferences("locks", Context.MODE_PRIVATE)

    private fun now(c: Context): Long = TrustedClock.now(c)

    fun siteId(brand: String): String = SITE_PREFIX + brand

    fun allIds(): List<String> =
        Blocklist.brands.flatMap { listOf(it.name, siteId(it.name)) }

    // Groups that are only locked when the person chooses them (not by Protect me now or Lock all).
    private val OPTIONAL = setOf("Live scores and tips (optional)")

    fun includeOptional(c: Context): Boolean = prefs(c).getBoolean("include_optional", false)

    fun setIncludeOptional(c: Context, on: Boolean) {
        prefs(c).edit().putBoolean("include_optional", on).apply()
    }

    private fun lockableBrands(c: Context) =
        if (includeOptional(c)) Blocklist.brands else Blocklist.brands.filter { it.name !in OPTIONAL }

    fun appIds(): List<String> = Blocklist.brands.map { it.name }

    fun siteIds(): List<String> = Blocklist.brands.map { siteId(it.name) }

    fun display(id: String): String =
        if (id.startsWith(SITE_PREFIX)) id.removePrefix(SITE_PREFIX) + " (websites)"
        else "$id (apps)"

    fun endTime(c: Context, brand: String): Long =
        prefs(c).getLong("app_$brand", 0L)

    fun remainingMs(c: Context, brand: String): Long =
        maxOf(0L, endTime(c, brand) - now(c))

    fun isLocked(c: Context, brand: String): Boolean =
        remainingMs(c, brand) > 0

    fun anyLocked(c: Context): Boolean {
        val t = now(c)
        val p = prefs(c)
        return allIds().any { id -> p.getLong("app_$id", 0L) > t } ||
            masterEnd(c) > t
    }

    fun anySiteLocked(c: Context): Boolean =
        Blocklist.brands.any { isLocked(c, siteId(it.name)) }

    fun lockedSiteDomains(c: Context): List<String> =
        Blocklist.brands
            .filter { isLocked(c, siteId(it.name)) }
            .flatMap { it.domains }

    // Brand names (6+ letters) of brands whose websites are locked. Mirror sites such as
    // melbet-org.com are caught by the name, even when the exact address is not in any list.
    private val TOO_COMMON = setOf("winner", "mylotto", "worldofsport", "casinoplus", "topbet", "sunbet", "easybet", "playbet", "interbet", "scorebet")

    fun lockedSiteKeywords(c: Context): List<String> =
        Blocklist.brands
            .filter { isLocked(c, siteId(it.name)) }
            .flatMap { it.keywords }
            .filter { it.length >= 6 && it !in TOO_COMMON }

    fun lockedForMs(c: Context, brand: String): Long {
        val s = prefs(c).getLong("start_$brand", 0L)
        return if (s == 0L) 0L else maxOf(0L, now(c) - s)
    }

    // Starts from now, or adds on top of an existing lock. Never shortens.
    fun lockForMs(c: Context, brand: String, ms: Long) {
        if (ms <= 0) return
        val t = now(c)
        val end = endTime(c, brand)
        val e = prefs(c).edit()
        if (end <= t) e.putLong("start_$brand", t)
        e.putLong("app_$brand", maxOf(t, end) + ms)
        e.apply()
    }

    // Makes sure this lock lasts at least until the given time. Never shortens.
    private fun lockUntil(c: Context, id: String, until: Long, t: Long) {
        val end = endTime(c, id)
        if (end >= until) return
        val e = prefs(c).edit()
        if (end <= t) e.putLong("start_$id", t)
        e.putLong("app_$id", until)
        e.apply()
    }

    // ---- Master lock: "Protect me now" and the Lock All buttons ----

    // End of the master lock. Anything new that appears is locked until then.
    fun masterEnd(c: Context): Long = prefs(c).getLong("master_end", 0L)

    fun masterActive(c: Context): Boolean = masterEnd(c) > now(c)

    fun masterRemainingMs(c: Context): Long = maxOf(0L, masterEnd(c) - now(c))

    // Locks every app and website brand for the given time (minimum 30 days, or 1 hour to add).
    // Returns false when the time is too short.
    fun protectEverything(c: Context, ms: Long): Boolean {
        val min = if (masterActive(c)) HOUR else MIN_DAYS * DAY
        if (ms < min) return false
        val t = now(c)
        val until = maxOf(t, masterEnd(c)) + ms
        prefs(c).edit().putLong("master_end", until).apply()
        applyMaster(c)
        return true
    }

    fun lockAllApps(c: Context, ms: Long): Boolean {
        if (ms < MIN_DAYS * DAY) return false
        val t = now(c)
        val until = t + ms
        lockableBrands(c).forEach { lockUntil(c, it.name, until, t) }
        return true
    }

    fun lockAllSites(c: Context, ms: Long): Boolean {
        if (ms < MIN_DAYS * DAY) return false
        val t = now(c)
        val until = t + ms
        lockableBrands(c).forEach { lockUntil(c, siteId(it.name), until, t) }
        return true
    }

    // Brands added later (new list entries, custom entries) are locked until the master end.
    // Called by the background guard and when the app opens.
    fun applyMaster(c: Context) {
        val until = masterEnd(c)
        val t = now(c)
        if (until <= t) return
        lockableBrands(c).forEach {
            lockUntil(c, it.name, until, t)
            lockUntil(c, siteId(it.name), until, t)
        }
    }

    fun longestSiteRemainingMs(c: Context): Long =
        siteIds().maxOfOrNull { remainingMs(c, it) } ?: 0L

    // Counts used by the Home dashboard.
    fun lockedAppBrands(c: Context): Int = appIds().count { isLocked(c, it) }

    fun lockedSiteBrands(c: Context): Int = siteIds().count { isLocked(c, it) }
}
