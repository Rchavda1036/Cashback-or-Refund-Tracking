package com.roniapps.paybacktracker

import android.app.Application
import com.roniapps.paybacktracker.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PayBackApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Perform all Keystore IPC, encrypted prefs read, and SQLCipher open strictly off main thread.
        appScope.launch {
            container.ensureInitialized()
        }
    }
}
