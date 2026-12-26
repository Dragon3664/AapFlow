package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.zapDataStore by preferencesDataStore(name = "zapflow_prefs")

data class LocalSettings(
    val darkThemeOverride: Boolean? = null,
    val maxFileLimitMb: Int = 2048,
    val lockPin: String = "0000",
    val hdCallsAlways: Boolean = true,
    val activeAccountId: String = ""
)

class LocalPrefsRepository(private val context: Context) {
    private object Keys {
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val MAX_FILE_MB = intPreferencesKey("max_file_mb")
        val LOCK_PIN = stringPreferencesKey("lock_pin")
        val HD_CALLS = booleanPreferencesKey("hd_calls")
        val ACTIVE_ACCOUNT_ID = stringPreferencesKey("active_account_id")
    }

    val settingsFlow: Flow<LocalSettings> = context.zapDataStore.data.map { prefs ->
        val darkOverride = when (prefs[Keys.DARK_MODE]) {
            "dark" -> true
            "light" -> false
            else -> null
        }
        LocalSettings(
            darkThemeOverride = darkOverride,
            maxFileLimitMb = prefs[Keys.MAX_FILE_MB] ?: 2048,
            lockPin = prefs[Keys.LOCK_PIN] ?: "0000",
            hdCallsAlways = prefs[Keys.HD_CALLS] ?: true,
            activeAccountId = prefs[Keys.ACTIVE_ACCOUNT_ID] ?: ""
        )
    }

    suspend fun setActiveAccountId(accountId: String) {
        context.zapDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_ACCOUNT_ID] = accountId
        }
    }

    suspend fun setDarkMode(mode: Boolean?) {
        context.zapDataStore.edit { prefs ->
            when (mode) {
                true -> prefs[Keys.DARK_MODE] = "dark"
                false -> prefs[Keys.DARK_MODE] = "light"
                null -> prefs.remove(Keys.DARK_MODE)
            }
        }
    }

    suspend fun setMaxFileLimitMb(limitMb: Int) {
        context.zapDataStore.edit { prefs ->
            prefs[Keys.MAX_FILE_MB] = limitMb.coerceIn(512, 4096)
        }
    }

    suspend fun setLockPin(pin: String) {
        if (pin.length == 4 && pin.all { it.isDigit() }) {
            context.zapDataStore.edit { prefs ->
                prefs[Keys.LOCK_PIN] = pin
            }
        }
    }

    suspend fun setHdCallsAlways(enabled: Boolean) {
        context.zapDataStore.edit { prefs ->
            prefs[Keys.HD_CALLS] = enabled
        }
    }
}
