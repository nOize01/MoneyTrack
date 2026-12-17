package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.PaymentPreference
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "moneytrack_settings")

data class UserSettings(
    val userName: String = "Pengguna MoneyTrack",
    val userEmail: String = "catatan@moneytrack.id",
    val monthlyBudget: Long = 5_000_000L,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val paymentPreference: PaymentPreference = PaymentPreference.AUTO,
    val githubRepo: String = "",
    val autoCheckUpdates: Boolean = true,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val MONTHLY_BUDGET = longPreferencesKey("monthly_budget")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PAYMENT_PREF = stringPreferencesKey("payment_pref")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            userName = prefs[Keys.USER_NAME] ?: "Pengguna MoneyTrack",
            userEmail = prefs[Keys.USER_EMAIL] ?: "catatan@moneytrack.id",
            monthlyBudget = prefs[Keys.MONTHLY_BUDGET] ?: 5_000_000L,
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.SYSTEM,
            paymentPreference = prefs[Keys.PAYMENT_PREF]?.let {
                runCatching { PaymentPreference.valueOf(it) }.getOrNull()
            } ?: PaymentPreference.AUTO,
            githubRepo = prefs[Keys.GITHUB_REPO] ?: "",
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
        )
    }

    suspend fun updateProfile(name: String, email: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name.trim().ifEmpty { "Pengguna MoneyTrack" }
            prefs[Keys.USER_EMAIL] = email.trim().ifEmpty { "catatan@moneytrack.id" }
        }
    }

    suspend fun updateMonthlyBudget(budget: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MONTHLY_BUDGET] = budget.coerceAtLeast(0L)
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun updatePaymentPreference(preference: PaymentPreference) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PAYMENT_PREF] = preference.name
        }
    }

    suspend fun updateGithubRepo(repo: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GITHUB_REPO] = repo.trim()
        }
    }

    suspend fun updateAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_CHECK_UPDATES] = enabled
        }
    }
}
