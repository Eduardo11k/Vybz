package com.example.vybz.data

import com.example.vybz.model.AddItemsRequest
import com.example.vybz.model.CreatePlaylistRequest
import com.example.vybz.model.Playlist
import com.example.vybz.model.SnapshotResponse
import com.example.vybz.model.TopArtistsResponse
import com.example.vybz.model.TrackSearchResponse
import com.example.vybz.network.ApiResult
import com.example.vybz.network.SpotifyApiService
import com.example.vybz.network.safeApiCall
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SpotifyRepository(
    private val apiService: SpotifyApiService = Retrofit.Builder()
        .baseUrl("https://api.spotify.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(SpotifyApiService::class.java)
) {

    suspend fun getTopArtists(
        accessToken: String,
        timeRange: String = "medium_term",
        limit: Int = 10
    ): ApiResult<TopArtistsResponse> {
        return safeApiCall {
            apiService.getTopArtists("Bearer $accessToken", timeRange = timeRange, limit = limit)
        }
    }

    suspend fun searchTracks(accessToken: String, query: String): ApiResult<TrackSearchResponse> {
        return safeApiCall {
            apiService.searchTracks("Bearer $accessToken", query = query)
        }
    }

    suspend fun createPlaylist(
        accessToken: String,
        name: String,
        description: String
    ): ApiResult<Playlist> {
        return safeApiCall {
            apiService.createPlaylist(
                "Bearer $accessToken",
                CreatePlaylistRequest(name = name, description = description, public = true)
            )
        }
    }

    suspend fun addTracksToPlaylist(
        accessToken: String,
        playlistId: String,
        uris: List<String>
    ): ApiResult<SnapshotResponse> {
        return safeApiCall {
            apiService.addTracksToPlaylist(
                "Bearer $accessToken",
                playlistId = playlistId,
                request = AddItemsRequest(uris = uris)
            )
        }
    }
}
