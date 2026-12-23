package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import com.example.core.util.AppCurrency
import com.example.core.util.SecurityUtils
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hisabpro_settings")

data class AppSettings(
    val language: AppLanguage = AppLanguage.BENGALI,
    val currency: AppCurrency = AppCurrency.BDT,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val activeUserId: String? = null,
    val pinHash: String? = null,
    val pinSalt: String? = null,
    val biometricEnabled: Boolean = false,
    val notifBudget: Boolean = true,
    val notifRecurring: Boolean = true,
    val notifSavingsGoal: Boolean = true,
    val notifMonthlySummary: Boolean = true,
    val lastSyncTime: Long = 0L
) {
    val isPinEnabled: Boolean get() = !pinHash.isNullOrBlank() && !pinSalt.isNullOrBlank()
}

class SettingsStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val CURRENCY = stringPreferencesKey("currency")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val NOTIF_BUDGET = booleanPreferencesKey("notif_budget")
        val NOTIF_RECURRING = booleanPreferencesKey("notif_recurring")
        val NOTIF_SAVINGS = booleanPreferencesKey("notif_savings")
        val NOTIF_MONTHLY = booleanPreferencesKey("notif_monthly")
        val LAST_SYNC_TIME = longPreferencesKey("last_sync_time")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: AppLanguage.BENGALI.code),
            currency = AppCurrency.fromCode(prefs[Keys.CURRENCY] ?: AppCurrency.BDT.code),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.key),
            activeUserId = prefs[Keys.ACTIVE_USER_ID],
            pinHash = prefs[Keys.PIN_HASH],
            pinSalt = prefs[Keys.PIN_SALT],
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            notifBudget = prefs[Keys.NOTIF_BUDGET] ?: true,
            notifRecurring = prefs[Keys.NOTIF_RECURRING] ?: true,
            notifSavingsGoal = prefs[Keys.NOTIF_SAVINGS] ?: true,
            notifMonthlySummary = prefs[Keys.NOTIF_MONTHLY] ?: true,
            lastSyncTime = prefs[Keys.LAST_SYNC_TIME] ?: 0L
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setCurrency(currency: AppCurrency) {
        context.dataStore.edit { it[Keys.CURRENCY] = currency.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setActiveUserId(uid: String?) {
        context.dataStore.edit {
            if (uid == null) it.remove(Keys.ACTIVE_USER_ID)
            else it[Keys.ACTIVE_USER_ID] = uid
        }
    }

    suspend fun setPin(pin: String) {
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashSecret(pin, salt)
        context.dataStore.edit {
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
        }
    }

    suspend fun clearPin() {
        context.dataStore.edit {
            it.remove(Keys.PIN_SALT)
            it.remove(Keys.PIN_HASH)
            it[Keys.BIOMETRIC_ENABLED] = false
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setNotifBudget(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_BUDGET] = enabled }
    }

    suspend fun setNotifRecurring(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_RECURRING] = enabled }
    }

    suspend fun setNotifSavingsGoal(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_SAVINGS] = enabled }
    }

    suspend fun setNotifMonthlySummary(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_MONTHLY] = enabled }
    }

    suspend fun setLastSyncTime(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC_TIME] = timestamp }
    }
}
