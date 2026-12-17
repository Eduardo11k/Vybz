package com.example.vybz

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.vybz.data.AuthTokenStorage
import com.example.vybz.data.TokenCipher
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AuthStorageTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var tokenStorage: AuthTokenStorage
    private lateinit var tokenCipher: TokenCipher

    @Before
    fun setUp() {
        tokenStorage = AuthTokenStorage(context)
        tokenCipher = TokenCipher(context)
        runBlocking { tokenStorage.clear() }
    }

    @After
    fun tearDown() {
        runBlocking { tokenStorage.clear() }
    }

    @Test
    fun testTokenCipherEncryptionDecryption() {
        val original = "secret_spotify_token_12345"
        val associatedData = "access_token_ad"

        val encrypted = tokenCipher.encrypt(original, associatedData)
        assertNotNull(encrypted)
        assertNotEquals(original, encrypted)

        val decrypted = tokenCipher.decrypt(encrypted, associatedData)
        assertEquals(original, decrypted)
    }

    @Test(expected = Exception::class)
    fun testTokenCipherWrongAssociatedDataFails() {
        val original = "secret_spotify_token_12345"
        val encrypted = tokenCipher.encrypt(original, "correct_ad")
        tokenCipher.decrypt(encrypted, "wrong_ad")
    }

    @Test
    fun testAuthTokenStorageSaveAndRead() = runBlocking {
        val access = "access_abc"
        val refresh = "refresh_xyz"
        val expiresAt = System.currentTimeMillis() + 3600000L

        tokenStorage.saveSession(access, refresh, expiresAt)

        assertEquals(access, tokenStorage.accessToken())
        assertEquals(refresh, tokenStorage.refreshToken())
        assertFalse(tokenStorage.isAccessTokenExpired())
    }

    @Test
    fun testAuthTokenStorageClear() = runBlocking {
        tokenStorage.saveSession("access_abc", "refresh_xyz", System.currentTimeMillis() + 3600000L)
        assertNotNull(tokenStorage.accessToken())

        tokenStorage.clear()
        assertNull(tokenStorage.accessToken())
        assertNull(tokenStorage.refreshToken())
        assertTrue(tokenStorage.isAccessTokenExpired())
    }
}
