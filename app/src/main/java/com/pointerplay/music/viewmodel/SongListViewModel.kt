package com.pointerplay.music.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pointerplay.music.data.model.AlbumGroup
import com.pointerplay.music.data.model.ArtistGroup
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.data.model.LibraryTab
import com.pointerplay.music.data.model.SettingsState
import com.pointerplay.music.data.model.SortOrder
import com.pointerplay.music.data.repository.AudioRepository
import com.pointerplay.music.data.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.random.Random

class SongListViewModel(
    private val audioRepository: AudioRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState: MutableStateFlow<SongListUiState>
    val uiState: StateFlow<SongListUiState>

    private var scanJob: Job? = null

    init {
        val initialSettings = settingsRepository.loadSettings()
        _uiState = MutableStateFlow(
            SongListUiState(
                settings = initialSettings,
                hideShortAudio = initialSettings.hideShortAudio,
                sortOrder = initialSettings.defaultSortOrder
            )
        )
        uiState = _uiState.asStateFlow()
    }

    fun scanLibraryIfNeeded() {
        val current = _uiState.value
        if (!current.hasScannedOnce && !current.isLoading) {
            scanLibrary()
        }
    }

    fun scanLibrary() {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val songs = audioRepository.scanAudioFiles()
                _uiState.update { state ->
                    recomputeDerivedState(
                        state.copy(
                            allSongs = songs,
                            isLoading = false,
                            errorMessage = null,
                            hasScannedOnce = true
                        )
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to read audio files from device.",
                        hasScannedOnce = true
                    )
                }
            }
        }
    }

    fun onTabSelected(tab: LibraryTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { state ->
            recomputeDerivedState(state.copy(searchQuery = query))
        }
    }

    fun onToggleHideShortAudio() {
        onHideShortAudioChanged(!_uiState.value.hideShortAudio)
    }

    fun onHideShortAudioChanged(enabled: Boolean) {
        _uiState.update { state ->
            val updatedSettings = state.settings.copy(hideShortAudio = enabled)
            settingsRepository.saveSettings(updatedSettings)
            recomputeDerivedState(
                state.copy(
                    hideShortAudio = enabled,
                    settings = updatedSettings
                )
            )
        }
    }

    fun onSortOrderChanged(order: SortOrder) {
        _uiState.update { state ->
            recomputeDerivedState(state.copy(sortOrder = order))
        }
    }

    fun onDefaultSortOrderChanged(order: SortOrder) {
        _uiState.update { state ->
            val updatedSettings = state.settings.copy(defaultSortOrder = order)
            settingsRepository.saveSettings(updatedSettings)
            recomputeDerivedState(
                state.copy(
                    sortOrder = order,
                    settings = updatedSettings
                )
            )
        }
    }

    fun onGlassTransparencyChanged(value: Float) {
        updateSettings { it.copy(glassTransparency = value.coerceIn(0f, 1f)) }
    }

    fun onBlurIntensityChanged(value: Float) {
        updateSettings { it.copy(blurIntensity = value.coerceIn(0f, 1f)) }
    }

    fun onCrystalTouchFeedbackChanged(enabled: Boolean) {
        updateSettings { it.copy(crystalTouchFeedback = enabled) }
    }

    fun onPressMagnificationChanged(enabled: Boolean) {
        updateSettings { it.copy(pressMagnification = enabled) }
    }

    private fun updateSettings(transform: (SettingsState) -> SettingsState) {
        _uiState.update { state ->
            val updated = transform(state.settings)
            settingsRepository.saveSettings(updated)
            state.copy(settings = updated)
        }
    }

    fun onTrackSelected(track: AudioTrack) {
        _uiState.update { it.copy(selectedTrackId = track.id) }
    }

    fun onShufflePreview(): AudioTrack? {
        val songs = _uiState.value.filteredSongs
        if (songs.isEmpty()) return null
        val picked = if (songs.size == 1) {
            songs.first()
        } else {
            val currentId = _uiState.value.currentPreviewTrack?.id
            val candidates = songs.filter { it.id != currentId }
            candidates[Random.nextInt(candidates.size)]
        }
        _uiState.update { it.copy(selectedTrackId = picked.id) }
        return picked
    }

    fun onPreviewNext() {
        _uiState.update { state ->
            val songs = state.filteredSongs
            if (songs.isEmpty()) return@update state
            val nextIdx = (state.currentPreviewIndex + 1) % songs.size
            state.copy(selectedTrackId = songs[nextIdx].id)
        }
    }

    fun onPreviewPrevious() {
        _uiState.update { state ->
            val songs = state.filteredSongs
            if (songs.isEmpty()) return@update state
            val prevIdx = if (state.currentPreviewIndex <= 0) {
                songs.lastIndex
            } else {
                state.currentPreviewIndex - 1
            }
            state.copy(selectedTrackId = songs[prevIdx].id)
        }
    }

    private fun recomputeDerivedState(state: SongListUiState): SongListUiState {
        val locale = Locale.getDefault()
        val durationFiltered = if (state.hideShortAudio) {
            state.allSongs.filter { it.duration >= SongListUiState.MIN_FULL_TRACK_DURATION_MS }
        } else {
            state.allSongs
        }

        val trimmedQuery = state.searchQuery.trim()
        val matchingSongs = if (trimmedQuery.isEmpty()) {
            durationFiltered
        } else {
            durationFiltered.filter { track ->
                track.title.contains(trimmedQuery, ignoreCase = true) ||
                    track.artist.contains(trimmedQuery, ignoreCase = true) ||
                    track.album.contains(trimmedQuery, ignoreCase = true)
            }
        }

        val sortedSongs = sortTracks(matchingSongs, state.sortOrder, locale)
        val albums = buildAlbumGroups(matchingSongs, state.sortOrder, locale)
        val artists = buildArtistGroups(matchingSongs, state.sortOrder, locale)

        val validSelectedId = state.selectedTrackId?.takeIf { id ->
            sortedSongs.any { it.id == id }
        } ?: sortedSongs.firstOrNull()?.id

        return state.copy(
            filteredSongs = sortedSongs,
            albums = albums,
            artists = artists,
            selectedTrackId = validSelectedId
        )
    }

    private fun sortTracks(
        songs: List<AudioTrack>,
        order: SortOrder,
        locale: Locale
    ): List<AudioTrack> = when (order) {
        SortOrder.TITLE_ASC -> songs.sortedBy { it.title.lowercase(locale) }
        SortOrder.TITLE_DESC -> songs.sortedByDescending { it.title.lowercase(locale) }
        SortOrder.DATE_ADDED_DESC -> songs.sortedWith(
            compareByDescending<AudioTrack> { it.dateAdded }
                .thenBy { it.title.lowercase(locale) }
        )
        SortOrder.DURATION_DESC -> songs.sortedWith(
            compareByDescending<AudioTrack> { it.duration }
                .thenBy { it.title.lowercase(locale) }
        )
    }

    private fun buildAlbumGroups(
        songs: List<AudioTrack>,
        order: SortOrder,
        locale: Locale
    ): List<AlbumGroup> {
        val grouped = songs.groupBy { it.album.lowercase(locale) }
        val albums = grouped.map { (key, albumSongs) ->
            val sortedSongs = sortTracks(albumSongs, SortOrder.TITLE_ASC, locale)
            val distinctArtists = albumSongs.map { it.artist }.distinct()
            val displayArtist = if (distinctArtists.size == 1) {
                distinctArtists.first()
            } else {
                "Various Artists"
            }
            AlbumGroup(
                key = key,
                name = albumSongs.first().album,
                artist = displayArtist,
                albumArtUri = albumSongs.firstOrNull { it.albumArtUri != null }?.albumArtUri,
                songs = sortedSongs
            )
        }
        return when (order) {
            SortOrder.TITLE_ASC -> albums.sortedBy { it.name.lowercase(locale) }
            SortOrder.TITLE_DESC -> albums.sortedByDescending { it.name.lowercase(locale) }
            SortOrder.DATE_ADDED_DESC -> albums.sortedWith(
                compareByDescending<AlbumGroup> { group -> group.songs.maxOf { it.dateAdded } }
                    .thenBy { it.name.lowercase(locale) }
            )
            SortOrder.DURATION_DESC -> albums.sortedWith(
                compareByDescending<AlbumGroup> { group -> group.songs.sumOf { it.duration } }
                    .thenBy { it.name.lowercase(locale) }
            )
        }
    }

    private fun buildArtistGroups(
        songs: List<AudioTrack>,
        order: SortOrder,
        locale: Locale
    ): List<ArtistGroup> {
        val grouped = songs.groupBy { it.artist.lowercase(locale) }
        val artists = grouped.values.map { artistSongs ->
            val sortedSongs = sortTracks(artistSongs, SortOrder.TITLE_ASC, locale)
            val albumCount = artistSongs.map { it.album.lowercase(locale) }.distinct().size
            ArtistGroup(
                name = artistSongs.first().artist,
                albumArtUri = artistSongs.firstOrNull { it.albumArtUri != null }?.albumArtUri,
                albumCount = albumCount,
                songs = sortedSongs
            )
        }
        return when (order) {
            SortOrder.TITLE_ASC -> artists.sortedBy { it.name.lowercase(locale) }
            SortOrder.TITLE_DESC -> artists.sortedByDescending { it.name.lowercase(locale) }
            SortOrder.DATE_ADDED_DESC -> artists.sortedWith(
                compareByDescending<ArtistGroup> { group -> group.songs.maxOf { it.dateAdded } }
                    .thenBy { it.name.lowercase(locale) }
            )
            SortOrder.DURATION_DESC -> artists.sortedWith(
                compareByDescending<ArtistGroup> { group -> group.songs.sumOf { it.duration } }
                    .thenBy { it.name.lowercase(locale) }
            )
        }
    }

    class Factory(
        private val audioRepository: AudioRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SongListViewModel::class.java)) {
                return SongListViewModel(audioRepository, settingsRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
