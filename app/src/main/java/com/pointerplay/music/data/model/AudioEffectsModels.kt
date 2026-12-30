package com.pointerplay.music.data.model

import androidx.compose.runtime.Immutable
import java.util.Locale
import kotlin.math.roundToInt

@Immutable
data class EqualizerBandState(
    val index: Int,
    val centerFreqHz: Int,
    val freqLabel: String,
    val levelMb: Int,
    val minLevelMb: Int,
    val maxLevelMb: Int
) {
    val normalizedFraction: Float
        get() {
            val span = (maxLevelMb - minLevelMb).coerceAtLeast(1)
            return ((levelMb - minLevelMb).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }
}

@Immutable
data class EqualizerPreset(
    val name: String,
    /** Normalized gains in [-1f, +1f] across a standard 5-band profile (60Hz -> 14kHz). */
    val profile: List<Float>
)

@Immutable
data class EqualizerUiState(
    val isEnabled: Boolean = false,
    val isAvailable: Boolean = true,
    val isSessionAttached: Boolean = false,
    val selectedPresetName: String = PRESET_NORMAL,
    val bands: List<EqualizerBandState> = defaultFiveBands(),
    val minLevelMb: Int = DEFAULT_MIN_LEVEL_MB,
    val maxLevelMb: Int = DEFAULT_MAX_LEVEL_MB,
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val isBassBoostSupported: Boolean = true,
    val isVirtualizerSupported: Boolean = true
) {
    val compactStatusBadge: String
        get() = if (isEnabled) "ON · $selectedPresetName" else "OFF"

    companion object {
        const val PRESET_NORMAL = "Normal"
        const val PRESET_CUSTOM = "Custom"
        const val DEFAULT_MIN_LEVEL_MB = -1500
        const val DEFAULT_MAX_LEVEL_MB = 1500
        const val MAX_EFFECT_STRENGTH = 1000

        private val DEFAULT_CENTER_FREQS_HZ = listOf(60, 230, 910, 3_600, 14_000)

        val BUILT_IN_PRESETS: List<EqualizerPreset> = listOf(
            EqualizerPreset(PRESET_NORMAL, listOf(0.0f, 0.0f, 0.0f, 0.0f, 0.0f)),
            EqualizerPreset("Bass Boost", listOf(0.75f, 0.50f, 0.05f, 0.0f, 0.12f)),
            EqualizerPreset("Pop", listOf(-0.10f, 0.25f, 0.45f, 0.22f, -0.10f)),
            EqualizerPreset("Rock", listOf(0.50f, 0.20f, -0.15f, 0.30f, 0.55f)),
            EqualizerPreset("Jazz", listOf(0.30f, 0.15f, -0.15f, 0.25f, 0.40f)),
            EqualizerPreset("Classical", listOf(0.35f, 0.20f, -0.10f, 0.25f, 0.35f)),
            EqualizerPreset("Vocal", listOf(-0.20f, -0.05f, 0.50f, 0.42f, 0.10f)),
            EqualizerPreset("Hip-Hop", listOf(0.65f, 0.38f, -0.10f, 0.22f, 0.35f)),
            EqualizerPreset("Electronic", listOf(0.58f, 0.28f, 0.0f, 0.32f, 0.58f))
        )

        val ALL_PRESET_NAMES: List<String> = BUILT_IN_PRESETS.map { it.name } + PRESET_CUSTOM

        fun defaultFiveBands(
            levelsMb: List<Int> = List(5) { 0 },
            minLevelMb: Int = DEFAULT_MIN_LEVEL_MB,
            maxLevelMb: Int = DEFAULT_MAX_LEVEL_MB
        ): List<EqualizerBandState> = DEFAULT_CENTER_FREQS_HZ.mapIndexed { idx, freqHz ->
            val raw = levelsMb.getOrElse(idx) { 0 }
            EqualizerBandState(
                index = idx,
                centerFreqHz = freqHz,
                freqLabel = formatFreqLabel(freqHz),
                levelMb = raw.coerceIn(minLevelMb, maxLevelMb),
                minLevelMb = minLevelMb,
                maxLevelMb = maxLevelMb
            )
        }

        fun computePresetLevelsMb(
            presetName: String,
            bandCount: Int,
            minLevelMb: Int,
            maxLevelMb: Int
        ): List<Int> {
            val preset = BUILT_IN_PRESETS.firstOrNull { it.name == presetName }
                ?: return List(bandCount.coerceAtLeast(1)) { 0 }
            val profile = preset.profile
            val count = bandCount.coerceAtLeast(1)
            return List(count) { i ->
                val t = if (count == 1) 0.5f else i.toFloat() / (count - 1).toFloat()
                val scaledIdx = t * (profile.size - 1)
                val lo = scaledIdx.toInt().coerceIn(0, profile.lastIndex)
                val hi = (lo + 1).coerceAtMost(profile.lastIndex)
                val frac = scaledIdx - lo
                val norm = profile[lo] + (profile[hi] - profile[lo]) * frac
                if (norm >= 0f) {
                    (norm * maxLevelMb).roundToInt().coerceIn(minLevelMb, maxLevelMb)
                } else {
                    (-norm * minLevelMb).roundToInt().coerceIn(minLevelMb, maxLevelMb)
                }
            }
        }

        fun formatFreqLabel(freqHz: Int): String {
            if (freqHz <= 0) return "--"
            return if (freqHz >= 1_000) {
                val khz = freqHz / 1_000f
                if (kotlin.math.abs(khz - khz.roundToInt()) < 0.05f) {
                    "${khz.roundToInt()}kHz"
                } else {
                    String.format(Locale.US, "%.1fkHz", khz)
                }
            } else {
                "${freqHz}Hz"
            }
        }

        fun formatDecibels(levelMb: Int): String {
            val db = (levelMb / 100f).roundToInt()
            return when {
                db > 0 -> "+${db}dB"
                db == 0 -> "0dB"
                else -> "${db}dB"
            }
        }
    }
}

enum class SleepTimerMode {
    TIMED,
    END_OF_TRACK
}

@Immutable
data class SleepTimerState(
    val isActive: Boolean = false,
    val mode: SleepTimerMode = SleepTimerMode.TIMED,
    val remainingMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val finishCurrentTrack: Boolean = false,
    val fadeOutEnabled: Boolean = true,
    val waitingForTrackEnd: Boolean = false
) {
    val progressFraction: Float
        get() = when {
            !isActive -> 0f
            mode == SleepTimerMode.END_OF_TRACK || waitingForTrackEnd -> 1f
            totalDurationMs <= 0L -> 0f
            else -> (remainingMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
        }

    fun formatRemainingCompact(): String {
        if (!isActive) return "Off"
        if (mode == SleepTimerMode.END_OF_TRACK || waitingForTrackEnd) return "End of Song"
        val totalSeconds = ((remainingMs.coerceAtLeast(0L) + 999L) / 1_000L)
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}
