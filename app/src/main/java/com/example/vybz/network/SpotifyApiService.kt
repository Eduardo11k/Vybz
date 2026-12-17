package com.example.vybz.network

import com.example.vybz.model.AddItemsRequest
import com.example.vybz.model.CreatePlaylistRequest
import com.example.vybz.model.Playlist
import com.example.vybz.model.SnapshotResponse
import com.example.vybz.model.TopArtistsResponse
import com.example.vybz.model.TrackSearchResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SpotifyApiService {

    @GET("v1/me/top/artists")
    suspend fun getTopArtists(
        @Query("time_range") timeRange: String = "medium_term",
        @Query("limit") limit: Int = 10
    ): TopArtistsResponse

    @GET("v1/search")
    suspend fun searchTracks(
        @Query("q") query: String,
        @Query("type") type: String = "track",
        @Query("limit") limit: Int = 10
    ): TrackSearchResponse

    @POST("v1/me/playlists")
    suspend fun createPlaylist(
        @Body request: CreatePlaylistRequest
    ): Playlist

    @POST("v1/playlists/{playlist_id}/items")
    suspend fun addTracksToPlaylist(
        @Path("playlist_id") playlistId: String,
        @Body request: AddItemsRequest
    ): SnapshotResponse
}
