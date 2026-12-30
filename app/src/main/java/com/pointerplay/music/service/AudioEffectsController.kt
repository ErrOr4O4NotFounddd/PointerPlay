package com.pointerplay.music.service

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import androidx.media3.common.C
import com.pointerplay.music.data.model.EqualizerBandState
import com.pointerplay.music.data.model.EqualizerUiState
import com.pointerplay.music.data.model.SleepTimerState
import com.pointerplay.music.data.repository.SharedPreferencesSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Process-wide reactive bridge between [PlaybackService]'s [AudioEffectsController]
 * and the Equalizer UI, backed by SharedPreferences so values persist even before
 * the first audio session starts.
 */
object AudioEffectsBus {
    private val loaded = AtomicBoolean(false)
    private var settingsRepo: SharedPreferencesSettingsRepository? = null
    private var serviceApplier: ((EqualizerUiState) -> Unit)? = null

    private val _state = MutableStateFlow(EqualizerUiState())
    val state: StateFlow<EqualizerUiState> = _state.asStateFlow()

    fun ensureLoaded(context: Context) {
        val repo = settingsRepo ?: SharedPreferencesSettingsRepository(context.applicationContext).also {
            settingsRepo = it
        }
        if (loaded.compareAndSet(false, true)) {
            val saved = repo.loadSettings()
            val levels = saved.eqBandLevels
            val bands = EqualizerUiState.defaultFiveBands(
                levelsMb = levels,
                minLevelMb = EqualizerUiState.DEFAULT_MIN_LEVEL_MB,
                maxLevelMb = EqualizerUiState.DEFAULT_MAX_LEVEL_MB
            )
            _state.value = EqualizerUiState(
                isEnabled = saved.eqEnabled,
                selectedPresetName = saved.eqPresetName,
                bands = bands,
                bassBoostStrength = saved.bassBoostStrength,
                virtualizerStrength = saved.virtualizerStrength
            )
        }
    }

    internal fun attachServiceApplier(applier: (EqualizerUiState) -> Unit) {
        serviceApplier = applier
        applier(_state.value)
    }

    internal fun detachServiceApplier(applier: (EqualizerUiState) -> Unit) {
        if (serviceApplier === applier) {
            serviceApplier = null
            _state.update { it.copy(isSessionAttached = false) }
        }
    }

    internal fun updateHardwareCapabilities(
        bands: List<EqualizerBandState>,
        minLevelMb: Int,
        maxLevelMb: Int,
        isAvailable: Boolean,
        isSessionAttached: Boolean,
        isBassBoostSupported: Boolean,
        isVirtualizerSupported: Boolean
    ) {
        _state.update { current ->
            val resolvedBands = if (bands.isNotEmpty()) bands else current.bands
            current.copy(
                bands = resolvedBands,
                minLevelMb = minLevelMb,
                maxLevelMb = maxLevelMb,
                isAvailable = isAvailable,
                isSessionAttached = isSessionAttached,
                isBassBoostSupported = isBassBoostSupported,
                isVirtualizerSupported = isVirtualizerSupported
            )
        }
    }

    fun setEnabled(enabled: Boolean) {
        mutateAndPersist { current -> current.copy(isEnabled = enabled) }
    }

    fun selectPreset(presetName: String) {
        mutateAndPersist { current ->
            if (presetName == EqualizerUiState.PRESET_CUSTOM) {
                current.copy(selectedPresetName = EqualizerUiState.PRESET_CUSTOM)
            } else {
                val targetLevels = EqualizerUiState.computePresetLevelsMb(
                    presetName = presetName,
                    bandCount = current.bands.size,
                    minLevelMb = current.minLevelMb,
                    maxLevelMb = current.maxLevelMb
                )
                val updatedBands = current.bands.mapIndexed { idx, band ->
                    band.copy(
                        levelMb = targetLevels.getOrElse(idx) { 0 }
                            .coerceIn(band.minLevelMb, band.maxLevelMb)
                    )
                }
                current.copy(
                    selectedPresetName = presetName,
                    bands = updatedBands
                )
            }
        }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        mutateAndPersist { current ->
            val updatedBands = current.bands.map { band ->
                if (band.index == bandIndex) {
                    band.copy(levelMb = levelMb.coerceIn(band.minLevelMb, band.maxLevelMb))
                } else {
                    band
                }
            }
            current.copy(
                selectedPresetName = EqualizerUiState.PRESET_CUSTOM,
                bands = updatedBands
            )
        }
    }

