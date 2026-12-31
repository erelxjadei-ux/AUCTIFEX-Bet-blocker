package ng.betblocker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

/**
 * News and the community list come from plain files on our website (GitHub Pages).
 * Nothing is sent to any server: reports are shared by the person themselves
 * (WhatsApp, email and so on). No database, no keys, no install tracking.
 */
object Cloud {
    private const val BASE = "https://erelxjadei-ux.github.io/AUCTIFEX-Bet-blocker/"
    private const val PREFS = "cloud"

    private fun get(file: String): String? {
        return try {
            val con = URL(BASE + file).openConnection() as HttpURLConnection
            con.connectTimeout = 10000
            con.readTimeout = 10000
            if (con.responseCode in 200..299) con.inputStream.bufferedReader().readText() else null
        } catch (e: Exception) {
            null
        }
    }

    /** Called from App.onCreate and the main screen. Reads news.json and community.json now and then. */
    fun start(c: Context) {
        val app = c.applicationContext
        val p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val doNews = now - p.getLong("last_news_check", 0L) >= 30L * 60 * 1000
        val doCommunity = now - p.getLong("last_community", 0L) >= 2L * 60 * 60 * 1000
        if (!doNews && !doCommunity) return
        Thread {
            if (doCommunity) {
                val list = get("community.json")
                if (list != null) {
                    p.edit().putLong("last_community", now).apply()
                    CommunityList.save(app, list)
                }
            }
            if (doNews) {
                val news = get("news.json")
                if (news != null) {
                    p.edit().putLong("last_news_check", now).apply()
                    showNews(app, news)
                }
            }
        }.start()
    }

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

    /** Opens the share sheet with the report written out, so the person sends it themselves. */
    fun sendReport(c: Context, kind: String, name: String, pkg: String, domain: String, note: String): Boolean {
        return try {
            val text = buildString {
                append("AUCTIFEX Bet Blocker report\n")
                append("Type: ").append(kind).append('\n')
                if (name.isNotBlank()) append("Name: ").append(name.take(100)).append('\n')
                if (pkg.isNotBlank()) append("App package: ").append(pkg.take(200)).append('\n')
                if (domain.isNotBlank()) append("Website: ").append(domain.take(200)).append('\n')
                if (note.isNotBlank()) append("Note: ").append(note.take(500)).append('\n')
            }
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Bet Blocker report")
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(send, "Send report with").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            c.applicationContext.startActivity(chooser)
            true
        } catch (e: Exception) {
            false
        }
    }
}
