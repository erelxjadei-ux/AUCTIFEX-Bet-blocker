package ng.betblocker

import android.app.Application

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        RemoteList.loadSaved(this)
    }
}