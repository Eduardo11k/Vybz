package com.example.vybz

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.example.vybz.data.AuthTokenStorage
import com.example.vybz.data.SpotifyRepository
import com.example.vybz.ui.theme.VybzTheme
import kotlinx.coroutines.launch

private val Night = Color(0xFF090B0E)
private val SpotifyGreen = Color(0xFF1ED760)
private val Violet = Color(0xFFB56BFF)
private val Aqua = Color(0xFF47D6CF)

class MainActivity : ComponentActivity() {
    private val authClient by lazy { SpotifyAuthClient(this) }
    private val tokenStorage by lazy { AuthTokenStorage(this) }
    private val repository by lazy { SpotifyRepository(tokenStorage, authClient) }
    private var uiState by mutableStateOf(AuthUiState())
    private var currentScreen by mutableStateOf("vibe")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch {
            val token = tokenStorage.accessToken()
            val expired = tokenStorage.isAccessTokenExpired()
            if (token != null && !expired) {
                uiState = AuthUiState(isConnected = true)
            }
        }

        setContent {
            VybzTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Night
                ) { padding ->
                    val logoutAction: () -> Unit = {
                        lifecycleScope.launch { tokenStorage.clear() }
                        currentScreen = "vibe"
                        uiState = AuthUiState()
                        authClient.clearPendingAuth()
                    }

                    if (uiState.isConnected) {
                        if (currentScreen == "wrapped") {
                            com.example.vybz.ui.WrappedCardScreen(
                                repository = repository,
                                onBack = { currentScreen = "vibe" },
                                onLogout = logoutAction,
                                onReauthRequired = logoutAction,
                                modifier = Modifier.padding(padding)
                            )
                        } else {
                            com.example.vybz.ui.VibePlaylistScreen(
                                repository = repository,
                                onNavigateToWrapped = { currentScreen = "wrapped" },
                                onLogout = logoutAction,
                                onReauthRequired = logoutAction,
                                modifier = Modifier.padding(padding)
                            )
                        }
                    } else {
                        SpotifyLoginScreen(
                            state = uiState,
                            onLogin = ::startSpotifyLogin,
                            modifier = Modifier.padding(padding)
                        )
                    }
                }
            }
        }
        intent?.data?.let(::handleAuthRedirect)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.let(::handleAuthRedirect)
    }

    private fun startSpotifyLogin() {
        if (!authClient.isConfigured) {
            uiState = uiState.copy(error = "Configure your Spotify Client ID in strings.xml.")
            return
        }
        runCatching { authClient.createAuthorizationUri() }
            .onSuccess { startActivity(Intent(Intent.ACTION_VIEW, it)) }
            .onFailure { uiState = uiState.copy(error = it.message ?: "Could not start login.") }
    }

    private fun handleAuthRedirect(uri: Uri) {
        if (uri.scheme != SpotifyAuthClient.REDIRECT_SCHEME ||
            uri.host != SpotifyAuthClient.REDIRECT_HOST
        ) return

        val code = uri.getQueryParameter("code")
        val state = uri.getQueryParameter("state")
        val error = uri.getQueryParameter("error")
        if (error != null) {
            authClient.clearPendingAuth()
            uiState = uiState.copy(error = "Authorization cancelled or declined by Spotify.")
            return
        }
        if (code == null || state == null) {
            uiState = uiState.copy(error = "Invalid authentication response.")
            return
        }

        uiState = AuthUiState(isLoading = true)
        lifecycleScope.launch {
            runCatching { authClient.exchangeCode(code, state) }
                .onSuccess { token ->
                    val expiresAt = System.currentTimeMillis() + (token.expiresInSeconds * 1000)
                    tokenStorage.saveSession(token.accessToken, token.refreshToken, expiresAt)
                    uiState = AuthUiState(isConnected = true)
                }
                .onFailure { exception ->
                    uiState = AuthUiState(error = exception.message ?: "Failed to obtain access token.")
                }
        }
    }
}

private data class AuthUiState(
    val isLoading: Boolean = false,
    val isConnected: Boolean = false,
    val error: String? = null
)

