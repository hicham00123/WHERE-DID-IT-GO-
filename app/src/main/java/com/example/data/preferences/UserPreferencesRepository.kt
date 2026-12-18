package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class UserPreferences(
    val currencyCode: String = "MAD",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val overallMonthlyBudget: Double = 6500.0,
    val monthStartDay: Int = 1,
    val hasSeededInitialData: Boolean = false,
    val showSampleBanner: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val OVERALL_BUDGET = doublePreferencesKey("overall_monthly_budget")
        val MONTH_START_DAY = intPreferencesKey("month_start_day")
        val HAS_SEEDED = booleanPreferencesKey("has_seeded_initial_data")
        val SHOW_SAMPLE_BANNER = booleanPreferencesKey("show_sample_banner")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.DARK)
        val startDay = (prefs[Keys.MONTH_START_DAY] ?: 1).coerceIn(1, 28)
        UserPreferences(
            currencyCode = prefs[Keys.CURRENCY_CODE] ?: "MAD",
            themeMode = theme,
            overallMonthlyBudget = prefs[Keys.OVERALL_BUDGET] ?: 6500.0,
            monthStartDay = startDay,
            hasSeededInitialData = prefs[Keys.HAS_SEEDED] ?: false,
            showSampleBanner = prefs[Keys.SHOW_SAMPLE_BANNER] ?: true
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun setCurrencyCode(code: String) {
        context.dataStore.edit { it[Keys.CURRENCY_CODE] = code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setOverallMonthlyBudget(amount: Double) {
        context.dataStore.edit { it[Keys.OVERALL_BUDGET] = amount.coerceAtLeast(0.0) }
    }

    suspend fun setMonthStartDay(day: Int) {
        context.dataStore.edit { it[Keys.MONTH_START_DAY] = day.coerceIn(1, 28) }
    }

    suspend fun markSeeded(showBanner: Boolean) {
        context.dataStore.edit {
            it[Keys.HAS_SEEDED] = true
            it[Keys.SHOW_SAMPLE_BANNER] = showBanner
        }
    }

    suspend fun dismissSampleBanner() {
        context.dataStore.edit { it[Keys.SHOW_SAMPLE_BANNER] = false }
    }

    suspend fun resetPreferences() {
        context.dataStore.edit {
            it[Keys.OVERALL_BUDGET] = 0.0
            it[Keys.SHOW_SAMPLE_BANNER] = false
            it[Keys.HAS_SEEDED] = true
        }
    }
}
