package com.grayscroll.app

import android.os.Bundle
import com.getcapacitor.BridgeActivity

class MainActivity : BridgeActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Register custom native Capacitor plugin before super.onCreate initializes the bridge
        registerPlugin(GrayScrollNativePlugin::class.java)
        super.onCreate(savedInstanceState)

        NotificationHelper.createChannels(this)
        TrackingForegroundService.start(this)
        WorkScheduler.scheduleAll(this)
    }
}
