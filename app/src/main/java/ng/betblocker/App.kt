package ng.betblocker

import android.app.Application

class App : Application() {
    override fun onCreate() {
                Cloud.start(this)
        super.onCreate()
        RemoteList.loadSaved(this)
    }
}