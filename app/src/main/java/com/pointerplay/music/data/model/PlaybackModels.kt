package com.pointerplay.music.data.model

import androidx.compose.runtime.Immutable

enum class RepeatModeOption(val label: String) {
    OFF("Off"),
    ALL("All"),
    ONE("One")
}

val PLAYBACK_SPEED_PRESETS: List<Float> = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@Immutable
data class PlaybackPosition(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

@Immutable
data class PlaybackUiState(
    val isConnected: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentTrack: AudioTrack? = null,
    val nextTrack: AudioTrack? = null,
    val queue: List<AudioTrack> = emptyList(),
    val queueIndex: Int = -1,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val playbackSpeed: Float = 1.0f
) {
    val hasTrack: Boolean get() = currentTrack != null
    val queueSize: Int get() = queue.size
}
