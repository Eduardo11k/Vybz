package com.example.vybz.viewmodel

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.vybz.data.SpotifyRepository
import com.example.vybz.model.Artist
import com.example.vybz.network.ApiResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class WrappedTheme(val displayName: String) {
    CYBERPUNK("Cyberpunk Neon"),
    PASTEL("Minimalista Pastel"),
    VINYL("Vintage Vinyl")
}

data class WrappedCardUiState(
    val isLoading: Boolean = false,
    val topArtists: List<Artist> = emptyList(),
    val error: String? = null,
    val tokenExpired: Boolean = false,
    val selectedTheme: WrappedTheme = WrappedTheme.CYBERPUNK,
    val customTitle: String = "Meu Spotify Wrapped by Vybz",
    val isSharing: Boolean = false,
    val shareStatusMessage: String? = null
)

class WrappedCardViewModel(
    private val repository: SpotifyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WrappedCardUiState())
    val uiState: StateFlow<WrappedCardUiState> = _uiState.asStateFlow()

    fun selectTheme(theme: WrappedTheme) {
        _uiState.update { it.copy(selectedTheme = theme) }
    }

    fun updateCustomTitle(title: String) {
        _uiState.update { it.copy(customTitle = title) }
    }

    fun loadWrappedData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            // Try short_term first (recent 4 weeks)
            when (val result = repository.getTopArtists(timeRange = "short_term", limit = 5)) {
                is ApiResult.TokenExpired -> {
                    _uiState.update { it.copy(isLoading = false, tokenExpired = true) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, error = result.message) }
                }
                is ApiResult.Success -> {
                    val artists = result.data.items.orEmpty().filterNotNull()
                    if (artists.isNotEmpty()) {
                        _uiState.update { it.copy(isLoading = false, topArtists = artists) }
                    } else {
                        // Fallback to medium_term (6 months) if short_term is empty
                        when (val mediumResult = repository.getTopArtists(timeRange = "medium_term", limit = 5)) {
                            is ApiResult.Success -> {
                                _uiState.update {
                                    it.copy(
                                        isLoading = false,
                                        topArtists = mediumResult.data.items.orEmpty().filterNotNull()
                                    )
                                }
                            }
                            else -> {
                                _uiState.update { it.copy(isLoading = false, topArtists = emptyList()) }
                            }
                        }
                    }
                }
            }
        }
    }

    fun shareWrappedCard(context: Context, onShareReady: (Intent) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isSharing = true, shareStatusMessage = "A descarregar fotos dos artistas...") }
            try {
                val state = _uiState.value
                val bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bitmap)

                val bgHex = when (state.selectedTheme) {
                    WrappedTheme.CYBERPUNK -> "#0B0715"
                    WrappedTheme.PASTEL -> "#121215"
                    WrappedTheme.VINYL -> "#141210"
                }
                canvas.drawColor(android.graphics.Color.parseColor(bgHex))

                val accentHex = when (state.selectedTheme) {
                    WrappedTheme.CYBERPUNK -> "#00FF66"
                    WrappedTheme.PASTEL -> "#A8E6CF"
                    WrappedTheme.VINYL -> "#FFB703"
                }

                // Draw Custom Title
                val paint = Paint().apply {
                    color = android.graphics.Color.parseColor(accentHex)
                    textSize = 52f
                    isAntiAlias = true
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                canvas.drawText(state.customTitle.uppercase(), 80f, 160f, paint)

                // Draw Main Header
                paint.textSize = 72f
                paint.color = android.graphics.Color.WHITE
                canvas.drawText("Os teus Top Artistas", 80f, 260f, paint)

                val imageLoader = ImageLoader(context)
                val paintBitmap = Paint().apply { isAntiAlias = true; isFilterBitmap = true }
                val borderPaint = Paint().apply {
                    isAntiAlias = true
                    style = Paint.Style.STROKE
                    strokeWidth = 6f
                    color = android.graphics.Color.parseColor(accentHex)
                }

                state.topArtists.forEachIndexed { idx, artist ->
                    val yPos = (400 + idx * 240).toFloat()

                    // Draw Rank (#1, #2...)
                    paint.textSize = 56f
                    paint.color = android.graphics.Color.parseColor(accentHex)
                    canvas.drawText("#${idx + 1}", 80f, yPos + 95f, paint)

                    val imageUrl = artist.images?.firstOrNull()?.url
                    var artistBitmap: Bitmap? = null
                    if (imageUrl != null) {
                        val request = ImageRequest.Builder(context)
                            .data(imageUrl)
                            .allowHardware(false)
                            .build()
                        val result = (imageLoader.execute(request) as? SuccessResult)?.drawable
                        artistBitmap = (result as? BitmapDrawable)?.bitmap
                    }

                    val imgX = 200f
                    val imgY = yPos + 10f
                    val imgSize = 150f

                    if (artistBitmap != null) {
                        canvas.save()
                        val clipPath = Path().apply {
                            addCircle(imgX + imgSize / 2f, imgY + imgSize / 2f, imgSize / 2f, Path.Direction.CW)
                        }
                        canvas.clipPath(clipPath)
                        val scaled = Bitmap.createScaledBitmap(artistBitmap, imgSize.toInt(), imgSize.toInt(), true)
                        canvas.drawBitmap(scaled, imgX, imgY, paintBitmap)
                        canvas.restore()

                        // Draw accent border ring
                        canvas.drawCircle(imgX + imgSize / 2f, imgY + imgSize / 2f, imgSize / 2f, borderPaint)
                    } else {
                        paintBitmap.color = android.graphics.Color.parseColor("#2A313A")
                        canvas.drawCircle(imgX + imgSize / 2f, imgY + imgSize / 2f, imgSize / 2f, paintBitmap)
                        canvas.drawCircle(imgX + imgSize / 2f, imgY + imgSize / 2f, imgSize / 2f, borderPaint)
                    }

                    // Draw Artist Name
                    paint.textSize = 54f
                    paint.color = android.graphics.Color.WHITE
                    canvas.drawText(artist.name, 400f, yPos + 95f, paint)
                }

                // Draw Footer
                val footerPaint = Paint().apply {
                    color = android.graphics.Color.parseColor(accentHex)
                    textSize = 42f
                    isAntiAlias = true
                    typeface = android.graphics.Typeface.DEFAULT
                }
                canvas.drawText("Partilhado via Vybz ♫", 80f, 1800f, footerPaint)

                _uiState.update { it.copy(shareStatusMessage = "A guardar imagem...") }
                val cachePath = File(context.cacheDir, "images")
                cachePath.mkdirs()
                val imageFile = File(cachePath, "wrapped_card.png")
                FileOutputStream(imageFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                    stream.flush()
                }

                val imageUri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imageFile)

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, imageUri)
                    putExtra(Intent.EXTRA_TEXT, "Os meus artistas mais ouvidos no Spotify no momento 🎧✨ (Criado com Vybz)")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                _uiState.update { it.copy(isSharing = false, shareStatusMessage = null) }
                withContext(Dispatchers.Main) {
                    onShareReady(shareIntent)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSharing = false, shareStatusMessage = null, error = "Erro ao gerar imagem: ${e.message}") }
            }
        }
    }
}

class WrappedCardViewModelFactory(
    private val repository: SpotifyRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WrappedCardViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return WrappedCardViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
