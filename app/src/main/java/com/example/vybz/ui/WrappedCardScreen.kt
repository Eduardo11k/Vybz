package com.example.vybz.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.vybz.data.SpotifyRepository
import com.example.vybz.viewmodel.WrappedCardViewModel
import com.example.vybz.viewmodel.WrappedCardViewModelFactory
import java.io.File
import java.io.FileOutputStream

private val Night = Color(0xFF090B0E)
private val SpotifyGreen = Color(0xFF1ED760)
private val Violet = Color(0xFFB56BFF)
private val PinkAccent = Color(0xFFE783B9)

@Composable
fun WrappedCardScreen(
    repository: SpotifyRepository,
    viewModel: WrappedCardViewModel = viewModel(factory = WrappedCardViewModelFactory(repository)),
    onBack: () -> Unit,
    onLogout: () -> Unit = {},
    onReauthRequired: () -> Unit,
    modifier: Modifier = Modifier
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

    Box(modifier = modifier.fillMaxSize().background(Night)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171B20))
                ) {
                    Text("← Voltar", color = Color.White)
                }
                Text(
                    "Vybz Wrapped",
                    color = SpotifyGreen,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A1519))
                ) {
                    Text("Sair", color = Color(0xFFFF8585), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(16.dp))

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SpotifyGreen)
                }
            } else {
                // Wrapped Card Preview
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF13171D)),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Brush.linearGradient(listOf(Violet, SpotifyGreen, PinkAccent))),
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
                            Text("VYBZ RECENT WRAPPED", color = SpotifyGreen, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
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
                                        .background(Color(0xFF1A2129))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "#${index + 1}",
                                        color = SpotifyGreen,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(Modifier.width(16.dp))
                                    Text(
                                        artist.name,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyLarge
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

                        Text("Partilhe nas suas Redes Sociais ♫", color = Color(0xFFAFB5BC), style = MaterialTheme.typography.labelSmall)
                    }
                }

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = {
                        runCatching {
                            val bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
                            val canvas = android.graphics.Canvas(bitmap)
                            canvas.drawColor(android.graphics.Color.parseColor("#090B0E"))
                            val paint = android.graphics.Paint().apply {
                                color = android.graphics.Color.WHITE
                                textSize = 64f
                                isAntiAlias = true
                                typeface = android.graphics.Typeface.DEFAULT_BOLD
                            }
                            canvas.drawText("Vybz Wrapped 2026", 80f, 160f, paint)
                            paint.textSize = 42f
                            paint.color = android.graphics.Color.parseColor("#1ED760")
                            canvas.drawText("Os meus Top Artistas:", 80f, 250f, paint)

                            paint.textSize = 48f
                            paint.color = android.graphics.Color.WHITE
                            uiState.topArtists.forEachIndexed { idx, artist ->
                                canvas.drawText("${idx + 1}. ${artist.name}", 80f, (380 + idx * 110).toFloat(), paint)
                            }

                            val cachePath = File(context.cacheDir, "images")
                            cachePath.mkdirs()
                            val stream = FileOutputStream(File(cachePath, "wrapped_card.png"))
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                            stream.close()

                            val imagePath = File(context.cacheDir, "images/wrapped_card.png")
                            val imageUri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imagePath)

                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, imageUri)
                                putExtra(Intent.EXTRA_TEXT, "Confere o meu Vybz Wrapped no Spotify! ♫")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Partilhar Vybz Wrapped via"))
                        }
                    },
                    enabled = uiState.topArtists.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color(0xFF07130B))
                ) {
                    Text("Partilhar Cartão (WhatsApp / Instagram)", fontWeight = FontWeight.Bold)
                }
            }

            uiState.error?.let { err ->
                Spacer(Modifier.height(12.dp))
                Text(err, color = Color(0xFFFF8585), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
