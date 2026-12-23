package com.example.di

import android.content.Context
import com.example.data.local.HisabProDatabase
import com.example.data.local.SettingsStore
import com.example.data.repository.HisabProRepository

class AppContainer(context: Context) {
    val database: HisabProDatabase by lazy { HisabProDatabase.getInstance(context) }
    val settingsStore: SettingsStore by lazy { SettingsStore(context) }
    val repository: HisabProRepository by lazy {
        HisabProRepository(
            context = context.applicationContext,
            dao = database.dao(),
            settingsStore = settingsStore
        )
    }
}
