package com.pointerplay.music.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.core.content.IntentCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.pointerplay.music.MainActivity
import com.pointerplay.music.data.model.SleepTimerMode
import com.pointerplay.music.data.model.SleepTimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Background Media3 playback service hosting ExoPlayer and MediaSession.
 * Handles audio focus, becoming-noisy pause on Bluetooth/headphone disconnect,
 * lock-screen & notification controls, TWS media commands, and KEYCODE_HEADSETHOOK
 * multi-tap fallback (1 tap = play/pause, 2 taps = next, 3 taps = previous within 450ms).
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private val spectrumProcessor = AudioSpectrumProcessor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var hookTapCount = 0

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var effectsController: AudioEffectsController? = null
    private var sleepTimerJob: Job? = null
    private var sleepTargetEndElapsedMs = 0L
    private var sleepState = SleepTimerState()

    private val sleepTimerHandler = object : SleepTimerBus.Handler {
        override fun startTimed(
            durationMs: Long,
            fadeOutEnabled: Boolean,
            finishCurrentTrack: Boolean
        ) {
            val safeDuration = durationMs.coerceAtLeast(1_000L)
            restorePlayerVolume()
            sleepTimerJob?.cancel()
            sleepTargetEndElapsedMs = SystemClock.elapsedRealtime() + safeDuration
            sleepState = SleepTimerState(
                isActive = true,
                mode = SleepTimerMode.TIMED,
                remainingMs = safeDuration,
                totalDurationMs = safeDuration,
                finishCurrentTrack = finishCurrentTrack,
                fadeOutEnabled = fadeOutEnabled,
                waitingForTrackEnd = false
            )
            SleepTimerBus.publish(sleepState)
            launchTimedLoop()
        }

        override fun startEndOfTrack(fadeOutEnabled: Boolean) {
            restorePlayerVolume()
            sleepTimerJob?.cancel()
            sleepTargetEndElapsedMs = 0L
            sleepState = SleepTimerState(
                isActive = true,
                mode = SleepTimerMode.END_OF_TRACK,
                remainingMs = 0L,
                totalDurationMs = 0L,
                finishCurrentTrack = true,
                fadeOutEnabled = fadeOutEnabled,
                waitingForTrackEnd = true
            )
            SleepTimerBus.publish(sleepState)
            launchEndOfTrackFadeLoop()
        }

        override fun addMinutes(minutes: Int) {
            val extraMs = minutes.coerceAtLeast(1) * 60_000L
            restorePlayerVolume()
            if (!sleepState.isActive || sleepState.mode != SleepTimerMode.TIMED) {
                startTimed(
                    durationMs = extraMs,
                    fadeOutEnabled = sleepState.fadeOutEnabled,
                    finishCurrentTrack = false
                )
                return
            }
            val now = SystemClock.elapsedRealtime()
            val baseEnd = if (sleepState.waitingForTrackEnd || sleepTargetEndElapsedMs < now) {
                now
            } else {
                sleepTargetEndElapsedMs
            }
            sleepTargetEndElapsedMs = baseEnd + extraMs
            val newRemaining = (sleepTargetEndElapsedMs - now).coerceAtLeast(0L)
            val newTotal = maxOf(sleepState.totalDurationMs + extraMs, newRemaining)
            sleepState = sleepState.copy(
                remainingMs = newRemaining,
                totalDurationMs = newTotal,
                waitingForTrackEnd = false
            )
            SleepTimerBus.publish(sleepState)
            if (sleepTimerJob?.isActive != true) {
                launchTimedLoop()
            }
        }

        override fun cancel() {
            clearSleepTimer()
        }
    }

    private val hookDispatchRunnable = Runnable {
        val taps = hookTapCount
        hookTapCount = 0
        dispatchHeadsetHookAction(taps)
    }

    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(spectrumProcessor))
                    .build()
            }
        }

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        effectsController = AudioEffectsController(this).also { controller ->
            val initialSession = player.audioSessionId
            if (initialSession != C.AUDIO_SESSION_ID_UNSET && initialSession != 0) {
                controller.attachToAudioSession(initialSession)
            }
        }
        SleepTimerBus.attachHandler(sleepTimerHandler)

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId != 0) {
                    effectsController?.attachToAudioSession(audioSessionId)
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) {
                    AudioVisualizerBus.clear()
                } else if (!isCurrentlyInSleepFadeWindow(player)) {
                    restorePlayerVolume()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val isTrackEndTransition = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
                if (isTrackEndTransition && shouldPauseOnTrackBoundary()) {
                    player.pause()
                    player.seekTo(0L)
                    clearSleepTimer()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && shouldPauseOnTrackBoundary()) {
                    clearSleepTimer()
                }
            }
        })

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .setCallback(HeadsetHookSessionCallback())
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null ||
            !player.playWhenReady ||
            player.mediaItemCount == 0 ||
            player.playbackState == Player.STATE_ENDED
        ) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        hookTapCount = 0
        clearSleepTimer()
        SleepTimerBus.detachHandler(sleepTimerHandler)
        serviceScope.cancel()
        effectsController?.release()
        effectsController = null
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private fun shouldPauseOnTrackBoundary(): Boolean {
        return sleepState.isActive &&
            (sleepState.mode == SleepTimerMode.END_OF_TRACK || sleepState.waitingForTrackEnd)
    }

    private fun isCurrentlyInSleepFadeWindow(player: Player): Boolean {
        if (!sleepState.isActive || !sleepState.fadeOutEnabled) return false
        return when (sleepState.mode) {
            SleepTimerMode.TIMED -> !sleepState.finishCurrentTrack && sleepState.remainingMs in 1L..FADE_OUT_DURATION_MS
            SleepTimerMode.END_OF_TRACK -> {
                val dur = player.duration
                dur != C.TIME_UNSET && dur > FADE_OUT_MIN_TRACK_MS && (dur - player.currentPosition) in 0L..FADE_OUT_DURATION_MS
            }
        }
    }

    private fun restorePlayerVolume() {
        val player = mediaSession?.player ?: return
        if (player.volume < 0.999f) {
            player.volume = 1.0f
        }
    }

    private fun clearSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepTargetEndElapsedMs = 0L
        restorePlayerVolume()
        if (sleepState.isActive) {
            sleepState = SleepTimerState(fadeOutEnabled = sleepState.fadeOutEnabled)
            SleepTimerBus.publish(sleepState)
        }
    }

    private fun launchTimedLoop() {
        sleepTimerJob = serviceScope.launch {
            var lastDisplayedSecond = -1L
            while (isActive && sleepState.isActive && sleepState.mode == SleepTimerMode.TIMED) {
                val player = mediaSession?.player
                val now = SystemClock.elapsedRealtime()
                val remainingMs = (sleepTargetEndElapsedMs - now).coerceAtLeast(0L)

                if (remainingMs <= 0L) {
                    if (sleepState.finishCurrentTrack && player != null && player.isPlaying) {
                        restorePlayerVolume()
                        sleepState = sleepState.copy(
                            remainingMs = 0L,
                            waitingForTrackEnd = true
                        )
                        SleepTimerBus.publish(sleepState)
                        launchEndOfTrackFadeLoop()
                        return@launch
                    } else {
                        player?.pause()
                        clearSleepTimer()
                        return@launch
                    }
                }

                val inFade = sleepState.fadeOutEnabled &&
                    !sleepState.finishCurrentTrack &&
                    remainingMs <= FADE_OUT_DURATION_MS &&
                    player != null &&
                    player.isPlaying

                if (inFade) {
                    player?.volume = (remainingMs.toFloat() / FADE_OUT_DURATION_MS.toFloat()).coerceIn(0f, 1f)
                } else {
                    restorePlayerVolume()
                }

                val displayedSecond = (remainingMs + 999L) / 1_000L
                if (displayedSecond != lastDisplayedSecond) {
                    lastDisplayedSecond = displayedSecond
                    sleepState = sleepState.copy(remainingMs = remainingMs)
                    SleepTimerBus.publish(sleepState)
                }

                delay(if (inFade) FADE_STEP_DELAY_MS else 500L)
            }
        }
    }

    private fun launchEndOfTrackFadeLoop() {
        sleepTimerJob?.cancel()
        sleepTimerJob = serviceScope.launch {
            while (isActive && shouldPauseOnTrackBoundary()) {
                val player = mediaSession?.player
                if (player != null && player.isPlaying && sleepState.fadeOutEnabled) {
                    val dur = player.duration
                    if (dur != C.TIME_UNSET && dur > FADE_OUT_MIN_TRACK_MS) {
                        val rem = (dur - player.currentPosition).coerceAtLeast(0L)
                        if (rem <= FADE_OUT_DURATION_MS) {
                            player.volume = (rem.toFloat() / FADE_OUT_DURATION_MS.toFloat()).coerceIn(0f, 1f)
                        } else {
                            restorePlayerVolume()
                        }
                    }
                } else {
                    restorePlayerVolume()
                }
                delay(FADE_STEP_DELAY_MS)
            }
        }
    }

    private fun dispatchHeadsetHookAction(taps: Int) {
        val player = mediaSession?.player ?: return
        when {
            taps <= 0 -> Unit
            taps == 1 -> {
                if (player.isPlaying) {
                    player.pause()
                } else {
                    if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) {
                        player.prepare()
                    }
                    player.play()
                }
            }
            taps == 2 -> {
                if (player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                } else if (player.mediaItemCount > 0) {
                    player.seekTo(0, 0L)
                }
            }
            else -> {
                if (player.hasPreviousMediaItem()) {
                    player.seekToPreviousMediaItem()
                } else {
                    player.seekTo(0L)
                }
            }
        }
    }

    private inner class HeadsetHookSessionCallback : MediaSession.Callback {
        override fun onMediaButtonEvent(
            session: MediaSession,
            controllerInfo: MediaSession.ControllerInfo,
            intent: Intent
        ): Boolean {
            val keyEvent = IntentCompat.getParcelableExtra(
                intent,
                Intent.EXTRA_KEY_EVENT,
                KeyEvent::class.java
            )
            if (keyEvent != null && keyEvent.keyCode == KeyEvent.KEYCODE_HEADSETHOOK) {
                if (keyEvent.action == KeyEvent.ACTION_DOWN && keyEvent.repeatCount == 0) {
                    hookTapCount += 1
                    mainHandler.removeCallbacks(hookDispatchRunnable)
                    if (hookTapCount >= 3) {
                        val taps = hookTapCount
                        hookTapCount = 0
                        dispatchHeadsetHookAction(taps)
                    } else {
                        mainHandler.postDelayed(hookDispatchRunnable, HEADSET_HOOK_WINDOW_MS)
                    }
                }
                // Consume both ACTION_DOWN and ACTION_UP so the platform doesn't double-toggle playback.
                return true
            }
            return super.onMediaButtonEvent(session, controllerInfo, intent)
        }
    }

    private companion object {
        const val HEADSET_HOOK_WINDOW_MS = 450L
        const val FADE_OUT_DURATION_MS = 5_000L
        const val FADE_OUT_MIN_TRACK_MS = 8_000L
        const val FADE_STEP_DELAY_MS = 100L
    }
}
