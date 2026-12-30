package com.frostcapsule

import android.app.Application

class FrostCapsuleApp : Application() {

    val onlineConfig: OnlineEcosystemConfig = OnlineEcosystemConfig()

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        @Volatile
        lateinit var instance: FrostCapsuleApp
            private set
    }
}
