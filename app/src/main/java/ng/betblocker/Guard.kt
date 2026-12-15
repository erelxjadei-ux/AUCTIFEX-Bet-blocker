package ng.betblocker

import android.content.Context

// Background checks that start with the app process, even after a phone restart.
// Every 5 minutes: makes sure the website filter is running.
// Every 15 minutes: confirms the real time from the internet.
object Guard {
    @Volatile
    private var started = false
    private var offRounds = 0

    // Starts the website filter again the moment the internet comes back or changes network.
    private fun watchNetwork(app: Context) {
        try {
            val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            cm.registerDefaultNetworkCallback(object : android.net.ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: android.net.Network) {
                    try {
                        SiteFilterService.ensureRunning(app)
                    } catch (e: Exception) {
                    }
                }

                override fun onCapabilitiesChanged(
                    network: android.net.Network,
                    caps: android.net.NetworkCapabilities
                ) {
                    try {
                        SiteFilterService.ensureRunning(app)
                    } catch (e: Exception) {
                    }
                }
            })
        } catch (e: Exception) {
        }
    }

    // Tells the person when blocking has stopped while locks are active.
    private fun checkProtection(app: Context) {
        if (!LockStore.anyLocked(app)) {
            offRounds = 0
            return
        }
        if (!BlockerService.connected) offRounds++ else offRounds = 0
        if (offRounds >= 2) {
            Alerts.show(
                app, 22, "App blocking is not running",
                "Your locks are active but blocking apps has stopped. Open AUCTIFEX Bet Blocker and turn the accessibility service off and on again."
            )
        }
        if (LockStore.anySiteLocked(app) && !SiteFilterService.isRunning) {
            Alerts.show(
                app, 23, "Website filter is off",
                "Locked websites are not blocked. Open AUCTIFEX Bet Blocker and turn the website filter on.",
                minGapMs = 10L * 60 * 1000
            )
        }
        if (LockStore.anySiteLocked(app) && VpnGuard.privateDnsStrict(app)) {
            Alerts.show(
                app, 25, "Private DNS lets websites through",
                "Private DNS is set to a custom provider in your phone settings, so locked websites can still open. Set Private DNS to Off or Automatic.",
                minGapMs = 60L * 60 * 1000
            )
        }
    }

    @Synchronized
    fun start(c: Context) {
        if (started) return
        started = true
        val app = c.applicationContext
        watchNetwork(app)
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
                    LockStore.applyMaster(app)
                    AppScanner.scan(app)
                } catch (e: Exception) {
                }
                try {
                    checkProtection(app)
                } catch (e: Exception) {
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