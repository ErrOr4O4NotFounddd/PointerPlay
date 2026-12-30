package com.pointerplay.music.data.model

import android.net.Uri

enum class LibraryTab(val label: String) {
    SONGS("SONGS"),
    ALBUMS("ALBUMS"),
    ARTISTS("ARTISTS"),
    PLAYLIST("PLAYLIST")
}

enum class SortOrder(val label: String) {
    TITLE_ASC("Title A–Z"),
    TITLE_DESC("Title Z–A"),
    DATE_ADDED_DESC("Date Added Newest"),
    DURATION_DESC("Duration")
}

data class AlbumGroup(
    val key: String,
    val name: String,
    val artist: String,
    val albumArtUri: Uri?,
    val songs: List<AudioTrack>
)

data class ArtistGroup(
    val name: String,
    val albumArtUri: Uri?,
    val albumCount: Int,
    val songs: List<AudioTrack>
)
