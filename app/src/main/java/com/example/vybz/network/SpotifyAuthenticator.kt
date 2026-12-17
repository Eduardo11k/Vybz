package com.example.vybz.network

import com.example.vybz.SpotifyAuthClient
import com.example.vybz.SpotifyTokenRefreshException
import com.example.vybz.data.AuthTokenStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

class SpotifyAuthenticator(
    private val tokenStorage: AuthTokenStorage,
    private val authClient: SpotifyAuthClient
) : Authenticator {
    private val refreshMutex = Mutex()

    override fun authenticate(route: Route?, response: Response): Request? {
        if (responseCount(response) >= 2) return null

        return runBlocking(Dispatchers.IO) {
            refreshMutex.withLock {
                val tokenUsed = response.request.header("Authorization")
                    ?.removePrefix("Bearer ")
                val currentToken = tokenStorage.accessToken()

                // Another concurrent 401 may already have refreshed this request's token.
                if (!currentToken.isNullOrBlank() && currentToken != tokenUsed) {
                    return@withLock response.request.newBuilder()
                        .header("Authorization", "Bearer $currentToken")
                        .build()
                }

                val refreshToken = tokenStorage.refreshToken() ?: return@withLock null
                try {
                    val refreshed = authClient.refreshAccessToken(refreshToken)
                    val expiresAt = System.currentTimeMillis() + refreshed.expiresInSeconds * 1000L
                    tokenStorage.saveSession(
                        accessToken = refreshed.accessToken,
                        refreshToken = refreshed.refreshToken ?: refreshToken,
                        expiresAtMillis = expiresAt
                    )
                    response.request.newBuilder()
                        .header("Authorization", "Bearer ${refreshed.accessToken}")
                        .build()
                } catch (e: SpotifyTokenRefreshException) {
                    // invalid_grant is Spotify's definitive signal that the refresh credential
                    // was revoked/expired. Network errors and other OAuth failures keep session.
                    if (e.oauthError == "invalid_grant") {
                        runCatching { tokenStorage.clear() }
                    }
                    null
                } catch (_: Exception) {
                    // Keystore, DataStore, and transient network failures must not log the user out.
                    null
                }
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var previous = response.priorResponse
        while (previous != null) {
            count++
            previous = previous.priorResponse
        }
        return count
    }
}
