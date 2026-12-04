package id.prasetyoaldo.dolo

import android.app.Application
import id.prasetyoaldo.dolo.di.AppContainer

class DoloApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.recoverDownloads()
    }
}
