package com.pointerplay.music.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.data.repository.AudioRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SongListViewModel(
    private val audioRepository: AudioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SongListUiState())
    val uiState: StateFlow<SongListUiState> = _uiState.asStateFlow()

    private var scanJob: Job? = null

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
                    val filtered = applyFilters(
                        songs = songs,
                        query = state.searchQuery,
                        hideShortAudio = state.hideShortAudio
                    )
                    state.copy(
                        allSongs = songs,
                        filteredSongs = filtered,
                        isLoading = false,
                        errorMessage = null,
                        hasScannedOnce = true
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

    fun onSearchQueryChanged(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                filteredSongs = applyFilters(
                    songs = state.allSongs,
                    query = query,
                    hideShortAudio = state.hideShortAudio
                )
            )
        }
    }

    fun onToggleHideShortAudio() {
        _uiState.update { state ->
            val nextHideShort = !state.hideShortAudio
            state.copy(
                hideShortAudio = nextHideShort,
                filteredSongs = applyFilters(
                    songs = state.allSongs,
                    query = state.searchQuery,
                    hideShortAudio = nextHideShort
                )
            )
        }
    }

    private fun applyFilters(
        songs: List<AudioTrack>,
        query: String,
        hideShortAudio: Boolean
    ): List<AudioTrack> {
        val trimmedQuery = query.trim()
        return songs.filter { track ->
            val passesDuration = !hideShortAudio ||
                track.duration >= SongListUiState.MIN_FULL_TRACK_DURATION_MS
            val passesQuery = trimmedQuery.isEmpty() ||
                track.title.contains(trimmedQuery, ignoreCase = true) ||
                track.artist.contains(trimmedQuery, ignoreCase = true) ||
                track.album.contains(trimmedQuery, ignoreCase = true)
            passesDuration && passesQuery
        }
    }

    class Factory(
        private val audioRepository: AudioRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SongListViewModel::class.java)) {
                return SongListViewModel(audioRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
