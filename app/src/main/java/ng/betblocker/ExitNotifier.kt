package ng.betblocker

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object ExitNotifier {
    private const val CHANNEL = "exit_requests"

    private fun pending(
        c: Context, brand: String, kind: String, title: String, text: String
    ): PendingIntent {
        val code = "$brand-$kind".hashCode()
        val intent = Intent(c, NotifyReceiver::class.java)
            .putExtra("title", title)
            .putExtra("text", text)
            .putExtra("id", code)
        return PendingIntent.getBroadcast(
            c, code, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    fun schedule(
        c: Context, brand: String, kind: String,
        trustedAt: Long, title: String, text: String
    ) {
        val wallAt = System.currentTimeMillis() + (trustedAt - TrustedClock.now(c))
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, wallAt, pending(c, brand, kind, title, text)
        )
    }

    fun cancel(c: Context, brand: String) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        listOf("approved", "released").forEach {
            am.cancel(pending(c, brand, it, "", ""))
        }
    }

    fun show(c: Context, id: Int, title: String, text: String) {
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Emergency exit", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(c).notify(id, n)
        } catch (e: SecurityException) {
            // Notifications not allowed. Locks still work.
        }
    }
}

class NotifyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ExitNotifier.show(
            context,
            intent.getIntExtra("id", 1),
            intent.getStringExtra("title") ?: "AUCTIFEX Bet Blocker",
            intent.getStringExtra("text") ?: ""
        )
    }
}