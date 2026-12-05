package id.my.mediaro

import android.app.Application
import id.my.mediaro.di.AppContainer

class MediaRoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.recoverDownloads()
    }
}
