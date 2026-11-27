package com.grayscroll.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.grayscroll.app.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "grayscroll_prefs")

data class UserLimits(
    val globalDailyLimit: Int = 30,
    val perAppEnabled: Boolean = false,
    val instagramLimit: Int = 15,
    val youtubeLimit: Int = 15,
    val facebookLimit: Int = 10,
    val snapchatLimit: Int = 10
) {
    fun limitFor(app: ReelApp): Int = when (app) {
        ReelApp.INSTAGRAM -> instagramLimit
        ReelApp.YOUTUBE -> youtubeLimit
        ReelApp.FACEBOOK -> facebookLimit
        ReelApp.SNAPCHAT -> snapchatLimit
    }
}

data class SyncSettings(
    val backendUrl: String = BuildConfig.DEFAULT_SYNC_URL,
    val syncToken: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val lastSyncedAtMs: Long = 0L
)

data class AppPrefsSnapshot(
    val onboardingDone: Boolean = false,
    val limits: UserLimits = UserLimits(),
    val grayscaleEnforced: Boolean = false,
    val grayscaleReason: String = "", // "LIMIT", "FOCUS", ""
    val unlockedDate: String = "",
    val warning80Date: String = "",
    val limitReachedDate: String = "",
    val trustedPinEnabled: Boolean = false,
    val trustedPinName: String = "Trusted Contact",
    val lockLimitsWithPin: Boolean = false,
    val sync: SyncSettings = SyncSettings()
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val GLOBAL_LIMIT = intPreferencesKey("global_limit")
        val PER_APP_ENABLED = booleanPreferencesKey("per_app_enabled")
        val LIMIT_INSTAGRAM = intPreferencesKey("limit_instagram")
        val LIMIT_YOUTUBE = intPreferencesKey("limit_youtube")
        val LIMIT_FACEBOOK = intPreferencesKey("limit_facebook")
        val LIMIT_SNAPCHAT = intPreferencesKey("limit_snapchat")

        val GRAYSCALE_ENFORCED = booleanPreferencesKey("grayscale_enforced")
        val GRAYSCALE_REASON = stringPreferencesKey("grayscale_reason")
        val UNLOCKED_DATE = stringPreferencesKey("unlocked_date")
        val WARNING_80_DATE = stringPreferencesKey("warning_80_date")
        val LIMIT_REACHED_DATE = stringPreferencesKey("limit_reached_date")

        val TRUSTED_PIN_ENABLED = booleanPreferencesKey("trusted_pin_enabled")
        val TRUSTED_PIN_HASH = stringPreferencesKey("trusted_pin_hash")
        val TRUSTED_PIN_SALT = stringPreferencesKey("trusted_pin_salt")
        val TRUSTED_PIN_NAME = stringPreferencesKey("trusted_pin_name")
        val LOCK_LIMITS_WITH_PIN = booleanPreferencesKey("lock_limits_with_pin")

        val BACKEND_URL = stringPreferencesKey("backend_url")
        val SYNC_TOKEN = stringPreferencesKey("sync_token")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_NAME = stringPreferencesKey("user_name")
        val LAST_SYNCED_MS = longPreferencesKey("last_synced_ms")
    }

    val prefsFlow: Flow<AppPrefsSnapshot> = context.dataStore.data.map { p ->
        AppPrefsSnapshot(
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            limits = UserLimits(
                globalDailyLimit = p[Keys.GLOBAL_LIMIT] ?: 30,
                perAppEnabled = p[Keys.PER_APP_ENABLED] ?: false,
                instagramLimit = p[Keys.LIMIT_INSTAGRAM] ?: 15,
                youtubeLimit = p[Keys.LIMIT_YOUTUBE] ?: 15,
                facebookLimit = p[Keys.LIMIT_FACEBOOK] ?: 10,
                snapchatLimit = p[Keys.LIMIT_SNAPCHAT] ?: 10
            ),
            grayscaleEnforced = p[Keys.GRAYSCALE_ENFORCED] ?: false,
            grayscaleReason = p[Keys.GRAYSCALE_REASON] ?: "",
            unlockedDate = p[Keys.UNLOCKED_DATE] ?: "",
            warning80Date = p[Keys.WARNING_80_DATE] ?: "",
            limitReachedDate = p[Keys.LIMIT_REACHED_DATE] ?: "",
            trustedPinEnabled = p[Keys.TRUSTED_PIN_ENABLED] ?: false,
            trustedPinName = p[Keys.TRUSTED_PIN_NAME] ?: "Trusted Contact",
            lockLimitsWithPin = p[Keys.LOCK_LIMITS_WITH_PIN] ?: false,
            sync = SyncSettings(
                backendUrl = p[Keys.BACKEND_URL] ?: BuildConfig.DEFAULT_SYNC_URL,
                syncToken = p[Keys.SYNC_TOKEN] ?: "",
                userEmail = p[Keys.USER_EMAIL] ?: "",
                userName = p[Keys.USER_NAME] ?: "",
                lastSyncedAtMs = p[Keys.LAST_SYNCED_MS] ?: 0L
            )
        )
    }

    suspend fun getSnapshot(): AppPrefsSnapshot = prefsFlow.first()

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun updateLimits(limits: UserLimits) {
        context.dataStore.edit {
            it[Keys.GLOBAL_LIMIT] = limits.globalDailyLimit.coerceIn(1, 500)
            it[Keys.PER_APP_ENABLED] = limits.perAppEnabled
            it[Keys.LIMIT_INSTAGRAM] = limits.instagramLimit.coerceIn(1, 300)
            it[Keys.LIMIT_YOUTUBE] = limits.youtubeLimit.coerceIn(1, 300)
            it[Keys.LIMIT_FACEBOOK] = limits.facebookLimit.coerceIn(1, 300)
            it[Keys.LIMIT_SNAPCHAT] = limits.snapchatLimit.coerceIn(1, 300)
        }
    }

    suspend fun setGrayscaleState(enforced: Boolean, reason: String) {
        context.dataStore.edit {
            it[Keys.GRAYSCALE_ENFORCED] = enforced
            it[Keys.GRAYSCALE_REASON] = if (enforced) reason else ""
        }
    }

    suspend fun markUnlockedForDate(date: String) {
        context.dataStore.edit {
            it[Keys.UNLOCKED_DATE] = date
            it[Keys.GRAYSCALE_ENFORCED] = false
            it[Keys.GRAYSCALE_REASON] = ""
        }
    }

    suspend fun markWarning80Shown(date: String) {
        context.dataStore.edit { it[Keys.WARNING_80_DATE] = date }
    }

    suspend fun markLimitReachedShown(date: String) {
        context.dataStore.edit { it[Keys.LIMIT_REACHED_DATE] = date }
    }

    suspend fun resetDailyFlags() {
        context.dataStore.edit {
            it[Keys.UNLOCKED_DATE] = ""
            it[Keys.WARNING_80_DATE] = ""
            it[Keys.LIMIT_REACHED_DATE] = ""
        }
    }

    suspend fun setTrustedPin(pin: String, holderName: String, lockLimits: Boolean) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = Base64.getEncoder().encodeToString(saltBytes)
        val hash = hashPin(pin, salt)
        context.dataStore.edit {
            it[Keys.TRUSTED_PIN_ENABLED] = true
            it[Keys.TRUSTED_PIN_SALT] = salt
            it[Keys.TRUSTED_PIN_HASH] = hash
            it[Keys.TRUSTED_PIN_NAME] = holderName.ifBlank { "Trusted Contact" }
            it[Keys.LOCK_LIMITS_WITH_PIN] = lockLimits
        }
    }

    suspend fun verifyTrustedPin(pin: String): Boolean {
        val prefs = context.dataStore.data.first()
        val salt = prefs[Keys.TRUSTED_PIN_SALT] ?: return false
        val expectedHash = prefs[Keys.TRUSTED_PIN_HASH] ?: return false
        return hashPin(pin, salt) == expectedHash
    }

    suspend fun clearTrustedPin() {
        context.dataStore.edit {
            it[Keys.TRUSTED_PIN_ENABLED] = false
            it.remove(Keys.TRUSTED_PIN_HASH)
            it.remove(Keys.TRUSTED_PIN_SALT)
            it[Keys.LOCK_LIMITS_WITH_PIN] = false
        }
    }

    suspend fun updateSyncCredentials(
        backendUrl: String,
        syncToken: String,
        email: String,
        name: String
    ) {
        context.dataStore.edit {
            it[Keys.BACKEND_URL] = backendUrl.trim().trimEnd('/')
            it[Keys.SYNC_TOKEN] = syncToken.trim()
            it[Keys.USER_EMAIL] = email.trim()
            it[Keys.USER_NAME] = name.trim()
        }
    }

    suspend fun markSyncedNow(timestampMs: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNCED_MS] = timestampMs }
    }

    suspend fun clearSyncCredentials() {
        context.dataStore.edit {
            it[Keys.SYNC_TOKEN] = ""
            it[Keys.USER_EMAIL] = ""
            it[Keys.USER_NAME] = ""
            it[Keys.LAST_SYNCED_MS] = 0L
        }
    }

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(bytes)
    }
}
