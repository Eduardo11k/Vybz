package com.example.vybz.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.vybz.data.SpotifyRepository
import com.example.vybz.viewmodel.WrappedCardViewModel
import com.example.vybz.viewmodel.WrappedCardViewModelFactory
import com.example.vybz.viewmodel.WrappedTheme

data class ThemePalette(
    val bg: Color,
    val cardBg: Color,
    val accent: Color,
    val secondary: Color,
    val border: Brush
)

@Composable
fun WrappedCardScreen(
    repository: SpotifyRepository,
    modifier: Modifier = Modifier,
    viewModel: WrappedCardViewModel = viewModel(factory = WrappedCardViewModelFactory(repository)),
    onBack: () -> Unit,
    onLogout: () -> Unit = {},
    onReauthRequired: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.loadWrappedData()
    }

    LaunchedEffect(uiState.tokenExpired) {
        if (uiState.tokenExpired) {
            onReauthRequired()
        }
    }

    val palette = when (uiState.selectedTheme) {
        WrappedTheme.CYBERPUNK -> ThemePalette(
            bg = Color(0xFF0B0715),
            cardBg = Color(0xFF151028),
            accent = Color(0xFF00FF66),
            secondary = Color(0xFFFF007F),
            border = Brush.linearGradient(listOf(Color(0xFFFF007F), Color(0xFF00FF66), Color(0xFF00E5FF)))
        )
        WrappedTheme.PASTEL -> ThemePalette(
            bg = Color(0xFF121215),
            cardBg = Color(0xFF1E1E24),
            accent = Color(0xFFA8E6CF),
            secondary = Color(0xFFFFD3B6),
            border = Brush.linearGradient(listOf(Color(0xFFA8E6CF), Color(0xFFFFD3B6), Color(0xFFD4A5A5)))
        )
        WrappedTheme.VINYL -> ThemePalette(
            bg = Color(0xFF141210),
            cardBg = Color(0xFF211D1A),
            accent = Color(0xFFFFB703),
            secondary = Color(0xFFFB8500),
            border = Brush.linearGradient(listOf(Color(0xFFFFB703), Color(0xFFFB8500), Color(0xFFD4A5A5)))
        )
    }

    Box(modifier = modifier.fillMaxSize().background(palette.bg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onBack,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.cardBg)
                ) {
                    Text("← Voltar", color = Color.White, maxLines = 1, softWrap = false)
                }
                Text(
                    "Wrapped Studio",
                    color = palette.accent,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = onLogout,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A1519))
                ) {
                    Text("Sair", color = Color(0xFFFF8585), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }

            Spacer(Modifier.height(12.dp))

            // Theme Selector Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WrappedTheme.entries.forEach { theme ->
                    val isSelected = uiState.selectedTheme == theme
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.selectTheme(theme) },
                        color = if (isSelected) palette.accent.copy(alpha = 0.25f) else palette.cardBg,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) palette.accent else Color.White.copy(alpha = 0.15f))
                    ) {
                        Text(
                            text = theme.displayName,
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = if (isSelected) palette.accent else Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Custom Title Text Field
            OutlinedTextField(
                value = uiState.customTitle,
                onValueChange = { viewModel.updateCustomTitle(it) },
                label = { Text("Título / Vibe Personalizada", color = Color.Gray) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(Modifier.height(12.dp))

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accent)
                }
            } else {
                // Wrapped Card Preview
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(uiState.customTitle.uppercase(), color = palette.accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.height(4.dp))
                            Text("Os teus Top Artistas", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            uiState.topArtists.forEachIndexed { index, artist ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.bg)
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "#${index + 1}",
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(Modifier.width(12.dp))

                                    val imageUrl = artist.images?.firstOrNull()?.url
                                    if (imageUrl != null) {
                                        AsyncImage(
                                            model = imageUrl,
                                            contentDescription = artist.name,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(palette.cardBg),
                                            contentScale = ContentScale.Crop
                                        )
                                        Spacer(Modifier.width(12.dp))
                                    }

                                    Text(
                                        artist.name,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (uiState.topArtists.isEmpty()) {
                                Text(
                                    "Ainda sem dados suficientes recentes no Spotify. Tenta ouvir algumas músicas e voltar aqui!",
                                    color = Color(0xFFAFB5BC),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Text("Partilhe nas suas Redes Sociais ♫", color = palette.secondary, style = MaterialTheme.typography.labelSmall)
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        viewModel.shareWrappedCard(context) { shareIntent ->
                            context.startActivity(Intent.createChooser(shareIntent, "Partilhar Vybz Wrapped via"))
                        }
                    },
                    enabled = uiState.topArtists.isNotEmpty() && !uiState.isSharing,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.Black)
                ) {
                    if (uiState.isSharing) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.Black, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(uiState.shareStatusMessage ?: "A gerar imagem...", fontWeight = FontWeight.Bold)
                    } else {
                        Text("Partilhar a vibe nos stories", fontWeight = FontWeight.Bold)
                    }
                }
            }

            uiState.error?.let { err ->
                Spacer(Modifier.height(12.dp))
                Text(err, color = Color(0xFFFF8585), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
