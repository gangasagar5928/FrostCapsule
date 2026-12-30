package com.frostcapsule

import android.app.Application
import com.frostcapsule.tracking.AppContainer
import com.frostcapsule.tracking.NotificationListenerStatusHelper

class FrostCapsuleApp : Application() {

    val onlineConfig: OnlineEcosystemConfig = OnlineEcosystemConfig()
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
        NotificationListenerStatusHelper.requestRebind(this)
    }

    companion object {
        @Volatile
        lateinit var instance: FrostCapsuleApp
            private set
    }
}
