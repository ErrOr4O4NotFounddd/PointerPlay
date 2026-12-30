package com.pointerplay.music.viewmodel

import com.pointerplay.music.data.local.ToneActionItem
import com.pointerplay.music.data.local.TrackBackgroundEntity
import com.pointerplay.music.data.model.AlbumGroup
import com.pointerplay.music.data.model.ArtistGroup
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.data.model.LibraryTab
import com.pointerplay.music.data.model.PlaybackUiState
import com.pointerplay.music.data.model.PlaylistRecord
import com.pointerplay.music.data.model.SettingsState
import com.pointerplay.music.data.model.SortOrder
import com.pointerplay.music.data.model.isCallOrVoiceRecording

data class SongListUiState(
    val allSongs: List<AudioTrack> = emptyList(),
    val filteredSongs: List<AudioTrack> = emptyList(),
    val albums: List<AlbumGroup> = emptyList(),
    val artists: List<ArtistGroup> = emptyList(),
    val playlists: List<PlaylistRecord> = emptyList(),
    val filteredPlaylists: List<PlaylistRecord> = emptyList(),
    val customTrackOrder: Map<Long, Int> = emptyMap(),
    val trackBackgrounds: Map<Long, TrackBackgroundEntity> = emptyMap(),
    val selectedTab: LibraryTab = LibraryTab.SONGS,
    val sortOrder: SortOrder = SortOrder.TITLE_ASC,
    val searchQuery: String = "",
    val hideShortAudio: Boolean = true,
    val hideRecordings: Boolean = true,
    val settings: SettingsState = SettingsState(),
    val playback: PlaybackUiState = PlaybackUiState(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val hasScannedOnce: Boolean = false,
    val toastMessage: ToastEvent? = null
) {
    val totalLibraryCount: Int get() = allSongs.size

    val hiddenShortCount: Int
        get() = allSongs.count { it.duration < MIN_FULL_TRACK_DURATION_MS }

    val hiddenRecordingsCount: Int
        get() = allSongs.count { isCallOrVoiceRecording(it) }

    val activeFilterCount: Int
        get() = (if (hideShortAudio) 1 else 0) + (if (hideRecordings) 1 else 0)

    val activeTabCount: Int
        get() = when (selectedTab) {
            LibraryTab.SONGS -> filteredSongs.size
            LibraryTab.ALBUMS -> albums.size
            LibraryTab.ARTISTS -> artists.size
            LibraryTab.PLAYLIST -> filteredPlaylists.size
        }

    companion object {
        const val MIN_FULL_TRACK_DURATION_MS = 30_000L
    }
}

data class ToastEvent(
    val id: Long,
    val message: String,
    val actions: List<ToneActionItem> = emptyList(),
    val durationMs: Long = 2_300L
)
