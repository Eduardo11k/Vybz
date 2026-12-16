package com.example.vybz.data

import com.example.vybz.model.AddItemsRequest
import com.example.vybz.model.CreatePlaylistRequest
import com.example.vybz.model.Playlist
import com.example.vybz.model.SnapshotResponse
import com.example.vybz.model.TopArtistsResponse
import com.example.vybz.model.TrackSearchResponse
import com.example.vybz.network.ApiResult
import com.example.vybz.network.AuthInterceptor
import com.example.vybz.network.SpotifyApiService
import com.example.vybz.network.safeApiCall
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SpotifyRepository(
    tokenStorage: AuthTokenStorage? = null,
    private val apiService: SpotifyApiService = Retrofit.Builder()
        .baseUrl("https://api.spotify.com/")
        .client(
            OkHttpClient.Builder().let { builder ->
                if (tokenStorage != null) {
                    builder.addInterceptor(AuthInterceptor(tokenStorage))
                }
                builder.build()
            }
        )
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(SpotifyApiService::class.java)
) {

    suspend fun getTopArtists(
        timeRange: String = "medium_term",
        limit: Int = 10
    ): ApiResult<TopArtistsResponse> {
        return safeApiCall {
            apiService.getTopArtists(timeRange = timeRange, limit = limit)
        }
    }

    suspend fun searchTracks(query: String): ApiResult<TrackSearchResponse> {
        return safeApiCall {
            apiService.searchTracks(query = query)
        }
    }

    suspend fun createPlaylist(
        name: String,
        description: String
    ): ApiResult<Playlist> {
        return safeApiCall {
            apiService.createPlaylist(
                CreatePlaylistRequest(name = name, description = description, public = true)
            )
        }
    }

    suspend fun addTracksToPlaylist(
        playlistId: String,
        uris: List<String>
    ): ApiResult<SnapshotResponse> {
        return safeApiCall {
            apiService.addTracksToPlaylist(
                playlistId = playlistId,
                request = AddItemsRequest(uris = uris)
            )
        }
    }
}
