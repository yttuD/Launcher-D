package dev.launcherd

import android.app.Application
import dev.launcherd.core.persistence.AtomicStateStore

class LauncherApp : Application() {
    lateinit var stateStore: AtomicStateStore
        private set

    override fun onCreate() {
        super.onCreate()
        stateStore = AtomicStateStore(filesDir)
    }
}
