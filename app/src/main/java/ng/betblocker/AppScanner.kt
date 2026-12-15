package ng.betblocker

import android.content.Context
import org.json.JSONArray

// Looks through the installed apps for betting apps on the list.
object AppScanner {
    private fun prefs(c: Context) = c.getSharedPreferences("scan", Context.MODE_PRIVATE)

    fun lastScan(c: Context): Long = prefs(c).getLong("last", 0L)
    fun foundCount(c: Context): Int = prefs(c).getInt("found", 0)
    fun newTotal(c: Context): Int = prefs(c).getInt("new_total", 0)

    fun foundPackages(c: Context): List<String> = try {
        val a = JSONArray(prefs(c).getString("pkgs", "[]") ?: "[]")
        (0 until a.length()).map { a.getString(it) }
    } catch (e: Exception) {
        emptyList()
    }

    // Returns the packages found for the first time in this scan.
    fun scan(c: Context): List<String> {
        val pm = c.packageManager
        val apps = try {
            pm.getInstalledApplications(0).map { it.packageName to it.loadLabel(pm).toString() }
        } catch (e: Exception) {
            return emptyList()
        }
        val found = apps.filter { a -> Blocklist.brands.any { it.matches(a.first, a.second) } }
            .map { it.first }.distinct().sorted()
        val p = prefs(c)
        val firstScan = p.getLong("last", 0L) == 0L
        val old = foundPackages(c).toSet()
        val fresh = if (firstScan) emptyList() else found.filter { it !in old }
        val arr = JSONArray()
        found.forEach { arr.put(it) }
        p.edit()
            .putString("pkgs", arr.toString())
            .putInt("found", found.size)
            .putInt("new_total", p.getInt("new_total", 0) + fresh.size)
            .putLong("last", System.currentTimeMillis())
            .apply()
        if (fresh.isNotEmpty()) {
            Alerts.show(
                c, 21, "New betting app found",
                "${fresh.size} new betting app" + (if (fresh.size == 1) " was" else "s were") +
                    " found on this phone and " + (if (fresh.size == 1) "is" else "are") + " blocked.",
                minGapMs = 60_000L
            )
        }
        return fresh
    }
}
