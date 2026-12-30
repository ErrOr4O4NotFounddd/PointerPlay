package com.pointerplay.music.ui.screens

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.pointerplay.music.R
import com.pointerplay.music.data.local.AudioFileManager
import com.pointerplay.music.data.local.AudioTrimmerEngine
import com.pointerplay.music.data.local.RenderTempResult
import com.pointerplay.music.data.local.ToneActionItem
import com.pointerplay.music.data.local.ToneTarget
import com.pointerplay.music.data.local.TrimDestination
import com.pointerplay.music.data.local.TrimResult
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.ui.components.CrystalGlassSurface
import com.pointerplay.music.ui.components.DefaultGlassBorderBrush
import com.pointerplay.music.ui.components.PrimaryCrystalButton
import com.pointerplay.music.ui.components.PureWhiteTextShadow
import com.pointerplay.music.ui.components.ReplaceOriginalConfirmDialog
import com.pointerplay.music.ui.components.SelectedGlassBorderBrush
import com.pointerplay.music.ui.components.TonePickerSheet
import com.pointerplay.music.ui.components.crystalGlassInteractive
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.ErrorCoral
import com.pointerplay.music.ui.theme.IceBlue
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.ui.util.formatDuration
import com.pointerplay.music.ui.util.formatDurationTenths
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot

sealed interface TrimmerMode {
    data object EditMainSong : TrimmerMode
    data class CustomTone(val initialTargets: Set<ToneTarget>) : TrimmerMode
}

@Immutable
data class AudioSegment(
    val id: Long,
    val startMs: Long,
    val endMs: Long,
    val isKept: Boolean = true
)

private data class TrimmerSnapshot(
    val startMs: Long,
    val endMs: Long,
    val segments: List<AudioSegment>,
    val selectedSegmentId: Long?
)

