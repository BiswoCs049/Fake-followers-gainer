package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gramPulseDataStore: DataStore<Preferences> by preferencesDataStore(name = "grampulse_prefs")

class ThemePreferences(context: Context) {
    private val appContext = context.applicationContext
    private val themeKey = stringPreferencesKey("theme_mode")
    private val activeAccountIdKey = stringPreferencesKey("active_ig_account_id")

    val themeMode: Flow<ThemeMode> = appContext.gramPulseDataStore.data.map { prefs ->
        val raw = prefs[themeKey]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val activeAccountId: Flow<String?> = appContext.gramPulseDataStore.data.map { prefs ->
        prefs[activeAccountIdKey]
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        appContext.gramPulseDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    suspend fun setActiveAccountId(accountId: String?) {
        appContext.gramPulseDataStore.edit { prefs ->
            if (accountId.isNullOrBlank()) {
                prefs.remove(activeAccountIdKey)
            } else {
                prefs[activeAccountIdKey] = accountId
            }
        }
    }
}
