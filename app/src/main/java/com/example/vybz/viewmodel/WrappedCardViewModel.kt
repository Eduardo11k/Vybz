package com.example.vybz.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vybz.data.SpotifyRepository
import com.example.vybz.model.Artist
import com.example.vybz.network.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WrappedCardUiState(
    val isLoading: Boolean = false,
    val topArtists: List<Artist> = emptyList(),
    val error: String? = null,
    val tokenExpired: Boolean = false
)

class WrappedCardViewModel(
    private val repository: SpotifyRepository = SpotifyRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(WrappedCardUiState())
    val uiState: StateFlow<WrappedCardUiState> = _uiState.asStateFlow()

    fun loadWrappedData(accessToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            // Try short_term first (recent 4 weeks)
            when (val result = repository.getTopArtists(accessToken, timeRange = "short_term", limit = 5)) {
                is ApiResult.TokenExpired -> {
                    _uiState.update { it.copy(isLoading = false, tokenExpired = true) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, error = result.message) }
                }
                is ApiResult.Success -> {
                    val artists = result.data.items
                    if (artists.isNotEmpty()) {
                        _uiState.update { it.copy(isLoading = false, topArtists = artists) }
                    } else {
                        // Fallback to medium_term (6 months) if short_term is empty
                        when (val mediumResult = repository.getTopArtists(accessToken, timeRange = "medium_term", limit = 5)) {
                            is ApiResult.Success -> {
                                _uiState.update { it.copy(isLoading = false, topArtists = mediumResult.data.items) }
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
}
