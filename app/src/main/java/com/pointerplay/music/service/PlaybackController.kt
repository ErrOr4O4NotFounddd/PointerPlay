package com.pointerplay.music.service

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.data.model.PlaybackPosition
import com.pointerplay.music.data.model.PlaybackUiState
import com.pointerplay.music.data.model.RepeatModeOption
import com.pointerplay.music.data.model.SleepTimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Manages the MediaController connection to [PlaybackService] and exposes live
 * [PlaybackUiState] synchronized across rotations and background playback.
 */
@OptIn(UnstableApi::class)
class PlaybackController(
    context: Context
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    // Dedicated high-frequency stream so 250ms ticks never recompose library lists.
    private val _playbackPosition = MutableStateFlow(PlaybackPosition())
    val playbackPosition: StateFlow<PlaybackPosition> = _playbackPosition.asStateFlow()

    // Dedicated isolated stream for Sleep Timer so 1s ticks never recompose library lists.
    val sleepTimerState: StateFlow<SleepTimerState> = SleepTimerBus.state

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var positionTickerJob: Job? = null
    private var pendingCommand: ((MediaController) -> Unit)? = null
    private var knownTracksById: Map<Long, AudioTrack> = emptyMap()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncFromPlayer()
            updatePositionTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromPlayer()
            updatePositionTicker()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromPlayer()
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            syncFromPlayer()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncFromPlayer()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncFromPlayer()
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            syncFromPlayer()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            syncFromPlayer()
        }
    }

    init {
        connect()
    }

    private fun connect() {
        val sessionToken = SessionToken(
            appContext,
            ComponentName(appContext, PlaybackService::class.java)
        )
        val future = MediaController.Builder(appContext, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val mediaController = future.get()
                    controller = mediaController
                    mediaController.addListener(playerListener)
                    syncFromPlayer()
                    updatePositionTicker()
                    pendingCommand?.let { action ->
                        pendingCommand = null
                        action(mediaController)
                    }
                } catch (_: Exception) {
                    _playbackState.update { it.copy(isConnected = false) }
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    fun updateKnownTracks(tracks: List<AudioTrack>) {
        knownTracksById = tracks.associateBy { it.id }
        if (controller != null) {
            syncFromPlayer()
        }
    }

    fun pausePlayback() {
        val active = controller ?: return
        if (active.isPlaying) {
            active.pause()
        }
    }

    fun updateTrackMetadata(updated: AudioTrack) {
        knownTracksById = knownTracksById + (updated.id to updated)
        val player = controller ?: return
        val count = player.mediaItemCount
        val targetId = updated.id.toString()
        for (i in 0 until count) {
            val item = player.getMediaItemAt(i)
            if (item.mediaId == targetId) {
                val refreshed = updated.toMediaItem()
                if (item.localConfiguration?.uri == refreshed.localConfiguration?.uri) {
                    runCatching { player.replaceMediaItem(i, refreshed) }
                }
            }
        }
        syncFromPlayer()
    }

    /**
     * Reloads an edited/replaced track in the active queue (supporting both same-ID overwrites
     * and format-change replacements with a new MediaStore ID) without leaving stale durations.
     */
    fun replaceTrackInQueue(oldTrackId: Long, updated: AudioTrack) {
        knownTracksById = buildMap {
            putAll(knownTracksById)
            if (oldTrackId != updated.id) {
                remove(oldTrackId)
            }
            put(updated.id, updated)
        }
        val player = controller ?: return
        val count = player.mediaItemCount
        if (count == 0) {
            syncFromPlayer()
            return
        }

        val oldIdStr = oldTrackId.toString()
        val currentIdx = player.currentMediaItemIndex.coerceIn(0, count - 1)
        val refreshedItem = updated.toMediaItem()
        var replacedCurrent = false

        for (i in 0 until count) {
            val item = player.getMediaItemAt(i)
            if (item.mediaId == oldIdStr) {
                if (i == currentIdx) {
                    replacedCurrent = true
                }
                runCatching { player.replaceMediaItem(i, refreshedItem) }
            }
        }

        if (replacedCurrent) {
            player.pause()
            player.seekTo(currentIdx, 0L)
            player.prepare()
        }
        syncFromPlayer()
    }

    /**
     * Safely removes deleted track IDs from the active Media3 queue without causing ExoPlayer IO errors.
     * If the currently playing track is deleted, pauses/skips cleanly to the next surviving track,
     * or stops and clears the Mini-Player / Now Playing state if no tracks remain.
     */
    fun removeTracksFromQueue(deletedTrackIds: Set<Long>) {
        if (deletedTrackIds.isEmpty()) return
        knownTracksById = knownTracksById.filterKeys { it !in deletedTrackIds }

        val player = controller ?: return
        val count = player.mediaItemCount
        if (count == 0) return

        val currentIndex = player.currentMediaItemIndex.coerceIn(0, count - 1)
        val deletedIndices = mutableListOf<Int>()
        val survivingItems = mutableListOf<MediaItem>()
        var nextSurvivingIndexAfterCurrent = -1

        for (i in 0 until count) {
            val item = player.getMediaItemAt(i)
            val id = item.mediaId.toLongOrNull()
            if (id != null && id in deletedTrackIds) {
                deletedIndices.add(i)
            } else {
                if (nextSurvivingIndexAfterCurrent < 0 && i >= currentIndex) {
                    nextSurvivingIndexAfterCurrent = survivingItems.size
                }
                survivingItems.add(item)
            }
        }

        if (deletedIndices.isEmpty()) return

        val currentId = player.getMediaItemAt(currentIndex).mediaId.toLongOrNull()
        val currentWasDeleted = currentId != null && currentId in deletedTrackIds

        if (survivingItems.isEmpty()) {
            player.pause()
            player.stop()
            player.clearMediaItems()
            _playbackPosition.value = PlaybackPosition()
            _playbackState.update { state ->
                state.copy(
                    isPlaying = false,
                    isBuffering = false,
                    currentTrack = null,
                    nextTrack = null,
                    queue = emptyList(),
                    queueIndex = -1,
                    durationMs = 0L
                )
            }
            return
        }

        if (currentWasDeleted) {
            val safeTargetIndex = if (nextSurvivingIndexAfterCurrent >= 0) {
                nextSurvivingIndexAfterCurrent.coerceIn(0, survivingItems.lastIndex)
            } else {
                0
            }
            player.pause()
            player.setMediaItems(survivingItems, safeTargetIndex, 0L)
            player.prepare()
            syncFromPlayer()
        } else {
            // Current track survived — remove deleted items in reverse order to avoid interrupting playback.
            for (idx in deletedIndices.asReversed()) {
                player.removeMediaItem(idx)
            }
            syncFromPlayer()
        }
    }

    fun playQueue(
        tracks: List<AudioTrack>,
        startIndex: Int,
        enableShuffle: Boolean? = null
    ) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        knownTracksById = knownTracksById + tracks.associateBy { it.id }

        executeWhenReady { player ->
            if (enableShuffle != null) {
                player.shuffleModeEnabled = enableShuffle
            }
            val mediaItems = tracks.map { it.toMediaItem() }
            val chosenIndex = if (enableShuffle == true && tracks.size > 1) {
                Random.nextInt(tracks.size)
            } else {
                safeIndex
            }
            player.setMediaItems(mediaItems, chosenIndex, 0L)
            player.prepare()
            player.play()
            syncFromPlayer()
        }
    }

    fun shuffleAndPlay(tracks: List<AudioTrack>) {
        if (tracks.isEmpty()) return
        playQueue(
            tracks = tracks,
            startIndex = Random.nextInt(tracks.size),
            enableShuffle = true
        )
    }

    fun togglePlayPause(fallbackTracks: List<AudioTrack> = emptyList()) {
        executeWhenReady { player ->
            if (player.mediaItemCount == 0) {
                if (fallbackTracks.isNotEmpty()) {
                    playQueue(fallbackTracks, startIndex = 0)
                }
                return@executeWhenReady
            }
            if (player.isPlaying) {
                player.pause()
            } else {
                if (player.playbackState == Player.STATE_IDLE ||
                    player.playbackState == Player.STATE_ENDED
                ) {
                    if (player.playbackState == Player.STATE_ENDED) {
                        player.seekTo(0, 0L)
                    }
                    player.prepare()
                }
                player.play()
            }
        }
    }

    fun seekToNext() {
        executeWhenReady { player ->
            if (player.mediaItemCount == 0) return@executeWhenReady
            if (player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
            } else {
                player.seekTo(0, 0L)
            }
            if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            }
        }
    }

    fun seekToPrevious() {
        executeWhenReady { player ->
            if (player.mediaItemCount == 0) return@executeWhenReady
            if (player.currentPosition > RESTART_THRESHOLD_MS) {
                player.seekTo(0L)
            } else if (player.hasPreviousMediaItem()) {
                player.seekToPreviousMediaItem()
            } else {
                player.seekTo(0L)
            }
            if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            }
        }
    }

    fun seekToPosition(positionMs: Long) {
        executeWhenReady { player ->
            val maxDuration = player.duration.takeIf { it > 0L && it != C.TIME_UNSET }
                ?: _playbackState.value.durationMs
            val target = if (maxDuration > 0L) positionMs.coerceIn(0L, maxDuration) else positionMs.coerceAtLeast(0L)
            player.seekTo(target)
            _playbackPosition.value = PlaybackPosition(positionMs = target, durationMs = maxDuration)
        }
    }

    fun toggleShuffle() {
        executeWhenReady { player ->
            player.shuffleModeEnabled = !player.shuffleModeEnabled
            syncFromPlayer()
        }
    }

    fun cycleRepeatMode() {
        executeWhenReady { player ->
            val nextMode = when (player.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            player.repeatMode = nextMode
            syncFromPlayer()
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 2.0f)
        executeWhenReady { player ->
            player.setPlaybackParameters(PlaybackParameters(clamped, 1.0f))
            syncFromPlayer()
        }
    }

    fun release() {
        positionTickerJob?.cancel()
        positionTickerJob = null
        controller?.removeListener(playerListener)
        controllerFuture?.let { future ->
            MediaController.releaseFuture(future)
        }
        controller = null
        controllerFuture = null
        pendingCommand = null
        scope.cancel()
    }

    private fun executeWhenReady(block: (MediaController) -> Unit) {
        val active = controller
        if (active != null) {
            block(active)
        } else {
            pendingCommand = block
        }
    }

    private fun updatePositionTicker() {
        val player = controller
        val shouldTick = player != null && player.isPlaying
        if (shouldTick) {
            if (positionTickerJob?.isActive != true) {
                positionTickerJob = scope.launch {
                    while (isActive) {
                        val current = controller ?: break
                        if (!current.isPlaying) break
                        val pos = current.currentPosition.coerceAtLeast(0L)
                        val dur = resolveDuration(current, _playbackState.value.currentTrack)
                        _playbackPosition.value = PlaybackPosition(positionMs = pos, durationMs = dur)
                        delay(POSITION_TICK_INTERVAL_MS)
                    }
                }
            }
        } else {
            positionTickerJob?.cancel()
            positionTickerJob = null
        }
    }

    private fun syncFromPlayer() {
        val player = controller ?: return
        val count = player.mediaItemCount
        val queue = buildList(count) {
            for (i in 0 until count) {
                add(player.getMediaItemAt(i).toAudioTrack())
            }
        }
        val currentIndex = if (count > 0) {
            player.currentMediaItemIndex.coerceIn(0, count - 1)
        } else {
            -1
        }
        val currentTrack = queue.getOrNull(currentIndex)
        val nextTrack = if (count > 1 && currentIndex >= 0) {
            val nextIdx = player.currentTimeline.getNextWindowIndex(
                currentIndex,
                player.repeatMode,
                player.shuffleModeEnabled
            )
            when {
                nextIdx != C.INDEX_UNSET -> queue.getOrNull(nextIdx)
                player.repeatMode == Player.REPEAT_MODE_OFF -> null
                else -> queue.getOrNull((currentIndex + 1) % count)
            }
        } else {
            null
        }

        val repeatOption = when (player.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }

        val posMs = player.currentPosition.coerceAtLeast(0L)
        val durMs = resolveDuration(player, currentTrack)
        _playbackPosition.value = PlaybackPosition(positionMs = posMs, durationMs = durMs)

        _playbackState.value = PlaybackUiState(
            isConnected = true,
            isPlaying = player.isPlaying,
            isBuffering = player.playbackState == Player.STATE_BUFFERING,
            currentTrack = currentTrack,
            nextTrack = nextTrack,
            queue = queue,
            queueIndex = currentIndex,
            durationMs = durMs,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = repeatOption,
            playbackSpeed = player.playbackParameters.speed
        )
    }

    private fun resolveDuration(player: MediaController, currentTrack: AudioTrack?): Long {
        val playerDuration = player.duration
        return if (playerDuration != C.TIME_UNSET && playerDuration > 0L) {
            playerDuration
        } else {
            currentTrack?.duration ?: 0L
        }
    }

    private fun AudioTrack.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(albumArtUri)
            .setDurationMs(duration.takeIf { it > 0L })
            .build()

        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun MediaItem.toAudioTrack(): AudioTrack {
        val parsedId = mediaId.toLongOrNull() ?: 0L
        knownTracksById[parsedId]?.let { return it }

        val meta = mediaMetadata
        val uri = localConfiguration?.uri ?: Uri.EMPTY
        return AudioTrack(
            id = parsedId,
            title = meta.title?.toString().orEmpty().ifBlank { "Unknown Title" },
            artist = meta.artist?.toString().orEmpty().ifBlank { "Unknown Artist" },
            album = meta.albumTitle?.toString().orEmpty().ifBlank { "Unknown Album" },
            duration = meta.durationMs?.coerceAtLeast(0L) ?: 0L,
            albumArtUri = meta.artworkUri,
            filePath = "",
            dateAdded = 0L,
            contentUri = uri
        )
    }

    private companion object {
        const val POSITION_TICK_INTERVAL_MS = 250L
        const val RESTART_THRESHOLD_MS = 3_000L
    }
}
