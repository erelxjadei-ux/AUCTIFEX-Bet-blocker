package ng.betblocker

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

// The big public list of betting websites, stored as compact 6-byte fingerprints.
object BigList {
    const val NAME = "Other betting sites"

    private const val BASE = "https://erelxjadei-ux.github.io/AUCTIFEX-Bet-blocker/"
    private const val REC = 6
    private const val EVERY_MS = 24L * 60 * 60 * 1000
    private const val MAX_BYTES = 20 * 1024 * 1024

    // Never blocked, even if the list wrongly contains them.
    private val NEVER = listOf(
        "github.io", "github.com", "githubusercontent.com", "supabase.co",
        "google.com", "googleapis.com", "gstatic.com", "cloudflare.com"
    )

    @Volatile
    private var data: ByteArray? = null

    private fun prefs(c: Context) = c.getSharedPreferences("biglist", Context.MODE_PRIVATE)
    private fun file(c: Context) = File(c.filesDir, "biglist.bin")

    // Always on: the list is mandatory and cannot be turned off.
    fun enabled(c: Context): Boolean = true

    fun setEnabled(c: Context, on: Boolean) {
        // Kept so older code compiles. The big list can no longer be turned off.
    }

    fun version(c: Context): Int = prefs(c).getInt("version", 0)

    fun count(c: Context): Int {
        val d = data ?: load(c)
        return if (d != null) d.size / REC else 0
    }

    fun onWifi(c: Context): Boolean {
        return try {
            val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        } catch (e: Exception) {
            false
        }
    }

    private fun load(c: Context): ByteArray? {
        val f = file(c)
        var d: ByteArray? = null
        if (f.exists()) {
            d = try { f.readBytes() } catch (e: Exception) { null }
        }
        if (d == null || d.isEmpty() || d.size % REC != 0) {
            // Nothing downloaded yet: use the copy that came inside the app.
            d = try {
                c.assets.open("biglist.bin").use { it.readBytes() }
            } catch (e: Exception) {
                null
            }
        }
        if (d == null || d.isEmpty() || d.size % REC != 0) return null
        data = d
        return d
    }

    private fun has(d: ByteArray, host: String): Boolean {
        val key = MessageDigest.getInstance("SHA-256").digest(host.toByteArray())
        var lo = 0
        var hi = d.size / REC - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val off = mid * REC
            var cmp = 0
            for (k in 0 until REC) {
                cmp = (d[off + k].toInt() and 0xFF) - (key[k].toInt() and 0xFF)
                if (cmp != 0) break
            }
            if (cmp == 0) return true
            if (cmp < 0) lo = mid + 1 else hi = mid - 1
        }
        return false
    }

    // True if this website name (or a parent of it) is on the big list.
    fun contains(c: Context, host: String): Boolean {
        if (NEVER.any { host == it || host.endsWith(".$it") }) return false
        val d = data ?: load(c) ?: return false
        var h = host
        while (h.contains('.')) {
            if (has(d, h)) return true
            h = h.substringAfter('.')
        }
        return false
    }

    // Returns "updated", "uptodate", "skipped", "off", "empty", "failed" or "http <code>".
    suspend fun refresh(c: Context, force: Boolean = false): String =
        withContext(Dispatchers.IO) {
            if (!enabled(c)) return@withContext "off"
            val p = prefs(c)
            val now = System.currentTimeMillis()
            if (!force && now - p.getLong("checked", 0L) < EVERY_MS) {
                return@withContext "skipped"
            }
            var conn: HttpURLConnection? = null
            try {
                conn = URL(BASE + "biglist.json").openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                val code = conn.responseCode
                if (code != 200) return@withContext "http $code"
                val meta = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val v = JSONObject(meta).optInt("version", 0)
                if (v <= 0) return@withContext "empty"
                if (v == p.getInt("version", 0) && file(c).exists()) {
                    p.edit().putLong("checked", now).apply()
                    return@withContext "uptodate"
                }
                // Saves mobile data: on mobile data, update at most once a week.
                // The list that came with the app counts as downloaded on first run.
                var base = p.getLong("downloaded", 0L)
                if (base == 0L) {
                    base = now
                    p.edit().putLong("downloaded", now).apply()
                }
                if (!force && !onWifi(c) && now - base < 7L * 24 * 60 * 60 * 1000) {
                    p.edit().putLong("checked", now).apply()
                    return@withContext "later"
                }
                conn = URL(BASE + "biglist.bin").openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 20000
                val code2 = conn.responseCode
                if (code2 != 200) return@withContext "http $code2"
                val tmp = File(c.filesDir, "biglist.tmp")
                var total = 0
                conn.inputStream.use { input ->
                    tmp.outputStream().use { out ->
                        val buf = ByteArray(16384)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            total += n
                            if (total > MAX_BYTES) throw RuntimeException("too big")
                            out.write(buf, 0, n)
                        }
                    }
                }
                if (total == 0 || total % REC != 0) {
                    tmp.delete()
                    return@withContext "empty"
                }
                tmp.copyTo(file(c), overwrite = true)
                tmp.delete()
                data = null
                p.edit().putInt("version", v).putLong("checked", now).putLong("downloaded", now).apply()
                "updated"
            } catch (e: Exception) {
                "failed"
            } finally {
                conn?.disconnect()
            }
        }
}