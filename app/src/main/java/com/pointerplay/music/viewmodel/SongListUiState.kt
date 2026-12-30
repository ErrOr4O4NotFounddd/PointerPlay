package com.pointerplay.music.viewmodel

import com.pointerplay.music.data.model.AlbumGroup
import com.pointerplay.music.data.model.ArtistGroup
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.data.model.LibraryTab
import com.pointerplay.music.data.model.SettingsState
import com.pointerplay.music.data.model.SortOrder

data class SongListUiState(
    val allSongs: List<AudioTrack> = emptyList(),
    val filteredSongs: List<AudioTrack> = emptyList(),
    val albums: List<AlbumGroup> = emptyList(),
    val artists: List<ArtistGroup> = emptyList(),
    val selectedTab: LibraryTab = LibraryTab.SONGS,
    val sortOrder: SortOrder = SortOrder.TITLE_ASC,
    val searchQuery: String = "",
    val hideShortAudio: Boolean = true,
    val selectedTrackId: Long? = null,
    val settings: SettingsState = SettingsState(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val hasScannedOnce: Boolean = false
) {
    val totalLibraryCount: Int get() = allSongs.size
    val hiddenShortCount: Int
        get() = allSongs.count { it.duration < MIN_FULL_TRACK_DURATION_MS }

    val activeTabCount: Int
        get() = when (selectedTab) {
            LibraryTab.SONGS -> filteredSongs.size
            LibraryTab.ALBUMS -> albums.size
            LibraryTab.ARTISTS -> artists.size
            LibraryTab.PLAYLIST -> 0
        }

    val currentPreviewIndex: Int
        get() {
            if (filteredSongs.isEmpty()) return -1
            val found = selectedTrackId?.let { id -> filteredSongs.indexOfFirst { it.id == id } } ?: -1
            return if (found >= 0) found else 0
        }

    val currentPreviewTrack: AudioTrack?
        get() = filteredSongs.getOrNull(currentPreviewIndex)

    val nextPreviewTrack: AudioTrack?
        get() = when {
            filteredSongs.size <= 1 -> null
            else -> filteredSongs[(currentPreviewIndex + 1) % filteredSongs.size]
        }

    companion object {
        const val MIN_FULL_TRACK_DURATION_MS = 30_000L
    }
}
