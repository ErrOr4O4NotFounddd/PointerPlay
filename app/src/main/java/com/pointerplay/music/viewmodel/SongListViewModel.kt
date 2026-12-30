package com.pointerplay.music.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pointerplay.music.data.local.ToneActionItem
import com.pointerplay.music.data.model.AlbumGroup
import com.pointerplay.music.data.model.ArtistGroup
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.data.model.LibraryTab
import com.pointerplay.music.data.model.PlaybackPosition
import com.pointerplay.music.data.model.PlaylistRecord
import com.pointerplay.music.data.model.SettingsState
import com.pointerplay.music.data.model.SortOrder
import com.pointerplay.music.data.model.isCallOrVoiceRecording
import com.pointerplay.music.data.repository.AudioRepository
import com.pointerplay.music.data.repository.PlaylistRepository
import com.pointerplay.music.data.repository.RawPlaylistSnapshot
import com.pointerplay.music.data.repository.SettingsRepository
import com.pointerplay.music.data.repository.TrackBackgroundRepository
import com.pointerplay.music.service.PlaybackController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

class SongListViewModel(
    private val audioRepository: AudioRepository,
    private val settingsRepository: SettingsRepository,
    private val playlistRepository: PlaylistRepository,
    private val backgroundRepository: TrackBackgroundRepository,
    appContext: Context
) : ViewModel() {

    private val playbackController = PlaybackController(appContext.applicationContext)
    val playbackPosition: StateFlow<PlaybackPosition> = playbackController.playbackPosition

    private val _uiState: MutableStateFlow<SongListUiState>
    val uiState: StateFlow<SongListUiState>

    private var scanJob: Job? = null
    private var latestRawPlaylists = RawPlaylistSnapshot(emptyList(), emptyList())
    private val toastIdCounter = AtomicLong(0L)

    init {
        val initialSettings = settingsRepository.loadSettings()
        _uiState = MutableStateFlow(
            SongListUiState(
                settings = initialSettings,
                hideShortAudio = initialSettings.hideShortAudio,
                hideRecordings = initialSettings.hideRecordings,
                sortOrder = initialSettings.defaultSortOrder
            )
        )
        uiState = _uiState.asStateFlow()

        viewModelScope.launch {
            playbackController.playbackState.collect { playback ->
                _uiState.update { state -> state.copy(playback = playback) }
            }
        }

        viewModelScope.launch {
            playlistRepository.observeRawPlaylists().collect { snapshot ->
                latestRawPlaylists = snapshot
                _uiState.update { state -> recomputeDerivedState(state) }
            }
        }

        viewModelScope.launch {
            playlistRepository.observeCustomTrackOrder().collect { orderMap ->
                _uiState.update { state ->
                    recomputeDerivedState(state.copy(customTrackOrder = orderMap))
                }
            }
        }

        viewModelScope.launch {
            backgroundRepository.observeTrackBackgrounds().collect { backgrounds ->
                _uiState.update { state -> state.copy(trackBackgrounds = backgrounds) }
            }
        }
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
                playbackController.updateKnownTracks(songs)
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

    fun onToggleHideRecordings() {
        onHideRecordingsChanged(!_uiState.value.hideRecordings)
    }

    fun onHideRecordingsChanged(enabled: Boolean) {
        _uiState.update { state ->
            val updatedSettings = state.settings.copy(hideRecordings = enabled)
            settingsRepository.saveSettings(updatedSettings)
            recomputeDerivedState(
                state.copy(
                    hideRecordings = enabled,
                    settings = updatedSettings
                )
            )
        }
    }

    fun onShowAllAudioFiltersOff() {
        _uiState.update { state ->
            val updatedSettings = state.settings.copy(
                hideShortAudio = false,
                hideRecordings = false
            )
            settingsRepository.saveSettings(updatedSettings)
            recomputeDerivedState(
                state.copy(
                    hideShortAudio = false,
                    hideRecordings = false,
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

    fun onBackgroundDimIntensityChanged(value: Float) {
        updateSettings {
            it.copy(
                backgroundDimIntensity = value.coerceIn(
                    SettingsState.MIN_BACKGROUND_DIM_INTENSITY,
                    SettingsState.MAX_BACKGROUND_DIM_INTENSITY
                )
            )
        }
    }

    fun onSongRowOpacityChanged(value: Float) {
        updateSettings { it.copy(songRowOpacity = value.coerceIn(0f, 1f)) }
    }

    fun onShowSongBackgroundAcrossAppChanged(enabled: Boolean) {
        // Per-song images stay strictly scoped to the song's CD disc and Mini-Player.
        updateSettings { it.copy(showSongBackgroundAcrossApp = false) }
    }

    fun setGlobalBackground(sourceUri: Uri) {
        viewModelScope.launch {
            val saved = backgroundRepository.setGlobalBackground(sourceUri)
            if (saved != null) {
                updateSettings {
                    it.copy(
                        globalBackgroundPath = saved.path,
                        globalBackgroundUpdatedAt = saved.updatedAt
                    )
                }
                showToast("App background updated")
            } else {
                showToast("Couldn't load selected image")
            }
        }
    }

    fun resetGlobalBackground() {
        val currentPath = _uiState.value.settings.globalBackgroundPath
        viewModelScope.launch {
            backgroundRepository.resetGlobalBackground(currentPath)
            updateSettings {
                it.copy(
                    globalBackgroundPath = null,
                    globalBackgroundUpdatedAt = 0L,
                    backgroundDimIntensity = SettingsState.DEFAULT_BACKGROUND_DIM_INTENSITY
                )
            }
            showToast("Reset to Midnight Dark Blue")
        }
    }

    fun setTrackBackground(trackId: Long, sourceUri: Uri) {
        viewModelScope.launch {
            val ok = backgroundRepository.setTrackBackground(trackId, sourceUri)
            if (ok) {
                showToast("Song background updated")
            } else {
                showToast("Couldn't load selected image")
            }
        }
    }

    fun removeTrackBackground(trackId: Long) {
        viewModelScope.launch {
            backgroundRepository.removeTrackBackground(trackId)
            showToast("Song background removed")
        }
    }

    fun clearAllTrackBackgrounds() {
        viewModelScope.launch {
            backgroundRepository.clearAllTrackBackgrounds()
            showToast("Cleared all song backgrounds")
        }
    }

    private fun updateSettings(transform: (SettingsState) -> SettingsState) {
        _uiState.update { state ->
            val updated = transform(state.settings)
            settingsRepository.saveSettings(updated)
            state.copy(settings = updated)
        }
    }

    /**
     * Plays [track] immediately using [queue] (defaults to the currently displayed filtered list).
     */
    fun onTrackSelected(
        track: AudioTrack,
        queue: List<AudioTrack> = _uiState.value.filteredSongs
    ) {
        val effectiveQueue = if (queue.isNotEmpty()) queue else listOf(track)
        val startIndex = effectiveQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playbackController.playQueue(
            tracks = effectiveQueue,
            startIndex = startIndex,
            enableShuffle = false
        )
    }

    fun onShuffleAndPlay() {
        val songs = _uiState.value.filteredSongs
        if (songs.isNotEmpty()) {
            playbackController.shuffleAndPlay(songs)
            showToast("Shuffle Play Started")
        }
    }

    fun onShuffleAndPlayQueue(tracks: List<AudioTrack>) {
        if (tracks.isNotEmpty()) {
            playbackController.shuffleAndPlay(tracks)
        }
    }

    fun onTogglePlayPause() {
        playbackController.togglePlayPause(fallbackTracks = _uiState.value.filteredSongs)
    }

    fun onNextTrack() {
        playbackController.seekToNext()
    }

    fun onPreviousTrack() {
        playbackController.seekToPrevious()
    }

    fun onSeekTo(positionMs: Long) {
        playbackController.seekToPosition(positionMs)
    }

    fun onToggleShuffle() {
        playbackController.toggleShuffle()
    }

    fun onCycleRepeatMode() {
        playbackController.cycleRepeatMode()
    }

    fun onPlaybackSpeedChanged(speed: Float) {
        playbackController.setPlaybackSpeed(speed)
    }

    fun dismissToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun showToast(
        message: String,
        actions: List<ToneActionItem> = emptyList(),
        durationMs: Long = if (actions.isNotEmpty()) 7_500L else 2_300L
    ) {
        _uiState.update {
            it.copy(
                toastMessage = ToastEvent(
                    id = toastIdCounter.incrementAndGet(),
                    message = message,
                    actions = actions,
                    durationMs = durationMs
                )
            )
        }
    }

    fun pausePlayback() {
        playbackController.pausePlayback()
    }

    fun onTrackRenamed(updatedTrack: AudioTrack, message: String) {
        _uiState.update { state ->
            val updatedSongs = state.allSongs.map { song ->
                if (song.id == updatedTrack.id) updatedTrack else song
            }
            recomputeDerivedState(state.copy(allSongs = updatedSongs))
        }
        playbackController.updateTrackMetadata(updatedTrack)
        showToast(message)
        scanLibrary()
    }

    fun onTracksDeleted(deletedTrackIds: List<Long>, message: String) {
        val uniqueIds = deletedTrackIds.distinct()
        if (uniqueIds.isEmpty()) return
        val deletedSet = uniqueIds.toSet()

        // 1. Cleanly skip/pause/clear active playback queue before touching UI or storage references.
        playbackController.removeTracksFromQueue(deletedSet)

        // 2. Optimistically drop deleted tracks from displayed library immediately.
        _uiState.update { state ->
            recomputeDerivedState(
                state.copy(
                    allSongs = state.allSongs.filterNot { it.id in deletedSet }
                )
            )
        }

        // 3. Remove deleted trackIds from Room DB tables & delete local track_<id>.jpg background files.
        viewModelScope.launch {
            runCatching { playlistRepository.removeDeletedTracks(uniqueIds) }
            runCatching { backgroundRepository.removeTrackBackgrounds(uniqueIds) }
            showToast(message)
            scanLibrary()
        }
    }

    fun onTrimCompleted(
        message: String,
        actions: List<ToneActionItem> = emptyList()
    ) {
        showToast(message = message, actions = actions)
        scanLibrary()
    }

    fun onOriginalTrackOverwritten(
        updatedTrack: AudioTrack,
        message: String
    ) {
        _uiState.update { state ->
            val updatedSongs = state.allSongs.map { song ->
                if (song.id == updatedTrack.id) updatedTrack else song
            }
            recomputeDerivedState(state.copy(allSongs = updatedSongs))
        }
        playbackController.replaceTrackInQueue(updatedTrack.id, updatedTrack)
        showToast(message)
        scanLibrary()
    }

    fun onOriginalTrackReplacedWithNewId(
        oldTrackId: Long,
        newTrack: AudioTrack,
        message: String,
        onMigrated: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            runCatching { playlistRepository.migrateTrackId(oldTrackId, newTrack.id) }
            runCatching { backgroundRepository.migrateTrackBackground(oldTrackId, newTrack.id) }

            _uiState.update { state ->
                val updatedSongs = buildList(state.allSongs.size + 1) {
                    var replaced = false
                    for (song in state.allSongs) {
                        if (song.id == oldTrackId) {
                            add(newTrack)
                            replaced = true
                        } else if (song.id != newTrack.id) {
                            add(song)
                        }
                    }
                    if (!replaced) add(newTrack)
                }
                recomputeDerivedState(state.copy(allSongs = updatedSongs))
            }

            playbackController.replaceTrackInQueue(oldTrackId, newTrack)
            showToast(message)
            onMigrated?.invoke()
            scanLibrary()
        }
    }

    fun createPlaylist(
        name: String,
        initialTrackIds: List<Long> = emptyList(),
        onCreated: ((Long) -> Unit)? = null
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val id = playlistRepository.createPlaylist(trimmed)
            val uniqueTracks = initialTrackIds.distinct()
            if (uniqueTracks.isNotEmpty()) {
                playlistRepository.addTracksToPlaylist(id, uniqueTracks)
                val songLabel = if (uniqueTracks.size == 1) "1 song" else "${uniqueTracks.size} songs"
                showToast("Created \"$trimmed\" with $songLabel")
            } else {
                showToast("Created playlist \"$trimmed\"")
            }
            onCreated?.invoke(id)
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            playlistRepository.renamePlaylist(playlistId, trimmed)
            showToast("Renamed to \"$trimmed\"")
        }
    }

    fun deletePlaylist(playlistId: Long) {
        val name = _uiState.value.playlists.firstOrNull { it.id == playlistId }?.name
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlistId)
            if (name != null) {
                showToast("Deleted \"$name\"")
            } else {
                showToast("Playlist deleted")
            }
        }
    }

    fun updatePlaylistSortMode(playlistId: Long, sortMode: SortOrder) {
        viewModelScope.launch {
            playlistRepository.updatePlaylistSortMode(playlistId, sortMode)
        }
    }

    fun addTracksToPlaylist(playlistId: Long, trackIds: List<Long>) {
        val uniqueIds = trackIds.distinct()
        if (uniqueIds.isEmpty()) return
        val playlist = _uiState.value.playlists.firstOrNull { it.id == playlistId } ?: return
        val existingSet = playlist.trackIdSet
        val newCount = uniqueIds.count { it !in existingSet }
        viewModelScope.launch {
            playlistRepository.addTracksToPlaylist(playlistId, uniqueIds)
            if (newCount > 0) {
                val label = if (newCount == 1) "1 song" else "$newCount songs"
                showToast("Added $label to \"${playlist.name}\"")
            } else {
                showToast("Already in \"${playlist.name}\"")
            }
        }
    }

    fun removeTracksFromPlaylist(playlistId: Long, trackIds: List<Long>) {
        val uniqueIds = trackIds.distinct()
        if (uniqueIds.isEmpty()) return
        val playlistName = _uiState.value.playlists.firstOrNull { it.id == playlistId }?.name
        viewModelScope.launch {
            playlistRepository.removeTracksFromPlaylist(playlistId, uniqueIds)
            val label = if (uniqueIds.size == 1) "1 song" else "${uniqueIds.size} songs"
            showToast(
                if (playlistName != null) "Removed $label from \"$playlistName\""
                else "Removed $label"
            )
        }
    }

    fun reorderPlaylistTracks(playlistId: Long, orderedTrackIds: List<Long>) {
        if (orderedTrackIds.isEmpty()) return
        viewModelScope.launch {
            playlistRepository.reorderPlaylistTracks(playlistId, orderedTrackIds)
        }
    }

    fun movePlaylistTrackToTop(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            playlistRepository.movePlaylistTrackToTop(playlistId, trackId)
            showToast("Moved to top")
        }
    }

    fun movePlaylistTrackToBottom(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            playlistRepository.movePlaylistTrackToBottom(playlistId, trackId)
            showToast("Moved to bottom")
        }
    }

    /**
     * Plays a playlist's resolved ordered tracks as the active Media3 queue.
     */
    fun playPlaylist(
        playlist: PlaylistRecord,
        startTrack: AudioTrack? = null,
        shuffle: Boolean = false
    ) {
        val tracks = playlist.tracks
        if (tracks.isEmpty()) return
        if (shuffle) {
            playbackController.shuffleAndPlay(tracks)
        } else {
            val startIndex = if (startTrack != null) {
                tracks.indexOfFirst { it.id == startTrack.id }.coerceAtLeast(0)
            } else {
                0
            }
            playbackController.playQueue(
                tracks = tracks,
                startIndex = startIndex,
                enableShuffle = false
            )
        }
    }

    /**
     * Persists a drag-and-drop reorder of the visible SONGS list without losing custom positions
     * of songs currently hidden by search or library filters.
     */
    fun saveCustomTrackOrder(reorderedVisibleTrackIds: List<Long>) {
        if (reorderedVisibleTrackIds.isEmpty()) return
        val state = _uiState.value
        val locale = Locale.getDefault()
        val currentFullOrder = sortLibrarySongs(
            songs = state.allSongs,
            order = SortOrder.CUSTOM_ORDER,
            customOrderMap = state.customTrackOrder,
            locale = locale
        ).map { it.id }

        val visibleDistinct = reorderedVisibleTrackIds.distinct()
        val visibleSet = visibleDistinct.toSet()
        var visibleCursor = 0
        val merged = ArrayList<Long>(currentFullOrder.size)
        for (id in currentFullOrder) {
            if (id in visibleSet) {
                if (visibleCursor < visibleDistinct.size) {
                    merged.add(visibleDistinct[visibleCursor++])
                }
            } else {
                merged.add(id)
            }
        }
        while (visibleCursor < visibleDistinct.size) {
            val nextId = visibleDistinct[visibleCursor++]
            if (nextId !in merged) {
                merged.add(nextId)
            }
        }

        val immediateMap = merged.withIndex().associate { (index, id) -> id to index }
        _uiState.update { current ->
            recomputeDerivedState(current.copy(customTrackOrder = immediateMap))
        }
        viewModelScope.launch {
            playlistRepository.saveCustomTrackOrder(merged)
        }
    }

    override fun onCleared() {
        playbackController.release()
        super.onCleared()
    }

    private fun recomputeDerivedState(state: SongListUiState): SongListUiState {
        val locale = Locale.getDefault()
        val libraryFiltered = state.allSongs.filter { track ->
            val passesDuration = !state.hideShortAudio ||
                track.duration >= SongListUiState.MIN_FULL_TRACK_DURATION_MS
            val passesRecording = !state.hideRecordings || !isCallOrVoiceRecording(track)
            passesDuration && passesRecording
        }

        val trimmedQuery = state.searchQuery.trim()
        val matchingSongs = if (trimmedQuery.isEmpty()) {
            libraryFiltered
        } else {
            libraryFiltered.filter { track ->
                track.title.contains(trimmedQuery, ignoreCase = true) ||
                    track.artist.contains(trimmedQuery, ignoreCase = true) ||
                    track.album.contains(trimmedQuery, ignoreCase = true)
            }
        }

        val sortedSongs = sortLibrarySongs(
            songs = matchingSongs,
            order = state.sortOrder,
            customOrderMap = state.customTrackOrder,
            locale = locale
        )
        val albums = buildAlbumGroups(matchingSongs, state.sortOrder, locale)
        val artists = buildArtistGroups(matchingSongs, state.sortOrder, locale)

        val resolvedPlaylists = playlistRepository.resolvePlaylists(
            snapshot = latestRawPlaylists,
            allSongs = state.allSongs
        )
        val matchingPlaylists = if (trimmedQuery.isEmpty()) {
            resolvedPlaylists
        } else {
            resolvedPlaylists.filter { playlist ->
                playlist.name.contains(trimmedQuery, ignoreCase = true)
            }
        }

        return state.copy(
            filteredSongs = sortedSongs,
            albums = albums,
            artists = artists,
            playlists = resolvedPlaylists,
            filteredPlaylists = matchingPlaylists
        )
    }

    private fun sortLibrarySongs(
        songs: List<AudioTrack>,
        order: SortOrder,
        customOrderMap: Map<Long, Int>,
        locale: Locale
    ): List<AudioTrack> = when (order) {
        SortOrder.CUSTOM_ORDER -> if (customOrderMap.isEmpty()) {
            songs.sortedBy { it.title.lowercase(locale) }
        } else {
            PlaylistRepository.sortTracksForMode(
                tracks = songs,
                order = SortOrder.CUSTOM_ORDER,
                customOrderMap = customOrderMap,
                locale = locale
            )
        }
        else -> PlaylistRepository.sortTracksForMode(
            tracks = songs,
            order = order,
            customOrderMap = customOrderMap,
            locale = locale
        )
    }

    private fun buildAlbumGroups(
        songs: List<AudioTrack>,
        order: SortOrder,
        locale: Locale
    ): List<AlbumGroup> {
        val grouped = songs.groupBy { it.album.lowercase(locale) }
        val albums = grouped.map { (key, albumSongs) ->
            val sortedSongs = PlaylistRepository.sortTracksForMode(
                tracks = albumSongs,
                order = SortOrder.TITLE_ASC,
                customOrderMap = emptyMap(),
                locale = locale
            )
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
            SortOrder.TITLE_ASC, SortOrder.CUSTOM_ORDER ->
                albums.sortedBy { it.name.lowercase(locale) }
            SortOrder.TITLE_DESC ->
                albums.sortedByDescending { it.name.lowercase(locale) }
            SortOrder.DATE_ADDED_DESC -> albums.sortedWith(
                compareByDescending<AlbumGroup> { group -> group.songs.maxOf { it.dateAdded } }
                    .thenBy { it.name.lowercase(locale) }
            )
            SortOrder.DATE_ADDED_ASC -> albums.sortedWith(
                compareBy<AlbumGroup> { group -> group.songs.minOf { it.dateAdded } }
                    .thenBy { it.name.lowercase(locale) }
            )
            SortOrder.DURATION_DESC -> albums.sortedWith(
                compareByDescending<AlbumGroup> { group -> group.songs.sumOf { it.duration } }
                    .thenBy { it.name.lowercase(locale) }
            )
            SortOrder.DURATION_ASC -> albums.sortedWith(
                compareBy<AlbumGroup> { group -> group.songs.sumOf { it.duration } }
                    .thenBy { it.name.lowercase(locale) }
            )
            SortOrder.ARTIST_ASC -> albums.sortedWith(
                compareBy<AlbumGroup> { it.artist.lowercase(locale) }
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
            val sortedSongs = PlaylistRepository.sortTracksForMode(
                tracks = artistSongs,
                order = SortOrder.TITLE_ASC,
                customOrderMap = emptyMap(),
                locale = locale
            )
            val albumCount = artistSongs.map { it.album.lowercase(locale) }.distinct().size
            ArtistGroup(
                name = artistSongs.first().artist,
                albumArtUri = artistSongs.firstOrNull { it.albumArtUri != null }?.albumArtUri,
                albumCount = albumCount,
                songs = sortedSongs
            )
        }
        return when (order) {
            SortOrder.TITLE_ASC, SortOrder.ARTIST_ASC, SortOrder.CUSTOM_ORDER ->
                artists.sortedBy { it.name.lowercase(locale) }
            SortOrder.TITLE_DESC ->
                artists.sortedByDescending { it.name.lowercase(locale) }
            SortOrder.DATE_ADDED_DESC -> artists.sortedWith(
                compareByDescending<ArtistGroup> { group -> group.songs.maxOf { it.dateAdded } }
                    .thenBy { it.name.lowercase(locale) }
            )
            SortOrder.DATE_ADDED_ASC -> artists.sortedWith(
                compareBy<ArtistGroup> { group -> group.songs.minOf { it.dateAdded } }
                    .thenBy { it.name.lowercase(locale) }
            )
            SortOrder.DURATION_DESC -> artists.sortedWith(
                compareByDescending<ArtistGroup> { group -> group.songs.sumOf { it.duration } }
                    .thenBy { it.name.lowercase(locale) }
            )
            SortOrder.DURATION_ASC -> artists.sortedWith(
                compareBy<ArtistGroup> { group -> group.songs.sumOf { it.duration } }
                    .thenBy { it.name.lowercase(locale) }
            )
        }
    }

    class Factory(
        private val audioRepository: AudioRepository,
        private val settingsRepository: SettingsRepository,
        private val playlistRepository: PlaylistRepository,
        private val backgroundRepository: TrackBackgroundRepository,
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SongListViewModel::class.java)) {
                return SongListViewModel(
                    audioRepository = audioRepository,
                    settingsRepository = settingsRepository,
                    playlistRepository = playlistRepository,
                    backgroundRepository = backgroundRepository,
                    appContext = appContext.applicationContext
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
