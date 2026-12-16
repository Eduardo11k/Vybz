package com.example.vybz.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_session")

class AuthTokenStorage(private val context: Context) {
    private val cipher = TokenCipher(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _accessTokenCache = MutableStateFlow<String?>(null)
    val accessTokenCache: StateFlow<String?> = _accessTokenCache.asStateFlow()

    init {
        scope.launch {
            _accessTokenCache.value = accessToken()
        }
    }

    companion object {
        private val ACCESS_TOKEN_KEY = stringPreferencesKey("access_token")
        private val REFRESH_TOKEN_KEY = stringPreferencesKey("refresh_token")
        private val EXPIRES_AT_KEY = longPreferencesKey("expires_at_millis")
        private const val ACCESS_ASSOCIATED_DATA = "access_token_ad"
        private const val REFRESH_ASSOCIATED_DATA = "refresh_token_ad"
    }

    suspend fun saveSession(accessToken: String, refreshToken: String?, expiresAtMillis: Long) {
        val encryptedAccess = cipher.encrypt(accessToken, ACCESS_ASSOCIATED_DATA)
        val encryptedRefresh = refreshToken?.let { cipher.encrypt(it, REFRESH_ASSOCIATED_DATA) }

        context.authDataStore.edit { prefs ->
            prefs[ACCESS_TOKEN_KEY] = encryptedAccess
            if (encryptedRefresh != null) {
                prefs[REFRESH_TOKEN_KEY] = encryptedRefresh
            } else {
                prefs.remove(REFRESH_TOKEN_KEY)
            }
            prefs[EXPIRES_AT_KEY] = expiresAtMillis
        }
        _accessTokenCache.value = accessToken
    }

    suspend fun accessToken(): String? {
        return try {
            val prefs = context.authDataStore.data.first()
            val encrypted = prefs[ACCESS_TOKEN_KEY] ?: return null
            val decrypted = cipher.decrypt(encrypted, ACCESS_ASSOCIATED_DATA)
            _accessTokenCache.value = decrypted
            decrypted
        } catch (e: Exception) {
            clear()
            null
        }
    }

    suspend fun refreshToken(): String? {
        return try {
            val prefs = context.authDataStore.data.first()
            val encrypted = prefs[REFRESH_TOKEN_KEY] ?: return null
            cipher.decrypt(encrypted, REFRESH_ASSOCIATED_DATA)
        } catch (e: Exception) {
            clear()
            null
        }
    }

    suspend fun isAccessTokenExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val prefs = context.authDataStore.data.first()
        val expiresAt = prefs[EXPIRES_AT_KEY] ?: return true
        return nowMillis >= expiresAt
    }

    suspend fun clear() {
        try {
            context.authDataStore.edit { it.clear() }
        } catch (_: Exception) {}
        _accessTokenCache.value = null
    }
}
