package ng.betblocker

import android.content.Context
import org.json.JSONArray

/** Recent DNS hostnames observed by the local website filter. Never uploaded. */
object DomainHistory {
    private const val MAX = 100
    private fun prefs(c: Context) = c.getSharedPreferences("domain_history", Context.MODE_PRIVATE)

    fun load(c: Context): List<String> = try {
        val a = JSONArray(prefs(c).getString("items", "[]") ?: "[]")
        (0 until a.length()).map { a.getString(it) }.distinct()
    } catch (_: Exception) { emptyList() }

    fun record(c: Context, host: String) {
        val h = host.trim().lowercase().trimEnd('.')
        if (h.length !in 4..253 || !h.contains('.') || h == "localhost") return
        val old = load(c).filterNot { it == h }
        val a = JSONArray()
        (listOf(h) + old).take(MAX).forEach { a.put(it) }
        prefs(c).edit().putString("items", a.toString()).apply()
    }

    fun clear(c: Context) {
        prefs(c).edit().remove("items").apply()
    }
}