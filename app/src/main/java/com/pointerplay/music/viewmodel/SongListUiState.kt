package com.pointerplay.music.viewmodel

import com.pointerplay.music.data.model.AudioTrack

data class SongListUiState(
    val allSongs: List<AudioTrack> = emptyList(),
    val filteredSongs: List<AudioTrack> = emptyList(),
    val searchQuery: String = "",
    val hideShortAudio: Boolean = true,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val hasScannedOnce: Boolean = false
) {
    val totalLibraryCount: Int get() = allSongs.size
    val visibleCount: Int get() = filteredSongs.size
    val isFilteringActive: Boolean get() = searchQuery.isNotBlank() || hideShortAudio
    val hiddenShortCount: Int
        get() = if (hideShortAudio) allSongs.count { it.duration < MIN_FULL_TRACK_DURATION_MS } else 0

    companion object {
        const val MIN_FULL_TRACK_DURATION_MS = 30_000L
    }
}
