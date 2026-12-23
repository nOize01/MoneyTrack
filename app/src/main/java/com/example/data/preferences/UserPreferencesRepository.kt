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
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "moneytrack_settings")

object PinHasher {
    fun hash(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(("moneytrack_pin_salt_$pin").toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun matches(rawPin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        return hash(rawPin) == storedHash
    }
}

data class UserSettings(
    val userName: String = "Pengguna Alurna",
    val userEmail: String = "catatan@alurna.id",
    val monthlyBudget: Long = 5_000_000L,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val paymentPreference: PaymentPreference = PaymentPreference.AUTO,
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
) {
    val hasPinConfigured: Boolean get() = pinHash.isNotBlank()
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val MONTHLY_BUDGET = longPreferencesKey("monthly_budget")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PAYMENT_PREF = stringPreferencesKey("payment_pref")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            userName = prefs[Keys.USER_NAME] ?: "Pengguna Alurna",
            userEmail = prefs[Keys.USER_EMAIL] ?: "catatan@alurna.id",
            monthlyBudget = prefs[Keys.MONTHLY_BUDGET] ?: 5_000_000L,
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.LIGHT,
            paymentPreference = prefs[Keys.PAYMENT_PREF]?.let {
                runCatching { PaymentPreference.valueOf(it) }.getOrNull()
            } ?: PaymentPreference.AUTO,
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
        )
    }

    suspend fun updateProfile(name: String, email: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name.trim().ifEmpty { "Pengguna Alurna" }
            prefs[Keys.USER_EMAIL] = email.trim().ifEmpty { "catatan@alurna.id" }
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

    suspend fun savePin(rawPin: String, enableImmediately: Boolean) {
        val hashed = PinHasher.hash(rawPin)
        context.dataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = hashed
            prefs[Keys.PIN_ENABLED] = enableImmediately
        }
    }

    suspend fun setPinEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = enabled
        }
    }

    val evaluationNotesFlow: Flow<Map<String, String>> = context.dataStore.data.map { prefs ->
        prefs.asMap()
            .filterKeys { it.name.startsWith(EVAL_NOTE_PREFIX) }
            .mapNotNull { (key, value) ->
                val text = value as? String ?: return@mapNotNull null
                key.name.removePrefix(EVAL_NOTE_PREFIX) to text
            }
            .toMap()
    }

    suspend fun saveEvaluationNote(periodKey: String, note: String) {
        val safeKey = periodKey.trim().take(64).replace(Regex("[^A-Za-z0-9_-]"), "_")
        if (safeKey.isEmpty()) return
        val prefKey = stringPreferencesKey("$EVAL_NOTE_PREFIX$safeKey")
        val trimmed = note.take(1000)
        context.dataStore.edit { prefs ->
            if (trimmed.isBlank()) {
                prefs.remove(prefKey)
            } else {
                prefs[prefKey] = trimmed
            }
        }
    }

    companion object {
        private const val EVAL_NOTE_PREFIX = "eval_note_"
    }
}
