package ng.betblocker

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL

// Reads the real time from the "Date" header of well-known websites.
// Needs at least two sites that agree, so one bad answer can't move the clock.
object InternetTime {
    private val hosts = listOf(
        "https://www.google.com",
        "https://www.cloudflare.com",
        "https://github.com"
    )

    private fun fetch(url: String): Long? {
        return try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "HEAD"
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.instanceFollowRedirects = false
            val d = conn.date
            conn.disconnect()
            if (d > 0L) d else null
        } catch (e: Exception) {
            null
        }
    }

    fun sync(c: Context) {
        val times = hosts.mapNotNull { fetch(it) }
        if (times.size < 2) return
        val lo = times.min()
        val hi = times.max()
        if (hi - lo > 10 * 60 * 1000L) return
        TrustedClock.raiseTo(c, lo)
    }
}