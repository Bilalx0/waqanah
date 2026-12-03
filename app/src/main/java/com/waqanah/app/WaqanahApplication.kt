package com.waqanah.app

import android.app.Application
import com.waqanah.app.service.admin.DeviceOwnerManager
import com.waqanah.app.service.enforcement.EnforcementManager
import com.waqanah.app.service.enforcement.ShieldServiceController
import com.waqanah.app.service.worker.WidgetSyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WaqanahApplication : Application() {

    lateinit var deviceOwnerManager: DeviceOwnerManager
        private set

    lateinit var commitmentManager: com.waqanah.app.service.lock.CommitmentManager
        private set

    lateinit var enforcementManager: EnforcementManager
        private set

    lateinit var ayahEngine: com.waqanah.app.service.ayah.AyahEngine
        private set

    lateinit var audioController: com.waqanah.app.service.audio.AudioController
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        val preferences = com.waqanah.app.data.local.WaqanahPreferences(this)
        deviceOwnerManager = DeviceOwnerManager(this)
        commitmentManager = com.waqanah.app.service.lock.CommitmentManager(this, deviceOwnerManager, preferences)
        enforcementManager = EnforcementManager(this, deviceOwnerManager, commitmentManager)
        val ayahPool = com.waqanah.app.service.ayah.AyahPool(this)
        ayahEngine = com.waqanah.app.service.ayah.AyahEngine(ayahPool, preferences)
        audioController = com.waqanah.app.service.audio.AudioController(this)

        com.waqanah.app.ui.widget.WidgetSyncBridge.start(this, applicationScope)

        applicationScope.launch {
            ShieldServiceController.sync(this@WaqanahApplication)
        }

        // Schedule periodic widget sync
        WidgetSyncScheduler.schedulePeriodicWidgetSync(this)
    }
}
