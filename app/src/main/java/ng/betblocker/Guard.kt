package ng.betblocker

import android.content.Context

// Background checks that start with the app process, even after a phone restart.
// Every 5 minutes: makes sure the website filter is running.
// Every 15 minutes: confirms the real time from the internet.
object Guard {
    @Volatile
    private var started = false

    @Synchronized
    fun start(c: Context) {
        if (started) return
        started = true
        val app = c.applicationContext
        val t = Thread {
            var round = 0
            while (true) {
                if (round % 3 == 0) {
                    try {
                        InternetTime.sync(app)
                    } catch (e: Exception) {
                    }
                }
                try {
                    // Keeps trying (any network) until the big list is downloaded and then daily.
                    kotlinx.coroutines.runBlocking { BigList.refresh(app) }
                } catch (e: Exception) {
                }
                try {
                    SiteFilterService.ensureRunning(app)
                } catch (e: Exception) {
                }
                round++
                try {
                    Thread.sleep(5 * 60 * 1000L)
                } catch (e: InterruptedException) {
                }
            }
        }
        t.isDaemon = true
        t.start()
    }
}