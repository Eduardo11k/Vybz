package com.example.vybz.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_session")

/** DataStore/Tink work is always performed on IO; construction has no disk or keystore work. */
class AuthTokenStorage(context: Context) {
    private val appContext = context.applicationContext
    private val cipher = TokenCipher(appContext)

    private val _accessTokenCache = MutableStateFlow<String?>(null)
    val accessTokenCache: StateFlow<String?> = _accessTokenCache.asStateFlow()

    companion object {
        private val ACCESS_TOKEN_KEY = stringPreferencesKey("access_token")
        private val REFRESH_TOKEN_KEY = stringPreferencesKey("refresh_token")
        private val EXPIRES_AT_KEY = longPreferencesKey("expires_at_millis")
        private const val ACCESS_ASSOCIATED_DATA = "access_token_ad"
        private const val REFRESH_ASSOCIATED_DATA = "refresh_token_ad"
    }

    suspend fun saveSession(accessToken: String, refreshToken: String?, expiresAtMillis: Long) =
        withContext(Dispatchers.IO) {
            // Do not destroy the existing session if encryption or persistence fails.
            val encryptedAccess = cipher.encrypt(accessToken, ACCESS_ASSOCIATED_DATA)
            val encryptedRefresh = refreshToken?.let { cipher.encrypt(it, REFRESH_ASSOCIATED_DATA) }
            appContext.authDataStore.edit { prefs ->
                prefs[ACCESS_TOKEN_KEY] = encryptedAccess
                if (encryptedRefresh != null) prefs[REFRESH_TOKEN_KEY] = encryptedRefresh
                else prefs.remove(REFRESH_TOKEN_KEY)
                prefs[EXPIRES_AT_KEY] = expiresAtMillis
            }
            _accessTokenCache.value = accessToken
        }

    suspend fun accessToken(): String? = withContext(Dispatchers.IO) {
        // A token cached after a successful save avoids repeated keystore work on request chains.
        _accessTokenCache.value?.let { return@withContext it }
        runCatching {
            val encrypted = appContext.authDataStore.data.first()[ACCESS_TOKEN_KEY]
                ?: return@runCatching null
            cipher.decrypt(encrypted, ACCESS_ASSOCIATED_DATA)
        }.getOrNull().also { token ->
            if (token != null) _accessTokenCache.value = token
        }
    }

    suspend fun refreshToken(): String? = withContext(Dispatchers.IO) {
        runCatching {
            val encrypted = appContext.authDataStore.data.first()[REFRESH_TOKEN_KEY]
                ?: return@runCatching null
            cipher.decrypt(encrypted, REFRESH_ASSOCIATED_DATA)
        }.getOrNull()
    }

    /** True when either credential is still readable; an expired access token can be refreshed. */
    suspend fun hasSessionCredentials(): Boolean =
        accessToken() != null || refreshToken() != null

    suspend fun isAccessTokenExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val expiresAt = appContext.authDataStore.data.first()[EXPIRES_AT_KEY]
                    ?: return@runCatching true
                nowMillis >= expiresAt
            }.getOrDefault(false)
        }

    /** Explicit user logout only. Read/decryption errors never call this implicitly. */
    suspend fun clear() = withContext(Dispatchers.IO) {
        appContext.authDataStore.edit { it.clear() }
        _accessTokenCache.value = null
    }
}