    fun setBassBoostStrength(strength: Int) {
        val clamped = strength.coerceIn(0, EqualizerUiState.MAX_EFFECT_STRENGTH)
        mutateAndPersist { current -> current.copy(bassBoostStrength = clamped) }
    }

    fun setVirtualizerStrength(strength: Int) {
        val clamped = strength.coerceIn(0, EqualizerUiState.MAX_EFFECT_STRENGTH)
        mutateAndPersist { current -> current.copy(virtualizerStrength = clamped) }
    }

    fun reset() {
        mutateAndPersist { current ->
            val zeroedBands = current.bands.map { it.copy(levelMb = 0) }
            current.copy(
                selectedPresetName = EqualizerUiState.PRESET_NORMAL,
                bands = zeroedBands,
                bassBoostStrength = 0,
                virtualizerStrength = 0
            )
        }
    }

    private fun mutateAndPersist(transform: (EqualizerUiState) -> EqualizerUiState) {
        var nextState: EqualizerUiState? = null
        _state.update { current ->
            transform(current).also { nextState = it }
        }
        val finalState = nextState ?: return
        settingsRepo?.saveEqualizerState(
            enabled = finalState.isEnabled,
            presetName = finalState.selectedPresetName,
            bandLevelsMb = finalState.bands.map { it.levelMb },
            bassBoostStrength = finalState.bassBoostStrength,
            virtualizerStrength = finalState.virtualizerStrength
        )
        serviceApplier?.invoke(finalState)
    }
}

/**
 * Isolated Sleep Timer bus updated inside [PlaybackService].
 * Kept strictly separate from [com.pointerplay.music.viewmodel.SongListUiState]
 * so 1-second timer ticks trigger zero recompositions in library scrolling lists.
 */
object SleepTimerBus {
    interface Handler {
        fun startTimed(durationMs: Long, fadeOutEnabled: Boolean, finishCurrentTrack: Boolean)
        fun startEndOfTrack(fadeOutEnabled: Boolean)
        fun addMinutes(minutes: Int)
        fun cancel()
    }

    private var handler: Handler? = null

    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    internal fun attachHandler(newHandler: Handler) {
        handler = newHandler
    }

    internal fun detachHandler(target: Handler) {
        if (handler === target) {
            handler = null
        }
    }

    internal fun publish(next: SleepTimerState) {
        _state.value = next
    }

    fun startTimed(
        durationMs: Long,
        fadeOutEnabled: Boolean,
        finishCurrentTrack: Boolean
    ) {
        handler?.startTimed(durationMs, fadeOutEnabled, finishCurrentTrack)
    }

    fun startEndOfTrack(fadeOutEnabled: Boolean) {
        handler?.startEndOfTrack(fadeOutEnabled)
    }

    fun addMinutes(minutes: Int) {
        handler?.addMinutes(minutes)
    }

    fun cancel() {
        handler?.cancel()
    }
}

/**
 * Native Android [Equalizer], [BassBoost], and [Virtualizer] manager owned strictly by
 * [PlaybackService]. Defensively catches OEM AudioEffect exceptions and cleanly releases
 * previous instances on session change or service destruction.
 */
