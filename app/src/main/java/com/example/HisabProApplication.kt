package com.example

import android.app.Application
import com.example.core.util.NotificationHelper
import com.example.di.AppContainer

class HisabProApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
    }
}
