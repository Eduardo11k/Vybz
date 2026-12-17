package com.example.vybz.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.vybz.data.SpotifyRepository
import com.example.vybz.viewmodel.VibePlaylistViewModel
import com.example.vybz.viewmodel.VibePlaylistViewModelFactory

private val Night = Color(0xFF090B0E)
private val SpotifyGreen = Color(0xFF1ED760)
private val Violet = Color(0xFFB56BFF)
private val Aqua = Color(0xFF47D6CF)
private val PinkAccent = Color(0xFFE783B9)

@Composable
fun VibePlaylistScreen(
    repository: SpotifyRepository,
    viewModel: VibePlaylistViewModel = viewModel(factory = VibePlaylistViewModelFactory(repository)),
    onNavigateToWrapped: () -> Unit = {},
    onLogout: () -> Unit = {},
    onReauthRequired: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val subVibesMap = mapOf(
        "Focus" to listOf("Deep Focus", "Ambient Study", "Classical Flow"),
        "Workout" to listOf("Cardio Beast", "Heavy Metal Gym", "EDM Power"),
        "Chill" to listOf("Lo-Fi Beats", "Acoustic Sunset", "Late Night Jazz"),
        "Party" to listOf("Club Hits", "Latin Heat", "Retro Dance")
    )

    val currentSubVibes = subVibesMap[uiState.selectedVibe] ?: listOf("Default")

    val infiniteTransition = rememberInfiniteTransition(label = "lively-bg")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(2500), RepeatMode.Reverse),
        label = "pulse"
    )

    LaunchedEffect(uiState.tokenExpired) {
        if (uiState.tokenExpired) {
            onReauthRequired()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(Night)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(SpotifyGreen.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.1f),
                    radius = size.width * pulse * 0.7f
                ),
                radius = size.width * pulse * 0.7f,
                center = Offset(size.width * 0.85f, size.height * 0.1f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Violet.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.85f),
                    radius = size.width * 0.8f
                ),
                radius = size.width * 0.8f,
                center = Offset(size.width * 0.15f, size.height * 0.85f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Vybz Studio",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Intelligent Vibe Generator",
                        color = Color(0xFFAFB5BC),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onNavigateToWrapped,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171B20))
                    ) {
                        Text("Wrapped", color = SpotifyGreen, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onLogout,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A1519))
                    ) {
                        Text("Logout", color = Color(0xFFFF8585), fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Main Vibe Selector Grid
            Text(
                "Select Your Moment",
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))

            val vibes = listOf("Focus", "Workout", "Chill", "Party")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                vibes.forEach { vibe ->
                    val selected = uiState.selectedVibe == vibe
                    val accent = when (vibe) {
                        "Focus" -> Violet
                        "Workout" -> SpotifyGreen
                        "Chill" -> Aqua
                        else -> PinkAccent
                    }
                    val symbol = when (vibe) {
                        "Focus" -> "♫"
                        "Workout" -> "ϟ"
                        "Chill" -> "♪"
                        else -> "★"
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(90.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(accent.copy(alpha = if (selected) 0.3f else 0.1f), Color(0xFF13171D))
                                )
                            )
                            .border(if (selected) 2.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                            .clickable { viewModel.selectVibe(vibe) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(symbol, color = accent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(vibe, color = Color.White, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // Internal Roller / Sub-Vibe Selector ("Roleta Interna")
            Text(
                "Sub-Vibe (Mood Roller)",
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(currentSubVibes) { subVibe ->
                    val isSubSelected = uiState.selectedSubVibe == subVibe
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.selectVibe(uiState.selectedVibe, subVibe) },
                        color = if (isSubSelected) SpotifyGreen.copy(alpha = 0.25f) else Color(0xFF171B20),
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (isSubSelected) SpotifyGreen else Color.White.copy(alpha = 0.15f))
                    ) {
                        Text(
                            text = subVibe,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            color = if (isSubSelected) SpotifyGreen else Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(30.dp))

            // Lively Audio Wave Canvas preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(70.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF12161B))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    val bars = 22
                    val step = size.width / bars
                    val heights = listOf(0.3f, 0.6f, 0.9f, 0.4f, 0.7f, 0.5f, 0.8f, 1.0f, 0.6f, 0.4f, 0.7f, 0.9f, 0.5f, 0.3f, 0.8f, 0.6f, 0.9f, 0.4f, 0.7f, 0.5f, 0.6f, 0.3f)
                    heights.forEachIndexed { index, h ->
                        val barH = size.height * h * 0.7f
                        drawLine(
                            brush = Brush.verticalGradient(listOf(Violet, Aqua, SpotifyGreen)),
                            start = Offset(step * index + step / 2, (size.height - barH) / 2),
                            end = Offset(step * index + step / 2, (size.height + barH) / 2),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            if (uiState.isLoading) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = SpotifyGreen)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        uiState.statusMessage ?: "Creating smart playlist...",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Button(
                    onClick = { viewModel.generateVibePlaylist() },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color(0xFF07130B))
                ) {
                    Text("Generate ${uiState.selectedVibe} (${uiState.selectedSubVibe}) Playlist", fontWeight = FontWeight.Bold)
                }
            }

            uiState.createdPlaylist?.let { playlist ->
                Spacer(Modifier.height(20.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF171B20)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Smart Playlist Created! ♫", color = SpotifyGreen, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(playlist.name, color = Color.White, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(playlist.uri)))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF28313A))
                        ) {
                            Text("Open in Spotify", color = Color.White)
                        }
                    }
                }
            }

            uiState.error?.let { err ->
                Spacer(Modifier.height(16.dp))
                Text(err, color = Color(0xFFFF8585), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
