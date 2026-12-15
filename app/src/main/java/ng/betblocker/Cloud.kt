package ng.betblocker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

object Cloud {
    const val URL_BASE = "https://wjgwnwzejdxcrednoeva.supabase.co"
    const val ANON_KEY = "sb_publishable_c8_FFrcbCAdVeAz-eDbkgg_q5stCm6-"

    private const val PREFS = "cloud"
    private const val SIX_HOURS = 6L * 60 * 60 * 1000

    private fun configured() = URL_BASE.startsWith("https://")

    private fun deviceId(c: Context): String {
        val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        var id = p.getString("device", null)
        if (id == null) {
            id = UUID.randomUUID().toString()
            p.edit().putString("device", id).apply()
        }
        return id
    }

    private fun call(method: String, path: String, body: String?): String? {
        return try {
            val con = URL(URL_BASE + path).openConnection() as HttpURLConnection
            con.requestMethod = method
            con.connectTimeout = 10000
            con.readTimeout = 10000
            con.setRequestProperty("apikey", ANON_KEY)
            if (body != null) {
                con.setRequestProperty("Content-Type", "application/json")
                con.setRequestProperty("Prefer", "return=minimal")
                con.doOutput = true
                con.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = con.responseCode
            if (code in 200..299) {
                if (method == "GET") con.inputStream.bufferedReader().readText() else ""
            } else null
        } catch (e: Exception) {
            null
        }
    }

    /** Called from App.onCreate. Counts the install and shows new announcements, at most every 6 hours. */
        fun start(c: Context) {
        if (!configured()) return
        val app = c.applicationContext
        val p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val doPing = now - p.getLong("last_run", 0L) >= SIX_HOURS
        val doNews = now - p.getLong("last_news_check", 0L) >= 30L * 60 * 1000
        val doCommunity = now - p.getLong("last_community", 0L) >= 2L * 60 * 60 * 1000
        if (!doPing && !doNews && !doCommunity) return
        Thread {
            if (doCommunity) {
                val list = call(
                    "GET",
                    "/rest/v1/confirmed_reports?select=name,package_name,domain&limit=300",
                    null
                )
                if (list != null) {
                    p.edit().putLong("last_community", now).apply()
                    CommunityList.save(app, list)
                }
            }
            if (doPing) {
                val body = JSONObject()
                    .put("p_device", deviceId(app))
                    .put("p_version", versionName(app))
                    .toString()
                val ok = call("POST", "/rest/v1/rpc/ping", body)
                if (ok != null) p.edit().putLong("last_run", now).apply()
            }
            if (doNews) {
                val news = call(
                    "GET",
                    "/rest/v1/announcements?select=id,title,body&order=id.desc&limit=1",
                    null
                )
                if (news != null) {
                    p.edit().putLong("last_news_check", now).apply()
                    showNews(app, news)
                }
            }
        }.start()
    }

    private fun versionName(c: Context): String = try {
        c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: ""
    } catch (e: Exception) { "" }

    private fun showNews(c: Context, json: String) {
        try {
            val arr = JSONArray(json)
            if (arr.length() == 0) return
            val o = arr.getJSONObject(0)
            val id = o.getLong("id")
            val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (id <= p.getLong("seen_news", 0L)) return
            val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel("news", "News", NotificationManager.IMPORTANCE_DEFAULT)
            )
            val n = Notification.Builder(c, "news")
                .setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle(o.getString("title"))
                .setContentText(o.optString("body"))
                .setStyle(Notification.BigTextStyle().bigText(o.optString("body")))
                .setAutoCancel(true)
                .build()
            nm.notify(7000 + (id % 1000).toInt(), n)
            p.edit().putLong("seen_news", id).apply()
        } catch (e: Exception) { }
    }

    /** Runs on the caller's thread: call from a background thread. Returns true if sent. */
    fun sendReport(c: Context, kind: String, name: String, pkg: String, domain: String, note: String): Boolean {
        if (!configured()) return false
        val body = JSONObject()
            .put("kind", kind)
            .put("name", name.take(100))
            .put("package_name", pkg.take(200))
            .put("domain", domain.take(200))
            .put("note", note.take(500))
            .put("device_id", deviceId(c))
            .toString()
        return call("POST", "/rest/v1/reports", body) != null
    }
} 