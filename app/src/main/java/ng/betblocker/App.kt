package ng.betblocker

import android.app.Application

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Cloud.start(this)
        RemoteList.loadSaved(this)
        CustomBlockStore.load(this)
        CommunityList.load(this)
        Guard.start(this)
    }
}