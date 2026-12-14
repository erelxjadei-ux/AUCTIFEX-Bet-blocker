package ng.betblocker

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object RemoteList {
    private const val LIST_URL =
        "https://erelxjadei-ux.github.io/AUCTIFEX-Bet-blocker/blocklist.json"
    private const val EVERY_MS = 6L * 60 * 60 * 1000

    private fun file(c: Context) = File(c.filesDir, "blocklist.json")

    private fun prefs(c: Context) =
        c.getSharedPreferences("remote", Context.MODE_PRIVATE)

    fun version(c: Context): Int = prefs(c).getInt("version", 0)

    // Loads the last downloaded list when the app starts.
    fun loadSaved(c: Context) {
        try {
            // The list that came inside the app, plus the newest downloaded one.
            val all = ArrayList<Brand>()
            try {
                all.addAll(parse(c.assets.open("blocklist.json").bufferedReader().use { it.readText() }))
            } catch (e: Exception) {
            }
            val f = file(c)
            if (f.exists()) {
                try {
                    all.addAll(parse(f.readText()))
                } catch (e: Exception) {
                }
            }
            if (all.isNotEmpty()) Blocklist.setRemote(all)
        } catch (e: Exception) {
        }
    }

    private fun strings(o: JSONObject, key: String): List<String> {
        val a = o.optJSONArray(key) ?: return emptyList()
        return (0 until a.length())
            .map { a.getString(it).lowercase().trim() }
            .filter { it.isNotEmpty() }
    }

    private fun parse(text: String): List<Brand> {
        val arr = JSONObject(text).getJSONArray("brands")
        val out = ArrayList<Brand>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(
                Brand(
                    o.getString("name"),
                    strings(o, "keywords"),
                    strings(o, "packages"),
                    strings(o, "domains")
                )
            )
        }
        return out
    }

    // Returns "updated", "skipped", "empty", "failed" or "http <code>".
    suspend fun refresh(c: Context, force: Boolean = false): String =
        withContext(Dispatchers.IO) {
            val p = prefs(c)
            val now = System.currentTimeMillis()
            if (!force && now - p.getLong("checked", 0L) < EVERY_MS) {
                return@withContext "skipped"
            }
            var conn: HttpURLConnection? = null
            try {
                conn = URL(LIST_URL).openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                val code = conn.responseCode
                if (code != 200) return@withContext "http $code"
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val brands = parse(text)
                if (brands.isEmpty()) return@withContext "empty"
                file(c).writeText(text)
                Blocklist.setRemote(brands)
                p.edit()
                    .putLong("checked", now)
                    .putInt("version", JSONObject(text).optInt("version", 0))
                    .apply()
                "updated"
            } catch (e: Exception) {
                "failed"
            } finally {
                conn?.disconnect()
            }
        }
}