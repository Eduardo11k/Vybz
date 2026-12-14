package com.example.vybz

import android.content.Context
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import androidx.core.content.edit
import androidx.core.net.toUri

internal data class SpotifyToken(
    val accessToken: String,
    val refreshToken: String?,
    val expiresInSeconds: Long,
    val scope: String
)

internal class SpotifyAuthClient(context: Context) {
    private val clientId = context.getString(R.string.spotify_client_id)
    val isConfigured: Boolean get() = clientId != CLIENT_ID_PLACEHOLDER
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun createAuthorizationUri(): Uri {
        val verifier = randomUrlSafeString(64)
        val state = randomUrlSafeString(32)
        preferences.edit {
            putString(KEY_VERIFIER, verifier)
                .putString(KEY_STATE, state)
        }

        val challenge = Base64.encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        return AUTHORIZE_ENDPOINT.toUri().buildUpon()
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("scope", SCOPES)
            .appendQueryParameter("state", state)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", challenge)
            .build()
    }

    suspend fun exchangeCode(code: String, returnedState: String): SpotifyToken = withContext(Dispatchers.IO) {
        val expectedState = preferences.getString(KEY_STATE, null)
        val verifier = preferences.getString(KEY_VERIFIER, null)
        if (expectedState == null || verifier == null || returnedState != expectedState) {
            clearPendingAuth()
            error("A validação de segurança do login falhou. Tente novamente.")
        }

        val form = mapOf(
            "grant_type" to "authorization_code",
            "code" to code,
            "redirect_uri" to REDIRECT_URI,
            "client_id" to clientId,
            "code_verifier" to verifier
        ).entries.joinToString("&") { (key, value) ->
            "${urlEncode(key)}=${urlEncode(value)}"
        }

        val connection = (URL(TOKEN_ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }
        try {
            connection.outputStream.use { it.write(form.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val response = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val message = runCatching { JSONObject(response).optString("error_description") }.getOrNull()
                error(message?.takeIf(String::isNotBlank) ?: "Spotify rejeitou a troca do código (HTTP $status).")
            }
            val json = JSONObject(response)
            clearPendingAuth()
            SpotifyToken(
                accessToken = json.getString("access_token"),
                refreshToken = json.optString("refresh_token").takeIf(String::isNotBlank),
                expiresInSeconds = json.optLong("expires_in"),
                scope = json.optString("scope")
            )
        } finally {
            connection.disconnect()
        }
    }

    fun clearPendingAuth() {
        preferences.edit {
            remove(KEY_VERIFIER)
            remove(KEY_STATE)
        }
    }

    private fun randomUrlSafeString(length: Int): String {
        val bytes = ByteArray(length)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())

    companion object {
        // Substitua pelo Client ID público da aplicação criada no Spotify Developer Dashboard.
        const val CLIENT_ID_PLACEHOLDER = "YOUR_SPOTIFY_CLIENT_ID"
        const val REDIRECT_SCHEME = "vybz"
        const val REDIRECT_HOST = "spotify-callback"
        const val REDIRECT_URI = "vybz://spotify-callback"

        private const val AUTH_ENDPOINT = "https://accounts.spotify.com"
        private const val AUTHORIZE_ENDPOINT = "$AUTH_ENDPOINT/authorize"
        private const val TOKEN_ENDPOINT = "$AUTH_ENDPOINT/api/token"
        private const val SCOPES =
            "user-top-read playlist-modify-public playlist-modify-private"
        private const val PREFERENCES = "spotify_oauth_pending"
        private const val KEY_VERIFIER = "pkce_verifier"
        private const val KEY_STATE = "oauth_state"
    }
}
