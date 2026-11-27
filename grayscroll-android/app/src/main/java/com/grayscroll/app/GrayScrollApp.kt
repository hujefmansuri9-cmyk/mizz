package com.grayscroll.app

import android.app.Application
import com.grayscroll.app.data.local.GrayScrollDatabase
import com.grayscroll.app.data.local.PreferencesRepository
import com.grayscroll.app.data.repository.GrayScrollRepository
import com.grayscroll.app.service.NotificationHelper
import com.grayscroll.app.worker.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class GrayScrollApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: GrayScrollDatabase by lazy { GrayScrollDatabase.getInstance(this) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(this) }
    val repository: GrayScrollRepository by lazy {
        GrayScrollRepository(database.reelCountDao(), preferencesRepository)
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        WorkScheduler.scheduleAll(this)
        appScope.launch {
            repository.ensureDefaultSchedules()
        }
    }
}
