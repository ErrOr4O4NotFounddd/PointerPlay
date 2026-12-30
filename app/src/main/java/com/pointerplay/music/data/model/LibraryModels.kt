package com.pointerplay.music.data.model

import android.net.Uri
import androidx.compose.runtime.Immutable

enum class LibraryTab(val label: String) {
    SONGS("SONGS"),
    ALBUMS("ALBUMS"),
    ARTISTS("ARTISTS"),
    PLAYLIST("PLAYLIST")
}

enum class SortOrder(val label: String) {
    TITLE_ASC("Title (A–Z)"),
    TITLE_DESC("Title (Z–A)"),
    DATE_ADDED_DESC("Date Added (Newest)"),
    DATE_ADDED_ASC("Date Added (Oldest)"),
    DURATION_DESC("Duration (Longest)"),
    DURATION_ASC("Duration (Shortest)"),
    ARTIST_ASC("Artist (A–Z)"),
    CUSTOM_ORDER("Custom Order (Drag & Drop)");

    val isAlphabetical: Boolean
        get() = this == TITLE_ASC || this == TITLE_DESC

    val supportsDragReorder: Boolean
        get() = this == CUSTOM_ORDER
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

@Immutable
data class PlaylistRecord(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val sortMode: SortOrder,
    val orderedTrackIds: List<Long>,
    val tracks: List<AudioTrack>
) {
    val songCount: Int get() = tracks.size
    val totalDurationMs: Long get() = tracks.sumOf { it.duration }
    val artworkUris: List<Uri>
        get() = tracks.mapNotNull { it.albumArtUri }.distinct().take(4)
    val trackIdSet: Set<Long> get() = orderedTrackIds.toSet()
}