@Suppress("DEPRECATION")
class AudioEffectsController(
    context: Context
) {
    private val appContext = context.applicationContext
    private var attachedSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var bassBoostSupported = true
    private var virtualizerSupported = true

    private val applier: (EqualizerUiState) -> Unit = { state ->
        applyState(state)
    }

    init {
        AudioEffectsBus.ensureLoaded(appContext)
        AudioEffectsBus.attachServiceApplier(applier)
    }

    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) {
            return
        }
        if (audioSessionId == attachedSessionId && equalizer != null) {
            applyState(AudioEffectsBus.state.value)
            return
        }

        releaseEffectsOnly()
        attachedSessionId = audioSessionId

        val eq = runCatching {
            Equalizer(0, audioSessionId)
        }.getOrNull()
        equalizer = eq

        val bb = runCatching {
            BassBoost(0, audioSessionId)
        }.getOrNull()
        bassBoost = bb
        bassBoostSupported = bb != null && runCatching { bb.strengthSupported }.getOrDefault(false)

        val vz = runCatching {
            Virtualizer(0, audioSessionId)
        }.getOrNull()
        virtualizer = vz
        virtualizerSupported = vz != null && runCatching { vz.strengthSupported }.getOrDefault(false)

        val currentState = AudioEffectsBus.state.value
        val discoveredBands: List<EqualizerBandState>
        val minMb: Int
        val maxMb: Int

        if (eq != null) {
            val range = runCatching { eq.bandLevelRange }.getOrNull()
            minMb = range?.getOrNull(0)?.toInt() ?: EqualizerUiState.DEFAULT_MIN_LEVEL_MB
            maxMb = (range?.getOrNull(1)?.toInt() ?: EqualizerUiState.DEFAULT_MAX_LEVEL_MB)
                .coerceAtLeast(minMb + 100)
            val bandCount = runCatching { eq.numberOfBands.toInt() }.getOrDefault(0).coerceAtLeast(0)

            val desiredLevels = if (currentState.selectedPresetName != EqualizerUiState.PRESET_CUSTOM) {
                EqualizerUiState.computePresetLevelsMb(
                    presetName = currentState.selectedPresetName,
                    bandCount = bandCount.coerceAtLeast(1),
                    minLevelMb = minMb,
                    maxLevelMb = maxMb
                )
            } else {
                List(bandCount) { i ->
                    currentState.bands.getOrNull(i)?.levelMb ?: 0
                }
            }

            discoveredBands = List(bandCount) { idx ->
                val freqHz = runCatching { eq.getCenterFreq(idx.toShort()) / 1000 }.getOrDefault(0)
                val level = desiredLevels.getOrElse(idx) { 0 }.coerceIn(minMb, maxMb)
                EqualizerBandState(
                    index = idx,
                    centerFreqHz = freqHz,
                    freqLabel = EqualizerUiState.formatFreqLabel(freqHz),
                    levelMb = level,
                    minLevelMb = minMb,
                    maxLevelMb = maxMb
                )
            }
        } else {
            minMb = currentState.minLevelMb
            maxMb = currentState.maxLevelMb
            discoveredBands = currentState.bands
        }

        AudioEffectsBus.updateHardwareCapabilities(
            bands = discoveredBands,
            minLevelMb = minMb,
            maxLevelMb = maxMb,
            isAvailable = eq != null,
            isSessionAttached = eq != null,
            isBassBoostSupported = bassBoostSupported,
            isVirtualizerSupported = virtualizerSupported
        )

        applyState(AudioEffectsBus.state.value)
    }

    fun applyState(state: EqualizerUiState) {
        val enabled = state.isEnabled

        equalizer?.let { eq ->
            runCatching { eq.enabled = enabled }
            if (enabled) {
                state.bands.forEach { band ->
                    val clamped = band.levelMb.coerceIn(band.minLevelMb, band.maxLevelMb).toShort()
                    runCatching { eq.setBandLevel(band.index.toShort(), clamped) }
                }
            }
        }

        bassBoost?.let { bb ->
            runCatching {
                val active = enabled && bassBoostSupported && state.bassBoostStrength > 0
                if (bassBoostSupported) {
                    bb.setStrength(
                        state.bassBoostStrength.coerceIn(0, EqualizerUiState.MAX_EFFECT_STRENGTH).toShort()
                    )
                }
                bb.enabled = active
            }
        }

        virtualizer?.let { vz ->
            runCatching {
                val active = enabled && virtualizerSupported && state.virtualizerStrength > 0
                if (virtualizerSupported) {
                    vz.setStrength(
                        state.virtualizerStrength.coerceIn(0, EqualizerUiState.MAX_EFFECT_STRENGTH).toShort()
                    )
                }
                vz.enabled = active
            }
        }
    }

    private fun releaseEffectsOnly() {
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { bassBoost?.release() }
        bassBoost = null
        runCatching { virtualizer?.release() }
        virtualizer = null
        attachedSessionId = C.AUDIO_SESSION_ID_UNSET
    }

    fun release() {
        AudioEffectsBus.detachServiceApplier(applier)
        releaseEffectsOnly()
    }
}