@Composable
private fun SpotifyLoginScreen(
    state: AuthUiState,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedVibe by remember { mutableIntStateOf(0) }
    val transition = rememberInfiniteTransition(label = "ambient-glow")
    val pulse by transition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "glow-pulse"
    )

    Box(modifier = modifier.fillMaxSize().background(Night)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x3327D765), Color.Transparent),
                    center = Offset(size.width * 0.9f, size.height * 0.12f),
                    radius = size.width * 0.8f
                ),
                radius = size.width * 0.8f,
                center = Offset(size.width * 0.9f, size.height * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x224E6BFF), Color.Transparent),
                    center = Offset(size.width * 0.05f, size.height * 0.88f),
                    radius = size.width * 0.68f
                ),
                radius = size.width * 0.68f,
                center = Offset(size.width * 0.05f, size.height * 0.88f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(18.dp))
            MusicMark(
                modifier = Modifier.size(98.dp).graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Vybz",
                color = Color.White,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Your vibe. Your next playlist.",
                color = Color(0xFFAFB5BC),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(34.dp))
            Text(
                "How are you feeling today?",
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VibeCard("Focus", "Concentrate", "♫", Violet, selectedVibe == 0,
                    Modifier.weight(1f)) { selectedVibe = 0 }
                VibeCard("Workout", "High energy", "ϟ", SpotifyGreen, selectedVibe == 1,
                    Modifier.weight(1f)) { selectedVibe = 1 }
                VibeCard("Chill", "Slow down", "♪", Aqua, selectedVibe == 2,
                    Modifier.weight(1f)) { selectedVibe = 2 }
            }

            Spacer(Modifier.height(22.dp))
            WeeklyPreview()

            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onLogin,
                enabled = !state.isLoading && !state.isConnected,
                modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SpotifyGreen,
                    contentColor = Color(0xFF07130B),
                    disabledContainerColor = SpotifyGreen.copy(alpha = 0.55f)
                )
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color(0xFF07130B),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                } else {
                    SpotifyGlyph(Modifier.size(25.dp))
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    when {
                        state.isLoading -> "Connecting to Spotify..."
                        state.isConnected -> "Spotify connected"
                        else -> "Log in with Spotify"
                    },
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "Your music, organized by your moment.",
                color = Color(0xFF7E858D),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
            state.error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = Color(0xFFFF8585), style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun MusicMark(modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = Color(0x181ED760),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x553BD979))
        ) {}
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val scaleX = w / 64f
            val scaleY = h / 64f

            val barXs = listOf(10f * scaleX, 20f * scaleX, 30f * scaleX, 40f * scaleX)
            val heights = listOf(20f * scaleY, 36f * scaleY, 50f * scaleY, 32f * scaleY)
            barXs.forEachIndexed { index, x ->
                drawLine(
                    color = if (index < 2) SpotifyGreen else Violet,
                    start = Offset(x, (h - heights[index]) / 2),
                    end = Offset(x, (h + heights[index]) / 2),
                    strokeWidth = 4.5f * scaleX,
                    cap = StrokeCap.Round
                )
            }
            val triangle = Path().apply {
                moveTo(48f * scaleX, 18f * scaleY)
                lineTo(48f * scaleX, 46f * scaleY)
                lineTo(60f * scaleX, 32f * scaleY)
                close()
            }
            drawPath(triangle, color = Color.White, style = Stroke(width = 3.5f * scaleX))
        }
    }
}

@Composable
private fun VibeCard(
    title: String,
    subtitle: String,
    symbol: String,
    accent: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val borderColor = if (selected) accent else Color.White.copy(alpha = 0.12f)
    Column(
        modifier = modifier
            .height(126.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(accent.copy(alpha = if (selected) 0.19f else 0.08f), Color(0xFF111519))
                )
            )
            .border(if (selected) 1.4.dp else 1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(symbol, color = accent, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(title, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, color = accent.copy(alpha = 0.82f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
    }
}

@Composable
private fun WeeklyPreview() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xCC171B20))
            .border(1.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MiniAlbumCollage()
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("Your week", color = Color.White, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text("Your favorite sounds in one place", color = Color(0xFF9AA1A9), style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(7.dp))
            SoundWave(Modifier.fillMaxWidth().height(19.dp))
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("◉", color = SpotifyGreen, style = MaterialTheme.typography.titleLarge)
            Text("◎", color = Color(0xFFE783B9), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun MiniAlbumCollage() {
    val colors = listOf(Color(0xFF814CC7), Color(0xFFDF7358), Color(0xFF278B83), Color(0xFFDBB64D))
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            colors.take(2).forEach { AlbumTile(it) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            colors.drop(2).forEach { AlbumTile(it) }
        }
    }
}

@Composable
private fun AlbumTile(color: Color) {
    Box(
        Modifier.size(23.dp).clip(RoundedCornerShape(5.dp)).background(
            Brush.linearGradient(listOf(color, color.copy(alpha = 0.45f), Color(0xFF202329)))
        ),
        contentAlignment = Alignment.Center
    ) {
        Text("♪", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SoundWave(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val heights = listOf(0.25f, 0.58f, 0.88f, 0.42f, 0.72f, 0.3f, 0.95f, 0.48f, 0.7f, 0.28f, 0.62f, 0.38f)
        val step = size.width / (heights.size + 1)
        heights.forEachIndexed { index, height ->
            val y = (size.height * height) / 2
            drawLine(
                brush = Brush.horizontalGradient(listOf(Violet, Aqua, SpotifyGreen)),
                start = Offset(step * (index + 1), size.height / 2 - y),
                end = Offset(step * (index + 1), size.height / 2 + y),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun SpotifyGlyph(modifier: Modifier = Modifier) {
    Box(modifier.clip(CircleShape).background(Color(0xFF07130B)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(5.dp)) {
            val paths = listOf(
                Path().apply {
                    moveTo(size.width * 0.12f, size.height * 0.32f)
                    cubicTo(size.width * 0.42f, size.height * 0.18f, size.width * 0.75f, size.height * 0.25f, size.width * 0.9f, size.height * 0.38f)
                },
                Path().apply {
                    moveTo(size.width * 0.19f, size.height * 0.5f)
                    cubicTo(size.width * 0.43f, size.height * 0.4f, size.width * 0.68f, size.height * 0.46f, size.width * 0.82f, size.height * 0.56f)
                },
                Path().apply {
                    moveTo(size.width * 0.25f, size.height * 0.66f)
                    cubicTo(size.width * 0.46f, size.height * 0.58f, size.width * 0.62f, size.height * 0.63f, size.width * 0.75f, size.height * 0.71f)
                }
            )
            paths.forEach { drawPath(it, color = SpotifyGreen, style = Stroke(width = 2.1f, cap = StrokeCap.Round)) }
        }
    }
}
