package ng.betblocker

import android.content.Context

// Keeps only the last 20 app package names and labels, nothing else.
object DebugLog {
    private fun prefs(c: Context) =
        c.getSharedPreferences("debuglog", Context.MODE_PRIVATE)

    fun load(c: Context): List<Pair<String, String>> =
        (prefs(c).getString("recent", "") ?: "")
            .split("\n")
            .filter { it.isNotBlank() }
            .map {
                val a = it.split("\t")
                a[0] to (a.getOrNull(1) ?: "")
            }

    fun record(c: Context, pkg: String, label: String) {
        val list = load(c).filter { it.first != pkg }.toMutableList()
        list.add(0, pkg to label)
        val text = list.take(20).joinToString("\n") { "${it.first}\t${it.second}" }
        prefs(c).edit().putString("recent", text).apply()
    }
}