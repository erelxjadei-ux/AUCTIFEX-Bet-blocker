package ng.betblocker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

// Notifications from the app itself. Never more than one of each kind per interval.
object Alerts {
    private const val CHANNEL = "alerts"

    fun show(c: Context, id: Int, title: String, text: String, minGapMs: Long = 30L * 60 * 1000) {
        val p = c.getSharedPreferences("alerts", Context.MODE_PRIVATE)
        val nowMs = System.currentTimeMillis()
        if (nowMs - p.getLong("last_$id", 0L) < minGapMs) return
        p.edit().putLong("last_$id", nowMs).apply()
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Protection alerts", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val open = PendingIntent.getActivity(
            c, id, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(c).notify(id, n)
        } catch (e: SecurityException) {
            // Notifications not allowed. Locks still work.
        }
    }
}
