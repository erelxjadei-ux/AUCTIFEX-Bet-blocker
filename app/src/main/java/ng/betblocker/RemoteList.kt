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
    private const val EXTRA_URL =
        "https://erelxjadei-ux.github.io/AUCTIFEX-Bet-blocker/blocklist_extra.json"
    private const val EVERY_MS = 6L * 60 * 60 * 1000

    private fun file(c: Context) = File(c.filesDir, "blocklist.json")
    private fun extraFile(c: Context) = File(c.filesDir, "blocklist_extra.json")

    private fun prefs(c: Context) =
        c.getSharedPreferences("remote", Context.MODE_PRIVATE)

    fun version(c: Context): Int = prefs(c).getInt("version", 0)

    // Loads the last downloaded list when the app starts.
    fun loadSaved(c: Context) {
        try {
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
            val ef = extraFile(c)
            if (ef.exists()) {
                try {
                    all.addAll(parse(ef.readText()))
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

    private fun download(url: String): Pair<Int, String>? {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            val code = conn.responseCode
            if (code != 200) null
            else code to conn.inputStream.bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    // Returns "updated", "skipped", "empty", "failed" or "http <code>".
    suspend fun refresh(c: Context, force: Boolean = false): String =
        withContext(Dispatchers.IO) {
            val p = prefs(c)
            val now = System.currentTimeMillis()
            if (!force && now - p.getLong("checked", 0L) < EVERY_MS) {
                return@withContext "skipped"
            }
            try {
                val main = download(LIST_URL) ?: return@withContext "failed"
                val brands = ArrayList(parse(main.second))
                if (brands.isEmpty()) return@withContext "empty"
                file(c).writeText(main.second)

                // Optional extra list (new global / regional brands).
                val extra = download(EXTRA_URL)
                if (extra != null) {
                    try {
                        brands.addAll(parse(extra.second))
                        extraFile(c).writeText(extra.second)
                    } catch (e: Exception) {
                    }
                }

                Blocklist.setRemote(brands)
                val ver = JSONObject(main.second).optInt("version", 0)
                p.edit()
                    .putLong("checked", now)
                    .putInt("version", ver)
                    .apply()
                "updated"
            } catch (e: Exception) {
                "failed"
            }
        }
}
