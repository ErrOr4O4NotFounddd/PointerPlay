package com.pointerplay.music.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.core.content.IntentCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.pointerplay.music.MainActivity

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

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) {
                    AudioVisualizerBus.clear()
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
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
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
    }
}