private const val MIN_CLIP_DURATION_MS = AudioTrimmerEngine.MIN_TRIM_DURATION_MS
private const val MIN_SPLIT_SEGMENT_MS = 500L
private const val NUDGE_STEP_MS = 500L

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioTrimmerScreen(
    track: AudioTrack,
    mode: TrimmerMode,
    trimmerEngine: AudioTrimmerEngine,
    fileManager: AudioFileManager,
    ringtoneAutoTriggerToken: Int,
    onPauseMainPlayback: () -> Unit,
    onRequestWriteSettings: (Set<ToneTarget>) -> Unit,
    onRequestLegacyWritePermission: () -> Unit,
    onSaveEditedOriginal: (track: AudioTrack, tempFile: File, newDurationMs: Long) -> Unit,
    onToneSaved: (message: String, actions: List<ToneActionItem>) -> Unit,
    onError: (message: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val isCustomToneMode = mode is TrimmerMode.CustomTone
    val totalDurationMs = remember(track.id, track.duration) {
        track.duration.coerceAtLeast(MIN_CLIP_DURATION_MS)
    }

    var startMs by remember(track.id, mode) { mutableLongStateOf(0L) }
    var endMs by remember(track.id, mode) { mutableLongStateOf(totalDurationMs) }
    var nextSegmentId by remember(track.id, mode) { mutableLongStateOf(2L) }
    var segments by remember(track.id, mode) {
        mutableStateOf(
            listOf(AudioSegment(id = 1L, startMs = 0L, endMs = totalDurationMs, isKept = true))
        )
    }
    var selectedSegmentId by remember(track.id, mode) { mutableStateOf<Long?>(null) }
    var undoStack by remember(track.id, mode) { mutableStateOf<List<TrimmerSnapshot>>(emptyList()) }

    var previewPosMs by remember(track.id, mode) { mutableLongStateOf(0L) }
    var isPreviewPlaying by remember(track.id, mode) { mutableStateOf(false) }

    var waveformBars by remember(track.id) { mutableStateOf<List<Float>>(emptyList()) }
    var isLoadingWaveform by remember(track.id) { mutableStateOf(true) }

    val defaultToneName = remember(track.id, track.title) {
        val base = fileManager.sanitizeFileName(track.title).ifBlank { "Audio" }
        "${base}_tone"
    }
    var outputName by remember(track.id, mode) { mutableStateOf(defaultToneName) }
    val sanitizedOutput = remember(outputName) { fileManager.sanitizeFileName(outputName) }

    var selectedToneTargets by remember(track.id, mode) {
        mutableStateOf(
            when (mode) {
                is TrimmerMode.CustomTone -> mode.initialTargets.ifEmpty { setOf(ToneTarget.SIM1_RINGTONE) }
                TrimmerMode.EditMainSong -> emptySet()
            }
        )
    }
    var showTargetPickerSheet by remember(track.id, mode) { mutableStateOf(false) }
    var showReplaceConfirmDialog by remember(track.id, mode) { mutableStateOf(false) }

    var isProcessing by remember { mutableStateOf(false) }
    var processProgress by remember { mutableFloatStateOf(0f) }
    var processJob by remember { mutableStateOf<Job?>(null) }
    var inlineError by remember { mutableStateOf<String?>(null) }

    val keptRangesMs = remember(segments, startMs, endMs) {
        computeEffectiveKeptRanges(segments, startMs, endMs)
    }
    val totalKeptDurationMs = remember(keptRangesMs) {
        keptRangesMs.sumOf { (it.last - it.first).coerceAtLeast(0L) }
    }

    val activeSegment = remember(segments, selectedSegmentId, previewPosMs) {
        selectedSegmentId?.let { id -> segments.firstOrNull { it.id == id } }
            ?: segments.firstOrNull { previewPosMs in it.startMs..it.endMs }
            ?: segments.firstOrNull()
    }

    val canSplitAtPlayhead = remember(segments, previewPosMs, startMs, endMs) {
        val pos = previewPosMs
        pos > startMs && pos < endMs && segments.any { seg ->
            seg.startMs + MIN_SPLIT_SEGMENT_MS <= pos && pos <= seg.endMs - MIN_SPLIT_SEGMENT_MS
        }
    }

    val hasAnyEdits = startMs > 0L || endMs < totalDurationMs || segments.size > 1 || segments.any { !it.isKept }

    val animatedProgress by animateFloatAsState(
        targetValue = processProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120),
        label = "trimProgressAnim"
    )

    // Dedicated lightweight temporary ExoPlayer for seamless stitched clip preview.
    val previewPlayer = remember(track.id, track.contentUri) {
        ExoPlayer.Builder(context.applicationContext)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(track.contentUri))
                prepare()
                playWhenReady = false
            }
    }

    val currentKeptRanges by rememberUpdatedState(keptRangesMs)
    val currentStartMs by rememberUpdatedState(startMs)
    val currentEndMs by rememberUpdatedState(endMs)

    DisposableEffect(previewPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                isPreviewPlaying = isPlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    val firstStart = currentKeptRanges.firstOrNull()?.first ?: currentStartMs
                    previewPlayer.seekTo(firstStart)
                    previewPosMs = firstStart
                    if (previewPlayer.playWhenReady) {
                        previewPlayer.play()
                    }
                }
            }
        }
        previewPlayer.addListener(listener)
        onDispose {
            processJob?.cancel()
            previewPlayer.removeListener(listener)
            runCatching { previewPlayer.stop() }
            runCatching { previewPlayer.release() }
        }
    }

    // Seamless CapCut preview loop: skip removed/trimmed portions and wrap cleanly.
    LaunchedEffect(isPreviewPlaying, previewPlayer) {
        while (isActive && isPreviewPlaying) {
            val ranges = currentKeptRanges
            if (ranges.isEmpty()) {
                runCatching { previewPlayer.pause() }
                break
            }
            val pos = previewPlayer.currentPosition.coerceAtLeast(0L)
            val activeRange = ranges.firstOrNull { pos in (it.first - 60L)..it.last }
            if (activeRange != null) {
                if (pos >= activeRange.last - 35L) {
                    val idx = ranges.indexOf(activeRange)
                    val nextRange = if (idx in 0 until ranges.lastIndex) ranges[idx + 1] else ranges.first()
                    previewPlayer.seekTo(nextRange.first)
                    previewPosMs = nextRange.first
                } else {
                    previewPosMs = pos.coerceIn(activeRange.first, activeRange.last)
                }
            } else {
                // Landed inside a removed segment or outside trim handles — jump to next kept segment.
                val nextRange = ranges.firstOrNull { it.first > pos } ?: ranges.first()
                previewPlayer.seekTo(nextRange.first)
                previewPosMs = nextRange.first
            }
            delay(40L)
        }
    }

    // Extract normalized waveform bars asynchronously on Dispatchers.IO.
    LaunchedEffect(track.id, track.contentUri) {
        isLoadingWaveform = true
        waveformBars = trimmerEngine.extractWaveform(track, AudioTrimmerEngine.DEFAULT_BAR_COUNT)
        isLoadingWaveform = false
    }

    fun pushUndoSnapshot() {
        val snap = TrimmerSnapshot(
            startMs = startMs,
            endMs = endMs,
            segments = segments,
            selectedSegmentId = selectedSegmentId
        )
        undoStack = (undoStack + snap).takeLast(24)
    }

    fun stopPreview() {
        runCatching { previewPlayer.pause() }
        isPreviewPlaying = false
    }

    fun seekPreviewPlayerTo(targetMs: Long) {
        val clamped = targetMs.coerceIn(0L, totalDurationMs)
        previewPosMs = clamped
        runCatching { previewPlayer.seekTo(clamped) }
    }

    fun togglePreviewPlayback() {
        focusManager.clearFocus()
        if (isProcessing) return
        inlineError = null
        if (isPreviewPlaying) {
            stopPreview()
        } else {
            val ranges = keptRangesMs
            if (ranges.isEmpty()) {
                inlineError = "Keep at least 1.0 second of audio to preview."
                return
            }
            onPauseMainPlayback()
            val targetMs = if (ranges.any { previewPosMs in it.first until (it.last - 80L) }) {
                previewPosMs
            } else {
                ranges.first().first
            }
            previewPlayer.seekTo(targetMs)
            previewPosMs = targetMs
            previewPlayer.play()
        }
    }

    fun updateStartHandle(nextMs: Long) {
        val maxStart = (endMs - MIN_CLIP_DURATION_MS).coerceAtLeast(0L)
        val clamped = nextMs.coerceIn(0L, maxStart)
        startMs = clamped
        if (previewPosMs < clamped) {
            previewPosMs = clamped
        }
    }

    fun updateEndHandle(nextMs: Long) {
        val minEnd = (startMs + MIN_CLIP_DURATION_MS).coerceAtMost(totalDurationMs)
        val clamped = nextMs.coerceIn(minEnd, totalDurationMs)
        endMs = clamped
        if (previewPosMs > clamped) {
            previewPosMs = clamped
        }
    }

    fun handleSplitAtPlayhead() {
        inlineError = null
        val pos = previewPosMs
        val targetIndex = segments.indexOfFirst { seg ->
            seg.startMs + MIN_SPLIT_SEGMENT_MS <= pos && pos <= seg.endMs - MIN_SPLIT_SEGMENT_MS
        }
        if (targetIndex < 0 || pos <= startMs || pos >= endMs) {
            inlineError = "Move the playhead at least 0.5s inside a clip to split."
            return
        }
        pushUndoSnapshot()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val seg = segments[targetIndex]
        val left = AudioSegment(
            id = seg.id,
            startMs = seg.startMs,
            endMs = pos,
            isKept = seg.isKept
        )
        val right = AudioSegment(
            id = nextSegmentId++,
            startMs = pos,
            endMs = seg.endMs,
            isKept = seg.isKept
        )
        val updated = segments.toMutableList().apply {
            removeAt(targetIndex)
            add(targetIndex, right)
            add(targetIndex, left)
        }
        segments = updated
        selectedSegmentId = right.id
    }

    fun handleToggleSelectedSegmentKept() {
        inlineError = null
        val target = activeSegment ?: return
        val nextKept = !target.isKept
        val candidateSegments = segments.map { seg ->
            if (seg.id == target.id) seg.copy(isKept = nextKept) else seg
        }
        val candidateKept = computeEffectiveKeptRanges(candidateSegments, startMs, endMs)
        val candidateTotalMs = candidateKept.sumOf { (it.last - it.first).coerceAtLeast(0L) }
        if (!nextKept && (candidateKept.isEmpty() || candidateTotalMs < MIN_CLIP_DURATION_MS)) {
            inlineError = "Keep at least 1.0s of audio."
            return
        }
        pushUndoSnapshot()
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        segments = candidateSegments
        selectedSegmentId = target.id

        // If preview playhead is inside a newly removed segment, move it to the nearest kept clip.
        if (!nextKept && previewPosMs in target.startMs..target.endMs) {
            val fallback = candidateKept.firstOrNull { it.first >= target.endMs } ?: candidateKept.firstOrNull()
            if (fallback != null) {
                seekPreviewPlayerTo(fallback.first)
            }
        }
    }

    fun handleUndo() {
        val last = undoStack.lastOrNull() ?: return
        inlineError = null
        undoStack = undoStack.dropLast(1)
        startMs = last.startMs
        endMs = last.endMs
        segments = last.segments
        selectedSegmentId = last.selectedSegmentId
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val clampedPos = previewPosMs.coerceIn(last.startMs, last.endMs)
        if (clampedPos != previewPosMs) {
            seekPreviewPlayerTo(clampedPos)
        }
    }

    fun handleReset() {
        if (!hasAnyEdits) return
        inlineError = null
        pushUndoSnapshot()
        startMs = 0L
        endMs = totalDurationMs
        segments = listOf(AudioSegment(id = nextSegmentId++, startMs = 0L, endMs = totalDurationMs, isKept = true))
        selectedSegmentId = null
        seekPreviewPlayerTo(0L)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun runSaveCustomTone(targets: Set<ToneTarget>) {
        focusManager.clearFocus()
        if (isProcessing) return
        inlineError = null

        if (sanitizedOutput.isEmpty()) {
            inlineError = "Please enter a valid tone name."
            return
        }
        if (totalKeptDurationMs < MIN_CLIP_DURATION_MS) {
            inlineError = "Keep at least 1.0 second of audio."
            return
        }
        if (targets.isEmpty()) {
            showTargetPickerSheet = true
            return
        }
        if (!Settings.System.canWrite(context)) {
            stopPreview()
            onRequestWriteSettings(targets)
            return
        }

        stopPreview()
        isProcessing = true
        processProgress = 0.02f
        val rangesUs = keptRangesMs.map { (it.first * 1_000L)..(it.last * 1_000L) }

        processJob = scope.launch {
            try {
                val result = trimmerEngine.trimAudioSegments(
                    track = track,
                    keptRangesUs = rangesUs,
                    rawOutputBaseName = sanitizedOutput,
                    destination = TrimDestination.TONE_TARGETS,
                    toneTargets = targets,
                    onProgress = { progress -> processProgress = progress }
                )
                isProcessing = false
                when (result) {
                    is TrimResult.Success -> {
                        val report = result.toneReport
                        if (report != null) {
                            onToneSaved(report.message, report.actions)
                        } else {
                            onToneSaved("Saved custom tone \"${result.displayName}\"", emptyList())
                        }
                    }
                    TrimResult.NeedsWriteSettings -> onRequestWriteSettings(targets)
                    TrimResult.NeedsLegacyWritePermission -> onRequestLegacyWritePermission()
                    is TrimResult.Error -> {
                        inlineError = result.message
                        onError(result.message)
                    }
                }
            } catch (ce: CancellationException) {
                isProcessing = false
                throw ce
            }
        }
    }

    fun runRenderAndReplaceOriginal() {
        focusManager.clearFocus()
        if (isProcessing) return
        inlineError = null
        if (totalKeptDurationMs < MIN_CLIP_DURATION_MS) {
            inlineError = "Keep at least 1.0 second of audio."
            return
        }

        stopPreview()
        onPauseMainPlayback()
        isProcessing = true
        processProgress = 0.02f
        val rangesUs = keptRangesMs.map { (it.first * 1_000L)..(it.last * 1_000L) }

        processJob = scope.launch {
            try {
                val rendered = trimmerEngine.renderRangesToTempFile(
                    track = track,
                    keptRangesUs = rangesUs,
                    onProgress = { p -> processProgress = p }
                )
                isProcessing = false
                when (rendered) {
                    is RenderTempResult.Success -> {
                        onSaveEditedOriginal(track, rendered.tempFile, rendered.durationMs)
                    }
                    is RenderTempResult.Error -> {
                        inlineError = rendered.message
                        onError(rendered.message)
                    }
                }
            } catch (ce: CancellationException) {
                isProcessing = false
                throw ce
            }
        }
    }

    // Resume Custom Tone export automatically after returning from WRITE_SETTINGS.
    LaunchedEffect(ringtoneAutoTriggerToken) {
        if (isCustomToneMode &&
            ringtoneAutoTriggerToken > 0 &&
            !isProcessing &&
            Settings.System.canWrite(context)
        ) {
            val targets = selectedToneTargets.ifEmpty { setOf(ToneTarget.SIM1_RINGTONE) }
            runSaveCustomTone(targets)
        }
    }

    BackHandler {
        if (isProcessing) {
            processJob?.cancel()
            isProcessing = false
        } else {
            stopPreview()
            onDismiss()
        }
    }

    val keptClipCount = keptRangesMs.size
    val removedCount = segments.count { !it.isKept }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MidnightDeepest.copy(alpha = 0.22f),
                        MidnightDeepest.copy(alpha = 0.36f),
                        MidnightDeepest.copy(alpha = 0.58f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            // Top glass header with explicit mode badge.
            CrystalGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.ui.graphics.RectangleShape,
                elevationLevel = 0.14f,
                borderWidth = 0.dp,
                enableFrost = true,
                enableHardwareBlur = true,
                useRootAlignment = true,
                maxBlurRadiusDp = 24.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CrystalGlassSurface(
                            modifier = Modifier.size(40.dp),
                            shape = CircleShape,
                            elevationLevel = 0.18f,
                            enableFrost = false,
                            contentAlignment = Alignment.Center,
                            onClick = {
                                if (isProcessing) {
                                    processJob?.cancel()
                                    isProcessing = false
                                } else {
                                    stopPreview()
                                    onDismiss()
                                }
                            },
                            pressedScale = 1.09f
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.action_back),
                                    tint = CrispWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCustomToneMode) {
                                        Icons.Rounded.NotificationsActive
                                    } else {
                                        Icons.Rounded.ContentCut
                                    },
                                    contentDescription = null,
                                    tint = ElectricCyanGlow,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isCustomToneMode) "CUSTOM RINGTONE / ALARM" else "EDIT MAIN SONG",
                                    style = TextStyle(
                                        color = ElectricCyanGlow,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.05.sp,
                                        shadow = PureWhiteTextShadow
                                    )
                                )
                            }
                            Text(
                                text = track.title,
                                style = TextStyle(
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    shadow = PureWhiteTextShadow
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(0.85.dp, DefaultGlassBorderBrush, RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = formatDuration(totalDurationMs),
                                style = TextStyle(
                                    color = ElectricCyanGlow,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    shadow = PureWhiteTextShadow
                                )
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.75.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.08f),
                                        Color.White.copy(alpha = 0.34f),
                                        ElectricCyanGlow.copy(alpha = 0.32f),
                                        Color.White.copy(alpha = 0.08f)
                                    )
                                )
                            )
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 15.dp,
                        end = 15.dp,
                        top = 14.dp,
                        bottom = navBarBottom + 24.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(13.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Interactive Waveform + Outer Trim Handles + CapCut Split Segments Card.
                CrystalGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    isSelected = true,
                    elevationLevel = 0.12f,
                    tintColor = Color(0xFF060E22),
                    minTintAlpha = 0.24f,
                    enableFrost = true,
                    enableHardwareBlur = true,
                    useRootAlignment = true,
                    maxBlurRadiusDp = 22.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Start | Live Total Output Length Pill | End
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TimeReadoutChip(label = "START", value = formatDurationTenths(startMs))

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "OUTPUT LENGTH",
                                    style = TextStyle(
                                        color = ElectricCyanGlow.copy(alpha = 0.85f),
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        shadow = PureWhiteTextShadow
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(ElectricCyan.copy(alpha = 0.18f))
                                        .border(1.dp, SelectedGlassBorderBrush, RoundedCornerShape(50))
                                        .padding(horizontal = 13.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = formatDurationTenths(totalKeptDurationMs),
                                        style = TextStyle(
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            shadow = PureWhiteTextShadow
                                        )
                                    )
                                }
                            }

                            TimeReadoutChip(
                                label = "END",
                                value = formatDurationTenths(endMs),
                                alignEnd = true
                            )
                        }

                        // 1:1 Gesture Waveform + Dual Handles + Split Dividers + Segment Selection.
                        WaveformTrimBar(
                            trackId = track.id,
                            bars = waveformBars,
                            isLoading = isLoadingWaveform,
                            totalDurationMs = totalDurationMs,
                            startMs = startMs,
                            endMs = endMs,
                            segments = segments,
                            selectedSegmentId = selectedSegmentId,
                            playheadMs = previewPosMs,
                            isPlaying = isPreviewPlaying,
                            enabled = !isProcessing,
                            onDragStart = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onStartChanged = ::updateStartHandle,
                            onEndChanged = ::updateEndHandle,
                            onPlayheadDrag = { ms -> previewPosMs = ms },
                            onHandleDragFinished = { seekAfterDragMs ->
                                val safeSeek = seekAfterDragMs.coerceIn(currentStartMs, currentEndMs)
                                previewPosMs = safeSeek
                                runCatching { previewPlayer.seekTo(safeSeek) }
                            },
                            onSegmentTapped = { segId, tapMs ->
                                selectedSegmentId = segId
                                seekPreviewPlayerTo(tapMs)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp)
                        )

                        // CapCut-style Edit Toolbar: Split | Remove/Keep | Undo | Reset.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            CapCutToolbarPill(
                                icon = Icons.Rounded.ContentCut,
                                label = "Split",
                                enabled = !isProcessing && canSplitAtPlayhead,
                                isHighlighted = canSplitAtPlayhead,
                                onClick = ::handleSplitAtPlayhead,
                                modifier = Modifier.weight(1f)
                            )

                            val targetIsKept = activeSegment?.isKept ?: true
                            CapCutToolbarPill(
                                icon = if (targetIsKept) Icons.Rounded.DeleteOutline else Icons.Rounded.RestoreFromTrash,
                                label = if (targetIsKept) "Remove" else "Keep",
                                enabled = !isProcessing && activeSegment != null && segments.size > 1,
                                isDestructive = targetIsKept && segments.size > 1,
                                isHighlighted = !targetIsKept,
                                onClick = ::handleToggleSelectedSegmentKept,
                                modifier = Modifier.weight(1f)
                            )

                            CapCutIconPill(
                                icon = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo edit",
                                enabled = !isProcessing && undoStack.isNotEmpty(),
                                onClick = ::handleUndo
                            )

                            CapCutIconPill(
                                icon = Icons.Rounded.RestartAlt,
                                contentDescription = "Reset cuts",
                                enabled = !isProcessing && hasAnyEdits,
                                onClick = ::handleReset
                            )
                        }

                        // Compact live status caption.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val clipSummary = when {
                                removedCount > 0 -> "$keptClipCount kept • $removedCount removed"
                                segments.size > 1 -> "${segments.size} clips • Tap a clip to remove"
                                else -> "Move playhead & tap Split to cut middle"
                            }
                            Text(
                                text = clipSummary,
                                style = TextStyle(
                                    color = SlateLight.copy(alpha = 0.78f),
                                    fontSize = 10.5.sp,
                                    shadow = PureWhiteTextShadow
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Head ${formatDurationTenths(previewPosMs)}",
                                style = TextStyle(
                                    color = ElectricCyanGlow,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    shadow = PureWhiteTextShadow
                                )
                            )
                        }
                    }
                }

                // Precision Nudge Controls (-0.5s / +0.5s) & Stitched Preview Play/Pause.
                CrystalGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    elevationLevel = 0.08f,
                    tintColor = Color(0xFF060E22),
                    minTintAlpha = 0.18f,
                    enableFrost = true,
                    enableHardwareBlur = true,
                    useRootAlignment = true,
                    maxBlurRadiusDp = 20.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        NudgeControlGroup(
                            title = "START",
                            onMinus = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                updateStartHandle(startMs - NUDGE_STEP_MS)
                                seekPreviewPlayerTo(startMs)
                            },
                            onPlus = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                updateStartHandle(startMs + NUDGE_STEP_MS)
                                seekPreviewPlayerTo(startMs)
                            },
                            enabled = !isProcessing
                        )

                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .crystalGlassInteractive(
                                    enabled = !isProcessing,
                                    shape = CircleShape,
                                    pressedScale = 1.09f,
                                    onClick = ::togglePreviewPlayback
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(ElectricCyanGlow, ElectricCyan, IceBlue)
                                    )
                                )
                                .border(
                                    width = 1.3.dp,
                                    color = Color.White.copy(alpha = 0.78f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPreviewPlaying) "Pause preview" else "Play preview",
                                tint = MidnightDeepest,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        NudgeControlGroup(
                            title = "END",
                            onMinus = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                updateEndHandle(endMs - NUDGE_STEP_MS)
                                seekPreviewPlayerTo((endMs - 2_000L).coerceAtLeast(startMs))
                            },
                            onPlus = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                updateEndHandle(endMs + NUDGE_STEP_MS)
                            },
                            enabled = !isProcessing
                        )
                    }
                }

                // Mode-Specific Save Panel (strictly separated: CUSTOM_TONE vs EDIT_MAIN_SONG).
                CrystalGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    elevationLevel = 0.08f,
                    tintColor = Color(0xFF060E22),
                    minTintAlpha = 0.18f,
                    enableFrost = true,
                    enableHardwareBlur = true,
                    useRootAlignment = true,
                    maxBlurRadiusDp = 20.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isCustomToneMode) {
                            Text(
                                text = "CUSTOM TONE NAME (ORIGINAL SONG UNTOUCHED)",
                                style = TextStyle(
                                    color = ElectricCyanGlow,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp,
                                    shadow = PureWhiteTextShadow
                                )
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(
                                        width = 1.dp,
                                        brush = if (sanitizedOutput.isNotEmpty()) {
                                            SelectedGlassBorderBrush
                                        } else {
                                            DefaultGlassBorderBrush
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .padding(start = 14.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (outputName.isEmpty()) {
                                        Text(
                                            text = "Enter tone name",
                                            color = SlateLight.copy(alpha = 0.56f),
                                            fontSize = 13.5.sp
                                        )
                                    }
                                    BasicTextField(
                                        value = outputName,
                                        onValueChange = { if (it.length <= 80) outputName = it },
                                        enabled = !isProcessing,
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = CrispWhite,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        cursorBrush = SolidColor(ElectricCyanGlow),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ElectricCyan.copy(alpha = 0.16f))
                                        .border(0.8.dp, ElectricCyanGlow.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = ".m4a",
                                        color = ElectricCyanGlow,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Target summary chips + Edit button.
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "SELECTED TARGETS",
                                        style = TextStyle(
                                            color = ElectricCyanGlow.copy(alpha = 0.90f),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.85.sp,
                                            shadow = PureWhiteTextShadow
                                        )
                                    )
                                    Text(
                                        text = "Edit",
                                        color = ElectricCyanGlow,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .crystalGlassInteractive(
                                                enabled = !isProcessing,
                                                shape = RoundedCornerShape(50),
                                                pressedScale = 1.08f,
                                                onClick = { showTargetPickerSheet = true }
                                            )
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ToneTarget.entries.filter { it in selectedToneTargets }.forEach { target ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(ElectricCyan.copy(alpha = 0.16f))
                                                .border(0.8.dp, SelectedGlassBorderBrush, RoundedCornerShape(50))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = target.shortLabel,
                                                color = CrispWhite,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // EDIT_MAIN_SONG mode — clean, zero tone clutter.
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.055f))
                                    .border(0.85.dp, DefaultGlassBorderBrush, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCut,
                                    contentDescription = null,
                                    tint = ElectricCyanGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Updates the original song file directly without creating duplicates. Playlist links & custom cover are preserved.",
                                    color = SlateLight.copy(alpha = 0.86f),
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        AnimatedVisibility(visible = inlineError != null) {
                            Text(
                                text = inlineError.orEmpty(),
                                color = ErrorCoral,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        AnimatedVisibility(
                            visible = isProcessing,
                            enter = fadeIn(tween(150)),
                            exit = fadeOut(tween(150))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = ElectricCyanGlow,
                                            trackColor = Color.White.copy(alpha = 0.16f),
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isCustomToneMode) {
                                                "Creating & applying tone…"
                                            } else {
                                                "Rendering edited song…"
                                            },
                                            color = CrispWhite,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = "${(animatedProgress * 100).toInt()}%",
                                        color = ElectricCyanGlow,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.14f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedProgress.coerceIn(0.03f, 1f))
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(ElectricCyan, ElectricCyanGlow)
                                                )
                                            )
                                    )
                                }
                            }
                        }

                        if (isCustomToneMode) {
                            val enabled = !isProcessing && sanitizedOutput.isNotEmpty() && selectedToneTargets.isNotEmpty() && totalKeptDurationMs >= MIN_CLIP_DURATION_MS
                            PrimaryCrystalButton(
                                label = "Save & Apply Tone (${selectedToneTargets.size})",
                                icon = Icons.Rounded.NotificationsActive,
                                enabled = enabled,
                                onClick = { runSaveCustomTone(selectedToneTargets) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            val enabled = !isProcessing && totalKeptDurationMs >= MIN_CLIP_DURATION_MS
                            PrimaryCrystalButton(
                                label = "Save & Replace Original",
                                icon = Icons.Rounded.Save,
                                enabled = enabled,
                                onClick = {
                                    inlineError = null
                                    showReplaceConfirmDialog = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTargetPickerSheet && isCustomToneMode) {
        TonePickerSheet(
            track = track,
            initialTargets = selectedToneTargets.ifEmpty { setOf(ToneTarget.SIM1_RINGTONE) },
            showLengthSelector = false,
            confirmLabelOverride = "Save Targets",
            onApplyFullSong = { chosen ->
                selectedToneTargets = chosen
                showTargetPickerSheet = false
            },
            onDismiss = { showTargetPickerSheet = false }
        )
    }

    if (showReplaceConfirmDialog && !isCustomToneMode) {
        ReplaceOriginalConfirmDialog(
            trackTitle = track.title,
            newDurationMs = totalKeptDurationMs,
            onConfirmReplace = {
                showReplaceConfirmDialog = false
                runRenderAndReplaceOriginal()
            },
            onDismiss = { showReplaceConfirmDialog = false }
        )
    }
}

private fun computeEffectiveKeptRanges(
    segments: List<AudioSegment>,
    trimStartMs: Long,
    trimEndMs: Long
): List<LongRange> {
    if (trimEndMs <= trimStartMs) return emptyList()
    val raw = segments
        .filter { it.isKept }
        .mapNotNull { seg ->
            val s = maxOf(seg.startMs, trimStartMs)
            val e = minOf(seg.endMs, trimEndMs)
            if (e > s) s..e else null
        }
        .sortedBy { it.first }
    if (raw.isEmpty()) return emptyList()
    val merged = mutableListOf<LongRange>()
    var current = raw.first()
    for (i in 1 until raw.size) {
        val next = raw[i]
        if (next.first <= current.last + 2L) {
            current = current.first..maxOf(current.last, next.last)
        } else {
            merged.add(current)
            current = next
        }
    }
    merged.add(current)
    return merged
}

@Composable
private fun TimeReadoutChip(
    label: String,
    value: String,
    alignEnd: Boolean = false
) {
    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = SlateLight.copy(alpha = 0.72f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                shadow = PureWhiteTextShadow
            )
        )
        Text(
            text = value,
            style = TextStyle(
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                shadow = PureWhiteTextShadow
            )
        )
    }
}

@Composable
private fun CapCutToolbarPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    isDestructive: Boolean = false
) {
    val contentTint = when {
        !enabled -> SlateLight.copy(alpha = 0.36f)
        isDestructive -> ErrorCoral
        isHighlighted -> ElectricCyanGlow
        else -> CrispWhite
    }
    CrystalGlassSurface(
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(12.dp),
        isSelected = enabled && isHighlighted,
        elevationLevel = if (enabled && isHighlighted) 0.16f else 0.06f,
        customBorderBrush = if (enabled && isDestructive) {
            Brush.linearGradient(listOf(ErrorCoral.copy(alpha = 0.65f), ErrorCoral.copy(alpha = 0.35f)))
        } else {
            null
        },
        enableFrost = false,
        enabled = enabled,
        onClick = onClick,
        pressedScale = 1.05f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                color = contentTint,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CapCutIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    CrystalGlassSurface(
        modifier = Modifier.size(38.dp),
        shape = RoundedCornerShape(12.dp),
        elevationLevel = 0.06f,
        enableFrost = false,
        enabled = enabled,
        contentAlignment = Alignment.Center,
        onClick = onClick,
        pressedScale = 1.08f
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) CrispWhite else SlateLight.copy(alpha = 0.34f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun NudgeControlGroup(
    title: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    enabled: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "$title (±0.5s)",
            style = TextStyle(
                color = SlateLight.copy(alpha = 0.78f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                shadow = PureWhiteTextShadow
            )
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NudgeCrystalButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "$title minus 0.5 seconds",
                enabled = enabled,
                onClick = onMinus
            )
            NudgeCrystalButton(
                icon = Icons.Rounded.Add,
                contentDescription = "$title plus 0.5 seconds",
                enabled = enabled,
                onClick = onPlus
            )
        }
    }
}

@Composable
private fun NudgeCrystalButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    CrystalGlassSurface(
        modifier = Modifier.size(38.dp),
        shape = CircleShape,
        elevationLevel = 0.10f,
        enableFrost = false,
        enabled = enabled,
        contentAlignment = Alignment.Center,
        onClick = onClick,
        pressedScale = 1.10f,
        hapticEnabled = false
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) CrispWhite else SlateLight.copy(alpha = 0.40f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private enum class DragTarget {
    NONE,
    START_HANDLE,
    END_HANDLE,
    PLAYHEAD
}

@Composable
private fun WaveformTrimBar(
    trackId: Long,
    bars: List<Float>,
    isLoading: Boolean,
    totalDurationMs: Long,
    startMs: Long,
    endMs: Long,
    segments: List<AudioSegment>,
    selectedSegmentId: Long?,
    playheadMs: Long,
    isPlaying: Boolean,
    enabled: Boolean,
    onDragStart: () -> Unit,
    onStartChanged: (Long) -> Unit,
    onEndChanged: (Long) -> Unit,
    onPlayheadDrag: (Long) -> Unit,
    onHandleDragFinished: (Long) -> Unit,
    onSegmentTapped: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val startMsState by rememberUpdatedState(startMs)
    val endMsState by rememberUpdatedState(endMs)
    val playheadMsState by rememberUpdatedState(playheadMs)
    val segmentsState by rememberUpdatedState(segments)
    val totalMsState by rememberUpdatedState(totalDurationMs)
    val enabledState by rememberUpdatedState(enabled)
    val onDragStartState by rememberUpdatedState(onDragStart)
    val onStartState by rememberUpdatedState(onStartChanged)
    val onEndState by rememberUpdatedState(onEndChanged)
    val onPlayheadDragState by rememberUpdatedState(onPlayheadDrag)
    val onDragFinishedState by rememberUpdatedState(onHandleDragFinished)
    val onSegmentTappedState by rememberUpdatedState(onSegmentTapped)
    val viewConfig = LocalViewConfiguration.current

    val placeholderBars = remember {
        List(AudioTrimmerEngine.DEFAULT_BAR_COUNT) { idx ->
            val t = idx / AudioTrimmerEngine.DEFAULT_BAR_COUNT.toFloat()
            0.22f + 0.14f * abs(kotlin.math.sin(t * Math.PI * 5.0).toFloat())
        }
    }
    val renderBars = if (bars.isNotEmpty()) bars else placeholderBars

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(0.9.dp, DefaultGlassBorderBrush, RoundedCornerShape(14.dp))
            // Keyed strictly on trackId & totalDurationMs so active drags are NEVER cancelled.
            .pointerInput(trackId, totalDurationMs) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!enabledState) return@awaitEachGesture

                    val horizontalPadPx = 16.dp.toPx()
                    val usableWidthPx = (size.width - horizontalPadPx * 2f).coerceAtLeast(1f)
                    val total = totalMsState.coerceAtLeast(1L).toFloat()

                    val startX = horizontalPadPx + (startMsState.toFloat() / total).coerceIn(0f, 1f) * usableWidthPx
                    val endX = horizontalPadPx + (endMsState.toFloat() / total).coerceIn(0f, 1f) * usableWidthPx
                    val playheadX = horizontalPadPx + (playheadMsState.toFloat() / total).coerceIn(0f, 1f) * usableWidthPx

                    // Generous 44dp+ hit zones around Start, End, and Playhead.
                    val handleHitRadiusPx = 28.dp.toPx()
                    val distStart = abs(down.position.x - startX)
                    val distEnd = abs(down.position.x - endX)
                    val distHead = abs(down.position.x - playheadX)

                    val pickedTarget = when {
                        distStart <= handleHitRadiusPx && distStart <= distEnd && distStart <= distHead -> DragTarget.START_HANDLE
                        distEnd <= handleHitRadiusPx && distEnd <= distHead -> DragTarget.END_HANDLE
                        distHead <= handleHitRadiusPx && down.position.x in (startX - 4f)..(endX + 4f) -> DragTarget.PLAYHEAD
                        distStart <= handleHitRadiusPx && distStart <= distEnd -> DragTarget.START_HANDLE
                        distEnd <= handleHitRadiusPx -> DragTarget.END_HANDLE
                        else -> DragTarget.PLAYHEAD
                    }

                    val targetAnchorX = when (pickedTarget) {
                        DragTarget.START_HANDLE -> startX
                        DragTarget.END_HANDLE -> endX
                        DragTarget.PLAYHEAD -> down.position.x.coerceIn(horizontalPadPx, horizontalPadPx + usableWidthPx)
                        DragTarget.NONE -> down.position.x
                    }
                    // Zero jump on grab: keep finger relative to handle center.
                    val grabOffsetPx = if (pickedTarget == DragTarget.PLAYHEAD && distHead > handleHitRadiusPx) {
                        0f
                    } else {
                        down.position.x - targetAnchorX
                    }

                    val touchSlop = viewConfig.touchSlop
                    val startDownPos = down.position
                    var movedPastSlop = false
                    var lastMappedMs = playheadMsState
                    var startedHandleDrag = false

                    fun mapXToMs(rawX: Float): Long {
                        val effectiveX = rawX - grabOffsetPx
                        val frac = ((effectiveX - horizontalPadPx) / usableWidthPx).coerceIn(0f, 1f)
                        return (frac * total).toLong()
                    }

                    drag(down.id) { change ->
                        val delta = change.position - startDownPos
                        if (!movedPastSlop && hypot(delta.x, delta.y) >= touchSlop) {
                            movedPastSlop = true
                            if (!startedHandleDrag) {
                                startedHandleDrag = true
                                onDragStartState()
                            }
                        }
                        if (movedPastSlop) {
                            change.consume()
                            val ms = mapXToMs(change.position.x)
                            lastMappedMs = ms
                            when (pickedTarget) {
                                DragTarget.START_HANDLE -> onStartState(ms)
                                DragTarget.END_HANDLE -> onEndState(ms)
                                DragTarget.PLAYHEAD -> onPlayheadDragState(ms)
                                DragTarget.NONE -> Unit
                            }
                        }
                    }

                    if (!movedPastSlop) {
                        // Tap without dragging: select the tapped segment and place playhead there.
                        val tapFrac = ((down.position.x - horizontalPadPx) / usableWidthPx).coerceIn(0f, 1f)
                        val tapMs = (tapFrac * total).toLong()
                        val tappedSeg = segmentsState.firstOrNull { tapMs in it.startMs..it.endMs }
                        if (tappedSeg != null) {
                            onSegmentTappedState(tappedSeg.id, tapMs)
                        } else {
                            onDragFinishedState(tapMs)
                        }
                    } else {
                        // Seek ExoPlayer cleanly ONLY on drag release (never spam seekTo per frame).
                        when (pickedTarget) {
                            DragTarget.START_HANDLE -> onDragFinishedState(startMsState)
                            DragTarget.END_HANDLE -> onDragFinishedState((endMsState - 2_000L).coerceAtLeast(startMsState))
                            DragTarget.PLAYHEAD -> onDragFinishedState(lastMappedMs)
                            DragTarget.NONE -> Unit
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val horizontalPad = 16.dp.toPx()
            val verticalPad = 10.dp.toPx()
            val trackLeft = horizontalPad
            val trackWidth = (size.width - horizontalPad * 2f).coerceAtLeast(1f)
            val centerY = size.height / 2f
            val maxBarHeight = (size.height - verticalPad * 2f - 4.dp.toPx()).coerceAtLeast(16f)

            val total = totalDurationMs.coerceAtLeast(1L).toFloat()
            val startFrac = (startMs.toFloat() / total).coerceIn(0f, 1f)
            val endFrac = (endMs.toFloat() / total).coerceIn(startFrac, 1f)
            val playheadFrac = (playheadMs.toFloat() / total).coerceIn(0f, 1f)

            val startX = trackLeft + startFrac * trackWidth
            val endX = trackLeft + endFrac * trackWidth
            val playheadX = trackLeft + playheadFrac * trackWidth

            val railTop = 5.dp.toPx()
            val railBottom = size.height - 5.dp.toPx()
            val railHeight = railBottom - railTop

            // 1. Segment background tints inside the outer trim window.
            for (seg in segments) {
                val segLeft = (trackLeft + (seg.startMs.toFloat() / total) * trackWidth).coerceIn(startX, endX)
                val segRight = (trackLeft + (seg.endMs.toFloat() / total) * trackWidth).coerceIn(segLeft, endX)
                if (segRight - segLeft <= 1f) continue

                if (seg.isKept) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                ElectricCyan.copy(alpha = 0.20f),
                                ElectricCyanGlow.copy(alpha = 0.12f),
                                ElectricCyan.copy(alpha = 0.20f)
                            )
                        ),
                        topLeft = Offset(segLeft, railTop),
                        size = Size(segRight - segLeft, railHeight)
                    )
                } else {
                    // Removed segment tinted coral/red + dark veil.
                    drawRect(
                        color = MidnightDeepest.copy(alpha = 0.56f),
                        topLeft = Offset(segLeft, railTop),
                        size = Size(segRight - segLeft, railHeight)
                    )
                    drawRect(
                        color = ErrorCoral.copy(alpha = 0.24f),
                        topLeft = Offset(segLeft, railTop),
                        size = Size(segRight - segLeft, railHeight)
                    )
                }
            }

            // 2. Waveform bars colored by kept / removed / trimmed status.
            val count = renderBars.size
            val slotW = trackWidth / count.coerceAtLeast(1)
            val barW = (slotW * 0.56f).coerceAtLeast(2.dp.toPx())
            val keptBrush = Brush.verticalGradient(
                colors = listOf(ElectricCyanGlow, ElectricCyan, ElectricCyanGlow)
            )

            for (i in 0 until count) {
                val barCenterX = trackLeft + (i + 0.5f) * slotW
                val barMs = ((barCenterX - trackLeft) / trackWidth * total).toLong().coerceIn(0L, totalDurationMs)
                val amp = renderBars[i].coerceIn(0.10f, 1f)
                val barH = (amp * maxBarHeight).coerceAtLeast(4.dp.toPx())
                val insideTrim = barCenterX in startX..endX && !isLoading
                val seg = segments.firstOrNull { barMs in it.startMs..it.endMs }
                val isKept = seg?.isKept ?: true

                when {
                    insideTrim && isKept -> {
                        drawRoundRect(
                            color = ElectricCyanGlow.copy(alpha = 0.18f),
                            topLeft = Offset(barCenterX - barW * 0.9f, centerY - barH / 2f - 1.5f),
                            size = Size(barW * 1.8f, barH + 3f),
                            cornerRadius = CornerRadius(barW, barW)
                        )
                        drawRoundRect(
                            brush = keptBrush,
                            topLeft = Offset(barCenterX - barW / 2f, centerY - barH / 2f),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                    insideTrim && !isKept -> {
                        drawRoundRect(
                            color = ErrorCoral.copy(alpha = 0.36f),
                            topLeft = Offset(barCenterX - barW / 2f, centerY - barH / 2f),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                    else -> {
                        drawRoundRect(
                            color = Color.White.copy(alpha = if (isLoading) 0.16f else 0.22f),
                            topLeft = Offset(barCenterX - barW / 2f, centerY - barH / 2f),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
            }

            // 3. Strikethrough crossed indicator on removed segments.
            for (seg in segments) {
                if (seg.isKept) continue
                val segLeft = (trackLeft + (seg.startMs.toFloat() / total) * trackWidth).coerceIn(startX, endX)
                val segRight = (trackLeft + (seg.endMs.toFloat() / total) * trackWidth).coerceIn(segLeft, endX)
                val segW = segRight - segLeft
                if (segW <= 4f) continue

                drawLine(
                    color = ErrorCoral.copy(alpha = 0.80f),
                    start = Offset(segLeft + 4f, centerY),
                    end = Offset(segRight - 4f, centerY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                if (segW >= 18.dp.toPx()) {
                    val cx = (segLeft + segRight) / 2f
                    val badgeR = 7.5.dp.toPx()
                    drawCircle(
                        color = MidnightDeepest.copy(alpha = 0.84f),
                        radius = badgeR,
                        center = Offset(cx, centerY)
                    )
                    drawCircle(
                        color = ErrorCoral.copy(alpha = 0.85f),
                        radius = badgeR,
                        center = Offset(cx, centerY),
                        style = Stroke(width = 1.1.dp.toPx())
                    )
                    val xOff = 3.2.dp.toPx()
                    drawLine(
                        color = ErrorCoral,
                        start = Offset(cx - xOff, centerY - xOff),
                        end = Offset(cx + xOff, centerY + xOff),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = ErrorCoral,
                        start = Offset(cx + xOff, centerY - xOff),
                        end = Offset(cx - xOff, centerY + xOff),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // 4. Outer trimmed intro/outro dark veil.
            if (startX > 0f) {
                drawRect(
                    color = MidnightDeepest.copy(alpha = 0.50f),
                    topLeft = Offset(0f, 0f),
                    size = Size(startX, size.height)
                )
            }
            if (endX < size.width) {
                drawRect(
                    color = MidnightDeepest.copy(alpha = 0.50f),
                    topLeft = Offset(endX, 0f),
                    size = Size(size.width - endX, size.height)
                )
            }

            // 5. Top & bottom glowing cyan frame rails.
            if (endX > startX) {
                drawLine(
                    brush = Brush.horizontalGradient(listOf(ElectricCyan, ElectricCyanGlow, ElectricCyan)),
                    start = Offset(startX, railTop),
                    end = Offset(endX, railTop),
                    strokeWidth = 2.dp.toPx()
                )
                drawLine(
                    brush = Brush.horizontalGradient(listOf(ElectricCyan, ElectricCyanGlow, ElectricCyan)),
                    start = Offset(startX, railBottom),
                    end = Offset(endX, railBottom),
                    strokeWidth = 2.dp.toPx()
                )
            }

            // 6. Selected segment crisp white highlight outline.
            if (selectedSegmentId != null && segments.size > 1) {
                val sel = segments.firstOrNull { it.id == selectedSegmentId }
                if (sel != null) {
                    val segLeft = (trackLeft + (sel.startMs.toFloat() / total) * trackWidth).coerceIn(startX, endX)
                    val segRight = (trackLeft + (sel.endMs.toFloat() / total) * trackWidth).coerceIn(segLeft, endX)
                    if (segRight - segLeft > 2f) {
                        drawRoundRect(
                            color = if (sel.isKept) Color.White.copy(alpha = 0.92f) else ErrorCoral.copy(alpha = 0.95f),
                            topLeft = Offset(segLeft + 1f, railTop + 1f),
                            size = Size((segRight - segLeft - 2f).coerceAtLeast(1f), railHeight - 2f),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            // 7. Glowing vertical cut divider lines between split segments.
            for (i in 0 until segments.lastIndex) {
                val cutMs = segments[i].endMs
                val cutX = trackLeft + (cutMs.toFloat() / total) * trackWidth
                if (cutX > startX + 2f && cutX < endX - 2f) {
                    drawLine(
                        color = ElectricCyanGlow.copy(alpha = 0.42f),
                        start = Offset(cutX, railTop),
                        end = Offset(cutX, railBottom),
                        strokeWidth = 4.dp.toPx()
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.96f),
                        start = Offset(cutX, railTop),
                        end = Offset(cutX, railBottom),
                        strokeWidth = 1.6.dp.toPx()
                    )
                }
            }

            // 8. Live playhead line & knob.
            if (isPlaying || playheadMs > 0L) {
                drawLine(
                    color = Color.White.copy(alpha = 0.95f),
                    start = Offset(playheadX, railTop - 1.dp.toPx()),
                    end = Offset(playheadX, railBottom + 1.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx()
                )
                drawCircle(
                    color = ElectricCyanGlow,
                    radius = 5.dp.toPx(),
                    center = Offset(playheadX, railTop)
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.8.dp.toPx(),
                    center = Offset(playheadX, railTop)
                )
            }

            // 9. Draggable Start & End outer glass handles (sleek compact proportions).
            fun drawHandle(centerX: Float) {
                val handleW = 11.dp.toPx()
                val handleH = size.height - 6.dp.toPx()
                val top = 3.dp.toPx()
                val cornerR = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                drawRoundRect(
                    color = ElectricCyanGlow.copy(alpha = 0.34f),
                    topLeft = Offset(centerX - handleW * 0.72f, top - 1.5.dp.toPx()),
                    size = Size(handleW * 1.44f, handleH + 3.dp.toPx()),
                    cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.96f), ElectricCyanGlow, ElectricCyan)
                    ),
                    topLeft = Offset(centerX - handleW / 2f, top),
                    size = Size(handleW, handleH),
                    cornerRadius = cornerR
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.88f),
                    topLeft = Offset(centerX - handleW / 2f, top),
                    size = Size(handleW, handleH),
                    cornerRadius = cornerR,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawLine(
                    color = MidnightDeepest.copy(alpha = 0.72f),
                    start = Offset(centerX, centerY - 9.dp.toPx()),
                    end = Offset(centerX, centerY + 9.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            drawHandle(startX)
            drawHandle(endX)
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(50))
                    .background(MidnightDeepest.copy(alpha = 0.74f))
                    .border(0.8.dp, SelectedGlassBorderBrush, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Analyzing waveform…",
                    color = ElectricCyanGlow,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
