package com.example.budget.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.budget.domain.model.ThemeMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Persists user settings (currency and theme) with DataStore Preferences. */
@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    /** Observes the currency code; defaults to [DEFAULT_CURRENCY] (MYR). */
    val currencyCode: Flow<String> = dataStore.data.map { preferences ->
        preferences[Keys.CURRENCY_CODE] ?: DEFAULT_CURRENCY
    }

    /** Observes the theme preference; defaults to [ThemeMode.SYSTEM]. */
    val themeMode: Flow<ThemeMode> = dataStore.data.map { preferences ->
        val stored = preferences[Keys.THEME_MODE]
        ThemeMode.entries.firstOrNull { it.name == stored } ?: ThemeMode.SYSTEM
    }

    /** Stores [code] as the selected currency. */
    suspend fun setCurrencyCode(code: String) {
        dataStore.edit { preferences -> preferences[Keys.CURRENCY_CODE] = code }
    }

    /** Stores [mode] as the selected theme preference. */
    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences -> preferences[Keys.THEME_MODE] = mode.name }
    }

    private object Keys {
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    companion object {
        /** Default currency code. */
        const val DEFAULT_CURRENCY = "MYR"

        /** Currency decimal places used for display. */
        const val DECIMAL_PLACES = 2
    }
}
