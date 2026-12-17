package com.example.vybz.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.vybz.data.SpotifyRepository
import com.example.vybz.model.Playlist
import com.example.vybz.model.Track
import com.example.vybz.network.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VibeUiState(
    val selectedVibe: String = "Focus",
    val selectedSubVibe: String = "Deep Focus",
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val createdPlaylist: Playlist? = null,
    val error: String? = null,
    val tokenExpired: Boolean = false
)

class VibePlaylistViewModel(
    private val repository: SpotifyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(VibeUiState())
    val uiState: StateFlow<VibeUiState> = _uiState.asStateFlow()

    fun selectVibe(vibe: String, subVibe: String = getDefaultSubVibe(vibe)) {
        _uiState.update { it.copy(selectedVibe = vibe, selectedSubVibe = subVibe, error = null, createdPlaylist = null) }
    }

    private fun getDefaultSubVibe(vibe: String): String {
        return when (vibe) {
            "Focus" -> "Deep Focus"
            "Workout" -> "Cardio Beast"
            "Chill" -> "Lo-Fi Beats"
            "Party" -> "Club Hits"
            else -> "Vibes"
        }
    }

    fun generateVibePlaylist() {
        val vibe = _uiState.value.selectedVibe
        val subVibe = _uiState.value.selectedSubVibe
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = "Analyzing your favorite genres and artists...", error = null, createdPlaylist = null) }

            // 1. Get Top Artists to extract rich preferences
            when (val artistsResult = repository.getTopArtists()) {
                is ApiResult.TokenExpired -> {
                    _uiState.update { it.copy(isLoading = false, tokenExpired = true) }
                    return@launch
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, error = artistsResult.message) }
                    return@launch
                }
                is ApiResult.Success -> {
                    val artists = artistsResult.data?.items.orEmpty().filterNotNull()
                    val topArtistNames = artists.take(3).mapNotNull { it?.name }
                    val topGenres = artists.flatMap { it?.genres.orEmpty() }.filterNotNull().distinct().take(3)

                    _uiState.update { it.copy(statusMessage = "Crossing '$subVibe' with your music taste...") }

                    // 2. Build intelligent multi-queries respecting limit=10 per search call
                    val searchQueries = mutableListOf<String>()
                    searchQueries.add("$vibe $subVibe")
                    topGenres.forEach { genre ->
                        if (genre.isNotBlank()) searchQueries.add("$genre $vibe")
                    }
                    topArtistNames.forEach { artist ->
                        if (artist.isNotBlank()) searchQueries.add("$artist $vibe")
                    }
                    searchQueries.add("$subVibe instrumental")
                    searchQueries.add("$vibe hits 2026")

                    val collectedTracks = mutableListOf<Track>()
                    for (q in searchQueries.distinct()) {
                        when (val searchResult = repository.searchTracks(q)) {
                            is ApiResult.TokenExpired -> {
                                _uiState.update { it.copy(isLoading = false, tokenExpired = true) }
                                return@launch
                            }
                            is ApiResult.Error -> {
                                // Continue with other queries resiliently
                            }
                            is ApiResult.Success -> {
                                val tracks = searchResult.data?.tracks?.items
                                if (tracks != null) {
                                    for (track in tracks) {
                                        if (track != null && !track.id.isNullOrBlank() && !track.uri.isNullOrBlank()) {
                                            collectedTracks.add(track)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val uniqueTracks = collectedTracks
                        .distinctBy { it.id }
                        .take(28)
                    if (uniqueTracks.isEmpty()) {
                        _uiState.update { it.copy(isLoading = false, error = "No compatible tracks found for this Vibe.") }
                        return@launch
                    }

                    _uiState.update { it.copy(statusMessage = "Creating playlist '$vibe - $subVibe'...") }

                    // 3. Create playlist
                    when (val createResult = repository.createPlaylist(name = "$vibe ($subVibe) Vybz", description = "Smart playlist generated by Vybz combining $vibe and your preferences.")) {
                        is ApiResult.TokenExpired -> {
                            _uiState.update { it.copy(isLoading = false, tokenExpired = true) }
                            return@launch
                        }
                        is ApiResult.Error -> {
                            _uiState.update { it.copy(isLoading = false, error = createResult.message) }
                            return@launch
                        }
                        is ApiResult.Success -> {
                            val playlist = createResult.data
                            if (playlist == null || playlist.id.isBlank()) {
                                _uiState.update { it.copy(isLoading = false, error = "Error creating playlist: Invalid ID.") }
                                return@launch
                            }
                            _uiState.update { it.copy(statusMessage = "Adding ${uniqueTracks.size} selected tracks...") }

                            // 4. Add tracks to playlist
                            val uris = uniqueTracks.mapNotNull { it?.uri }
                            when (val addResult = repository.addTracksToPlaylist(playlist.id, uris)) {
                                is ApiResult.TokenExpired -> {
                                    _uiState.update { it.copy(isLoading = false, tokenExpired = true) }
                                    return@launch
                                }
                                is ApiResult.Error -> {
                                    _uiState.update { it.copy(isLoading = false, error = addResult.message) }
                                    return@launch
                                }
                                is ApiResult.Success -> {
                                    _uiState.update {
                                        it.copy(
                                            isLoading = false,
                                            statusMessage = "Playlist created successfully!",
                                            createdPlaylist = playlist
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

class VibePlaylistViewModelFactory(
    private val repository: SpotifyRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(VibePlaylistViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return VibePlaylistViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
