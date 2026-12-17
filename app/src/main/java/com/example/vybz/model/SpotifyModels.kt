package com.example.vybz.model

import com.google.gson.annotations.SerializedName

data class TopArtistsResponse(
    @SerializedName("items") val items: List<Artist?>? = null
)

data class ImageObject(
    @SerializedName("url") val url: String,
    @SerializedName("height") val height: Int?,
    @SerializedName("width") val width: Int?
)

data class Artist(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("genres") val genres: List<String>,
    @SerializedName("images") val images: List<ImageObject>?
)

data class TrackSearchResponse(
    @SerializedName("tracks") val tracks: TrackPaging? = null
)

data class TrackPaging(
    @SerializedName("items") val items: List<Track?>? = null
)

data class Track(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("uri") val uri: String,
    @SerializedName("artists") val artists: List<Artist>
)

data class CreatePlaylistRequest(
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String,
    @SerializedName("public") val public: Boolean
)

data class Playlist(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("uri") val uri: String
)

data class AddItemsRequest(
    @SerializedName("uris") val uris: List<String>
)

data class SnapshotResponse(
    @SerializedName("snapshot_id") val snapshotId: String
)
