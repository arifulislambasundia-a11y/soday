package com.example

import android.app.Application
import com.example.di.AppContainer
import com.example.utils.NotificationHelper
import com.example.worker.SodoyReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SodoyApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        SodoyReminderWorker.schedule(this)
        appScope.launch {
            container.repository.ensureSeeded()
        }
    }
}
