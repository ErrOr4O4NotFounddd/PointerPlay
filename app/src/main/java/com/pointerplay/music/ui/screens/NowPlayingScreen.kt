package com.pointerplay.music.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.pointerplay.music.R
import com.pointerplay.music.data.model.PLAYBACK_SPEED_PRESETS
import com.pointerplay.music.data.model.PlaybackPosition
import com.pointerplay.music.data.model.PlaybackUiState
import com.pointerplay.music.data.model.RepeatModeOption
import com.pointerplay.music.service.AudioVisualizerBus
import com.pointerplay.music.service.SleepTimerBus
import com.pointerplay.music.ui.components.CrystalGlassSurface
import com.pointerplay.music.ui.components.DefaultGlassBorderBrush
import com.pointerplay.music.ui.components.PureWhiteTextShadow
import com.pointerplay.music.ui.components.SelectedGlassBorderBrush
import com.pointerplay.music.ui.components.crystalGlassInteractive
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.IceBlue
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.ui.util.formatDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import java.io.File
import java.util.Locale
import kotlin.math.abs

private const val CD_DEGREES_PER_SECOND = 360f / 19f // Smooth ~19s full clockwise turn.

private val DiscOuterRimBrush = Brush.linearGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.88f),
        ElectricCyanGlow.copy(alpha = 0.58f),
        Color.White.copy(alpha = 0.24f),
        ElectricCyanGlow.copy(alpha = 0.42f)
    )
)

private val DiscFallbackBrush = Brush.radialGradient(
    colors = listOf(
        Color(0xCC122B5C),
        Color(0xCC0A193B),
        Color(0xD9050D22)
    )
)

private val DiscGlossSheenBrush = Brush.sweepGradient(
    colorStops = arrayOf(
        0.00f to Color.Transparent,
        0.10f to Color.White.copy(alpha = 0.14f),
        0.22f to Color.Transparent,
        0.50f to Color.Transparent,
        0.62f to ElectricCyanGlow.copy(alpha = 0.12f),
        0.74f to Color.Transparent,
        1.00f to Color.Transparent
    )
)

private val ShuffleActiveBorderBrush = Brush.linearGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.92f),
        ElectricCyanGlow,
        ElectricCyan
    )
)

// Vivid multi-color neon spectrum palette across the 26 bars.
private val VisualizerSpectrumStops = listOf(
    Color(0xFF22D3EE), // Electric cyan
    Color(0xFF38BDF8), // Sky blue
    Color(0xFF818CF8), // Indigo
    Color(0xFFA855F7), // Violet
    Color(0xFFEC4899), // Magenta / pink
    Color(0xFFF59E0B), // Warm amber
    Color(0xFFFACC15), // Gold
    Color(0xFF34D399)  // Emerald green
)

private val NowPlayingTitleStyle = TextStyle(
    color = Color.White,
    fontSize = 20.sp,
    fontWeight = FontWeight.Bold,
    textAlign = TextAlign.Center,
    shadow = PureWhiteTextShadow
)

private val NowPlayingArtistStyle = TextStyle(
    color = ElectricCyanGlow,
    fontSize = 14.5.sp,
    fontWeight = FontWeight.SemiBold,
    textAlign = TextAlign.Center,
    shadow = PureWhiteTextShadow
)

private data class NowPlayingFeedback(
    val id: Long,
    val icon: ImageVector,
    val label: String,
    val isAccent: Boolean
)

@Composable
fun NowPlayingScreen(
    playback: PlaybackUiState,
    positionFlow: StateFlow<PlaybackPosition>,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onSpeedChanged: (Float) -> Unit,
    onAddToPlaylistClick: () -> Unit,
    customImagePath: String?,
    customImageVersion: Long,
    onOpenSongBackgroundSheet: () -> Unit,
    onTrimClick: () -> Unit,
    onMoreClick: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val track = playback.currentTrack
    val hasCustomBackground = !customImagePath.isNullOrBlank() && File(customImagePath).exists()

    var showVisualizer by remember { mutableStateOf(false) }
    var showSpeedPanel by remember { mutableStateOf(false) }

    BackHandler {
        if (showSpeedPanel) {
            showSpeedPanel = false
        } else {
            onDismiss()
        }
    }

    var feedbackCounter by remember { mutableLongStateOf(0L) }
    var feedbackToast by remember { mutableStateOf<NowPlayingFeedback?>(null) }

    LaunchedEffect(feedbackToast?.id) {
        if (feedbackToast != null) {
            delay(1500L)
            feedbackToast = null
        }
    }

    fun emitFeedback(icon: ImageVector, label: String, isAccent: Boolean) {
        feedbackCounter += 1L
        feedbackToast = NowPlayingFeedback(
            id = feedbackCounter,
            icon = icon,
            label = label,
            isAccent = isAccent
        )
    }

    val queueLabel = if (playback.queueSize > 0 && playback.queueIndex >= 0) {
        "#${playback.queueIndex + 1}/${playback.queueSize}"
    } else {
        "#0/0"
    }
    val speedLabel = formatSpeedShort(playback.playbackSpeed)
    val discStageSize = 266.dp

    // Light atmospheric scrim keeping the Main App Background crisp behind transparent glass controls.
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MidnightDeepest.copy(alpha = 0.14f),
                        MidnightDeepest.copy(alpha = 0.24f),
                        MidnightDeepest.copy(alpha = 0.42f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(
                    start = 18.dp,
                    end = 18.dp,
                    top = 8.dp,
                    bottom = navBarBottom + 20.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: symmetrical close chevron circle, title, and 3-dot song options menu.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CrystalGlassSurface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    elevationLevel = 0.06f,
                    enableFrost = false,
                    enableHardwareBlur = false,
                    useRootAlignment = false,
                    contentAlignment = Alignment.Center,
                    onClick = onDismiss,
                    pressedScale = 1.09f
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.action_close),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.now_playing_title).uppercase(Locale.getDefault()),
                        style = TextStyle(
                            color = ElectricCyanGlow,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            shadow = PureWhiteTextShadow
                        )
                    )
                    Text(
                        text = queueLabel,
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.90f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            shadow = PureWhiteTextShadow
                        )
                    )
                    ActiveSleepTimerBadge(onClick = onOpenSleepTimer)
                }

                CrystalGlassSurface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    elevationLevel = 0.06f,
                    enableFrost = false,
                    enableHardwareBlur = false,
                    useRootAlignment = false,
                    contentAlignment = Alignment.Center,
                    enabled = playback.hasTrack,
                    onClick = onMoreClick,
                    pressedScale = 1.09f
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.action_more_options),
                            tint = if (playback.hasTrack) Color.White else SlateLight.copy(alpha = 0.42f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Middle region occupying all space strictly ABOVE the bottom action row.
            // Hosting the floating Speed overlay inside this Box guarantees it never overlaps bottom buttons.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
            // Interactive Center Stage: tap to crossfade between Spinning CD Disc and Live Spectrum Visualizer.
            Box(
                modifier = Modifier
                    .size(discStageSize)
                    .crystalGlassInteractive(
                        shape = CircleShape,
                        pressedScale = 1.03f,
                        onClickLabel = if (showVisualizer) "Show CD disc" else "Show audio visualizer",
                        onClick = { showVisualizer = !showVisualizer }
                    ),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = showVisualizer,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(tween(240), initialScale = 0.92f))
                            .togetherWith(fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.92f))
                    },
                    label = "discVisualizerToggle"
                ) { visualizerActive ->
                    if (visualizerActive) {
                        ColorfulSpectrumVisualizer(
                            isPlaying = playback.isPlaying,
                            stageSize = discStageSize
                        )
                    } else {
                        SpinningCdDisc(
                            trackId = track?.id,
                            albumArtUri = track?.albumArtUri,
                            customImagePath = customImagePath,
                            customImageVersion = customImageVersion,
                            contentDescription = track?.title ?: "CD Disc",
                            isPlaying = playback.isPlaying,
                            discSize = 252.dp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (showVisualizer) "Tap for CD Disc" else "Tap disc for Visualizer",
                style = TextStyle(
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = PureWhiteTextShadow
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Sheer transparent Apple glass track metadata card.
            CrystalGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevationLevel = 0.06f,
                tintColor = Color(0xFF060E22),
                minTintAlpha = 0.14f,
                customBorderBrush = DefaultGlassBorderBrush,
                borderWidth = 0.95.dp,
                enableFrost = false,
                enableHardwareBlur = false,
                useRootAlignment = false
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = track?.title ?: "No track playing",
                        style = NowPlayingTitleStyle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track?.artist ?: "Select a song from your library",
                        style = NowPlayingArtistStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = track?.album ?: "PointerPlay Offline",
                            style = TextStyle(
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 12.sp,
                                shadow = PureWhiteTextShadow
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(ElectricCyanGlow.copy(alpha = 0.14f))
                                .border(0.75.dp, ElectricCyanGlow.copy(alpha = 0.52f), RoundedCornerShape(7.dp))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = queueLabel,
                                color = ElectricCyanGlow,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Isolated leaf composable collecting 250ms position ticks without recomposing the disc or screen.
            NowPlayingSeekBar(
                positionFlow = positionFlow,
                fallbackDurationMs = playback.durationMs,
                onSeekTo = onSeekTo
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Core playback controls row (Shuffle | Prev | Play/Pause | Next | Repeat).
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ShuffleCrystalButton(
                    isEnabled = playback.shuffleEnabled,
                    onClick = {
                        val nextState = !playback.shuffleEnabled
                        onToggleShuffle()
                        emitFeedback(
                            icon = Icons.Rounded.Shuffle,
                            label = if (nextState) "Shuffle: ON" else "Shuffle: OFF",
                            isAccent = nextState
                        )
                    }
                )

                NowPlayingIconButton(
                    size = 54.dp,
                    iconSize = 28.dp,
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.action_previous),
                    enabled = playback.hasTrack,
                    tint = if (playback.hasTrack) Color.White else SlateLight.copy(alpha = 0.45f),
                    onClick = onPreviousClick
                )

                // Prominent crystal Play/Pause lens.
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .crystalGlassInteractive(
                            shape = CircleShape,
                            pressedScale = 1.09f,
                            onClick = onTogglePlayPause
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(ElectricCyanGlow, ElectricCyan, IceBlue))
                        )
                        .border(
                            width = 1.4.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.85f),
                                    ElectricCyanGlow.copy(alpha = 0.45f),
                                    Color.White.copy(alpha = 0.25f)
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) {
                            Icons.Rounded.Pause
                        } else {
                            Icons.Rounded.PlayArrow
                        },
                        contentDescription = stringResource(
                            if (playback.isPlaying) R.string.action_pause else R.string.action_play
                        ),
                        tint = MidnightDeepest,
                        modifier = Modifier.size(36.dp)
                    )
                }

                NowPlayingIconButton(
                    size = 54.dp,
                    iconSize = 28.dp,
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.action_next),
                    enabled = playback.hasTrack,
                    tint = if (playback.hasTrack) Color.White else SlateLight.copy(alpha = 0.45f),
                    onClick = onNextClick
                )

                NowPlayingIconButton(
                    size = 44.dp,
                    iconSize = 20.dp,
                    icon = if (playback.repeatMode == RepeatModeOption.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    },
                    contentDescription = stringResource(R.string.action_repeat),
                    isSelected = playback.repeatMode != RepeatModeOption.OFF,
                    tint = if (playback.repeatMode != RepeatModeOption.OFF) {
                        ElectricCyanGlow
                    } else {
                        Color.White
                    },
                    onClick = {
                        val nextMode = nextRepeatModeOption(playback.repeatMode)
                        onCycleRepeatMode()
                        emitFeedback(
                            icon = if (nextMode == RepeatModeOption.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            label = repeatFeedbackLabel(nextMode),
                            isAccent = nextMode != RepeatModeOption.OFF
                        )
                    }
                )
            }
                }

                // Transparent tap-outside dismiss scrim strictly inside the middle region (above bottom buttons).
                androidx.compose.animation.AnimatedVisibility(
                    visible = showSpeedPanel,
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(140)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { showSpeedPanel = false }
                            )
                    )
                }

                // Floating compact Speed Control card anchored cleanly 12.dp above the bottom action row.
                androidx.compose.animation.AnimatedVisibility(
                    visible = showSpeedPanel,
                    enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { it / 2 }),
                    exit = fadeOut(tween(140)) + slideOutVertically(targetOffsetY = { it / 2 }),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                ) {
                    CompactSpeedControlOverlay(
                        playbackSpeed = playback.playbackSpeed,
                        onSpeedChanged = onSpeedChanged
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Mode indicator pills (Repeat | Add to Playlist | Song Disc Image | Trim | Speed).
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CrystalGlassSurface(
                    shape = RoundedCornerShape(50),
                    isSelected = playback.repeatMode != RepeatModeOption.OFF,
                    elevationLevel = 0.06f,
                    enableFrost = false,
                    contentAlignment = Alignment.Center,
                    onClick = {
                        val nextMode = nextRepeatModeOption(playback.repeatMode)
                        onCycleRepeatMode()
                        emitFeedback(
                            icon = if (nextMode == RepeatModeOption.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            label = repeatFeedbackLabel(nextMode),
                            isAccent = nextMode != RepeatModeOption.OFF
                        )
                    },
                    pressedScale = 1.07f,
                    selectedScale = 1.04f
                ) {
                    Text(
                        text = "Repeat: ${playback.repeatMode.label}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }

                NowPlayingIconButton(
                    size = 38.dp,
                    iconSize = 19.dp,
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    contentDescription = stringResource(R.string.action_add_to_playlist),
                    enabled = playback.hasTrack,
                    tint = if (playback.hasTrack) ElectricCyanGlow else SlateLight.copy(alpha = 0.40f),
                    onClick = onAddToPlaylistClick
                )

                NowPlayingIconButton(
                    size = 38.dp,
                    iconSize = 18.dp,
                    icon = Icons.Rounded.Wallpaper,
                    contentDescription = stringResource(R.string.action_set_song_background),
                    isSelected = hasCustomBackground,
                    enabled = playback.hasTrack,
                    tint = when {
                        !playback.hasTrack -> SlateLight.copy(alpha = 0.40f)
                        hasCustomBackground -> ElectricCyanGlow
                        else -> Color.White
                    },
                    onClick = onOpenSongBackgroundSheet
                )

                NowPlayingIconButton(
                    size = 38.dp,
                    iconSize = 18.dp,
                    icon = Icons.Rounded.ContentCut,
                    contentDescription = stringResource(R.string.action_trim_audio),
                    enabled = playback.hasTrack,
                    tint = if (playback.hasTrack) ElectricCyanGlow else SlateLight.copy(alpha = 0.40f),
                    onClick = onTrimClick
                )

                CrystalGlassSurface(
                    shape = RoundedCornerShape(50),
                    isSelected = showSpeedPanel || abs(playback.playbackSpeed - 1.0f) > 0.01f,
                    elevationLevel = 0.06f,
                    enableFrost = false,
                    contentAlignment = Alignment.Center,
                    onClick = { showSpeedPanel = !showSpeedPanel },
                    pressedScale = 1.07f,
                    selectedScale = 1.04f
                ) {
                    Text(
                        text = "Speed: $speedLabel",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Sleek floating auto-dismissing feedback toast pill for Shuffle & Repeat changes.
        AnimatedVisibility(
            visible = feedbackToast != null,
            enter = fadeIn(tween(140)) + scaleIn(tween(160), initialScale = 0.90f),
            exit = fadeOut(tween(220)) + scaleOut(tween(220), targetScale = 0.92f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 60.dp)
        ) {
            feedbackToast?.let { toast ->
                CrystalGlassSurface(
                    shape = RoundedCornerShape(50),
                    isSelected = toast.isAccent,
                    elevationLevel = 0.42f,
                    tintColor = Color(0xFF060E22),
                    minTintAlpha = 0.54f,
                    enableFrost = true,
                    enableHardwareBlur = true,
                    useRootAlignment = true,
                    maxBlurRadiusDp = 22.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = toast.icon,
                            contentDescription = null,
                            tint = if (toast.isAccent) ElectricCyanGlow else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = toast.label,
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Real-time colorful 26-bar spectrum visualizer driven directly by ExoPlayer PCM FFT magnitudes.
 * Transparent background so the user's wallpaper glows behind the neon bars & falling peak caps.
 */
@Composable
private fun ColorfulSpectrumVisualizer(
    isPlaying: Boolean,
    stageSize: Dp
) {
    DisposableEffect(Unit) {
        AudioVisualizerBus.registerConsumer()
        onDispose { AudioVisualizerBus.unregisterConsumer() }
    }

    val barCount = AudioVisualizerBus.BAR_COUNT
    val latestTargets = remember { FloatArray(barCount) }
    val displayLevels = remember { FloatArray(barCount) }
    val peakLevels = remember { FloatArray(barCount) }
    val barColors = remember {
        Array(barCount) { index ->
            sampleSpectrumColor(index.toFloat() / (barCount - 1).coerceAtLeast(1))
        }
    }

    // Updated inside a frame loop; Canvas reads frameVersion strictly in the draw phase (zero recomposition).
    var frameVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        AudioVisualizerBus.spectrum.collect { incoming ->
            val len = minOf(incoming.size, barCount)
            for (i in 0 until len) {
                latestTargets[i] = incoming[i]
            }
        }
    }

    LaunchedEffect(isPlaying) {
        var lastNanos = withFrameNanos { it }
        while (isActive) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.06f)
            lastNanos = nowNanos

            val decayRate = if (isPlaying) 1.65f else 2.4f
            val peakGravity = 0.72f

            for (i in 0 until barCount) {
                val target = if (isPlaying) latestTargets[i] else 0f
                val curr = displayLevels[i]
                val next = if (target > curr) {
                    (curr + (target - curr) * (dt * 24f).coerceIn(0.25f, 0.85f)).coerceIn(0f, 1f)
                } else {
                    (curr - decayRate * dt).coerceAtLeast(target).coerceAtLeast(0f)
                }
                displayLevels[i] = next

                val currPeak = peakLevels[i]
                peakLevels[i] = if (next >= currPeak) {
                    next
                } else {
                    (currPeak - peakGravity * dt).coerceAtLeast(next).coerceAtLeast(0f)
                }
            }
            frameVersion += 1
        }
    }

    Box(
        modifier = Modifier.size(stageSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 20.dp)
        ) {
            // Read frameVersion inside DrawScope so only drawing invalidates each frame.
            @Suppress("UNUSED_EXPRESSION")
            frameVersion

            val width = size.width
            val height = size.height
            val centerY = height * 0.56f
            val slotW = width / barCount
            val barW = (slotW * 0.62f).coerceAtLeast(4.dp.toPx())
            val maxBarHeight = height * 0.78f
            val minRestingHeight = 4.dp.toPx()
            val peakHeight = 3.dp.toPx()
            val peakGap = 4.dp.toPx()
            val corner = CornerRadius(barW * 0.5f, barW * 0.5f)
            val baselineY = (centerY + maxBarHeight * 0.36f).coerceAtMost(height - 6.dp.toPx())

            for (i in 0 until barCount) {
                val level = displayLevels[i].coerceIn(0f, 1f)
                val peak = peakLevels[i].coerceIn(0f, 1f)
                val x = i * slotW + (slotW - barW) * 0.5f
                val barColor = barColors[i]

                val barH = (minRestingHeight + level * (maxBarHeight - minRestingHeight))
                    .coerceAtMost(baselineY - 8.dp.toPx())
                val topY = baselineY - barH

                // Two lightweight soft translucent halo passes using the bar's own color (restrained subtle glow).
                val outerPadX = 1.75.dp.toPx()
                val outerPadY = 1.75.dp.toPx()
                drawRoundRect(
                    color = barColor.copy(alpha = 0.12f),
                    topLeft = Offset(x - outerPadX, topY - outerPadY),
                    size = Size(barW + outerPadX * 2f, barH + outerPadY * 2f),
                    cornerRadius = CornerRadius((barW + outerPadX * 2f) * 0.5f, (barW + outerPadX * 2f) * 0.5f)
                )

                val innerPadX = 0.75.dp.toPx()
                val innerPadY = 0.75.dp.toPx()
                drawRoundRect(
                    color = barColor.copy(alpha = 0.22f),
                    topLeft = Offset(x - innerPadX, topY - innerPadY),
                    size = Size(barW + innerPadX * 2f, barH + innerPadY * 2f),
                    cornerRadius = CornerRadius((barW + innerPadX * 2f) * 0.5f, (barW + innerPadX * 2f) * 0.5f)
                )

                // Crisp rounded vertical spectrum bar.
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lerp(barColor, Color.White, 0.35f),
                            barColor,
                            barColor.copy(alpha = 0.78f)
                        ),
                        startY = topY,
                        endY = baselineY
                    ),
                    topLeft = Offset(x, topY),
                    size = Size(barW, barH),
                    cornerRadius = corner
                )

                // Faint subtle halo + tiny floating white/neon peak cap drifting gently downward with gravity.
                if (peak > 0.04f) {
                    val peakBarH = (minRestingHeight + peak * (maxBarHeight - minRestingHeight))
                        .coerceAtMost(baselineY - 8.dp.toPx())
                    val peakY = (baselineY - peakBarH - peakGap - peakHeight).coerceAtLeast(0f)
                    val peakHaloPad = 1.4.dp.toPx()
                    drawRoundRect(
                        color = barColor.copy(alpha = 0.26f),
                        topLeft = Offset(x - peakHaloPad, peakY - peakHaloPad),
                        size = Size(barW + peakHaloPad * 2f, peakHeight + peakHaloPad * 2f),
                        cornerRadius = CornerRadius((peakHeight + peakHaloPad * 2f) * 0.5f, (peakHeight + peakHaloPad * 2f) * 0.5f)
                    )
                    drawRoundRect(
                        color = lerp(barColor, Color.White, 0.72f).copy(alpha = 0.94f),
                        topLeft = Offset(x, peakY),
                        size = Size(barW, peakHeight),
                        cornerRadius = CornerRadius(peakHeight * 0.5f, peakHeight * 0.5f)
                    )
                }
            }
        }
    }
}

private fun sampleSpectrumColor(fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    val scaled = t * (VisualizerSpectrumStops.size - 1)
    val lowIdx = scaled.toInt().coerceIn(0, VisualizerSpectrumStops.lastIndex)
    val highIdx = (lowIdx + 1).coerceAtMost(VisualizerSpectrumStops.lastIndex)
    val localT = scaled - lowIdx
    return lerp(VisualizerSpectrumStops[lowIdx], VisualizerSpectrumStops[highIdx], localT)
}

/**
 * Compact floating Speed Control glass overlay with all 6 presets strictly on ONE single horizontal row.
 */
@Composable
private fun CompactSpeedControlOverlay(
    playbackSpeed: Float,
    onSpeedChanged: (Float) -> Unit
) {
    val isModified = abs(playbackSpeed - 1.0f) > 0.01f

    CrystalGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        isSelected = true,
        elevationLevel = 0.42f,
        tintColor = Color(0xFF060E22),
        minTintAlpha = 0.56f,
        enableFrost = true,
        enableHardwareBlur = true,
        useRootAlignment = true,
        maxBlurRadiusDp = 24.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Single slim header row: title + live readout pill + Reset (only when != 1.0x).
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Playback Speed",
                    color = ElectricCyanGlow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isModified) {
                        Box(
                            modifier = Modifier
                                .crystalGlassInteractive(
                                    shape = RoundedCornerShape(50),
                                    pressedScale = 1.08f,
                                    onClick = { onSpeedChanged(1.0f) }
                                )
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(0.75.dp, DefaultGlassBorderBrush, RoundedCornerShape(50))
                                .padding(horizontal = 7.dp, vertical = 1.5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Reset",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ElectricCyanGlow.copy(alpha = 0.18f))
                            .border(0.75.dp, SelectedGlassBorderBrush, RoundedCornerShape(50))
                            .padding(horizontal = 7.dp, vertical = 1.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatSpeedDetailed(playbackSpeed),
                            color = ElectricCyanGlow,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Strictly ONE horizontal row holding all 7 symmetric presets (0.25x | 0.5x | 0.75x | 1x | 1.25x | 1.5x | 2x).
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PLAYBACK_SPEED_PRESETS.forEach { preset ->
                    val isPresetActive = abs(playbackSpeed - preset) < 0.02f
                    CrystalGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp),
                        shape = RoundedCornerShape(8.dp),
                        isSelected = isPresetActive,
                        elevationLevel = if (isPresetActive) 0.22f else 0.02f,
                        enableFrost = false,
                        contentAlignment = Alignment.Center,
                        onClick = { onSpeedChanged(preset) },
                        pressedScale = 1.07f,
                        selectedScale = 1.04f
                    ) {
                        Text(
                            text = formatSpeedShort(preset),
                            color = if (isPresetActive) Color.White else SlateLight,
                            fontSize = 10.sp,
                            fontWeight = if (isPresetActive) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Piecewise linear slim speed slider placing 1.0x strictly at 50% middle with a crisp center tick.
            SlimGlassSlider(
                valueFraction = speedToFraction(playbackSpeed.coerceIn(0.25f, 2.0f)),
                onValueChangeFraction = { fraction ->
                    val raw = fractionToSpeed(fraction)
                    val stepped = (Math.round(raw * 20f) / 20f).coerceIn(0.25f, 2.0f)
                    onSpeedChanged(stepped)
                },
                touchHeight = 24.dp,
                trackHeight = 4.dp,
                showCenterTick = true
            )
        }
    }
}

/**
 * Piecewise linear mapping putting 1.0x strictly at slider center (0.5f):
 * - 0.0f..0.5f <-> 0.25x..1.0x
 * - 0.5f..1.0f <-> 1.0x..2.0x
 */
private fun speedToFraction(speed: Float): Float {
    val clamped = speed.coerceIn(0.25f, 2.0f)
    return if (clamped <= 1.0f) {
        ((clamped - 0.25f) / 0.75f) * 0.5f
    } else {
        0.5f + ((clamped - 1.0f) / 1.0f) * 0.5f
    }
}

private fun fractionToSpeed(fraction: Float): Float {
    val clamped = fraction.coerceIn(0f, 1f)
    return if (clamped <= 0.5f) {
        0.25f + (clamped / 0.5f) * 0.75f
    } else {
        1.0f + ((clamped - 0.5f) / 0.5f) * 1.0f
    }
}

/**
 * Reusable sleek Liquid Glass slim slider used for both Playback Speed and Song Seekbar.
 */
@Composable
private fun SlimGlassSlider(
    valueFraction: Float,
    onValueChangeFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    touchHeight: Dp = 34.dp,
    trackHeight: Dp = 4.5.dp,
    showCenterTick: Boolean = false
) {
    var widthPx by remember { mutableIntStateOf(1) }
    var isDragging by remember { mutableStateOf(false) }
    val latestOnChange by rememberUpdatedState(onValueChangeFraction)
    val latestOnFinish by rememberUpdatedState(onValueChangeFinished)
    val clampedFraction = valueFraction.coerceIn(0f, 1f)

    val thumbDiameter by animateDpAsState(
        targetValue = if (isDragging) 17.dp else 14.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "slimSliderThumbSize"
    )

    val thumbPadPx = with(LocalDensity.current) { 7.dp.toPx() }
    fun fractionForX(x: Float): Float {
        val w = widthPx.toFloat().coerceAtLeast(1f)
        return if (w <= thumbPadPx * 2f) {
            (x / w).coerceIn(0f, 1f)
        } else {
            ((x - thumbPadPx) / (w - thumbPadPx * 2f)).coerceIn(0f, 1f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(touchHeight)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val f = fractionForX(offset.x)
                    latestOnChange(f)
                    latestOnFinish?.invoke()
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        latestOnChange(fractionForX(offset.x))
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        latestOnChange(fractionForX(change.position.x))
                    },
                    onDragEnd = {
                        isDragging = false
                        latestOnFinish?.invoke()
                    },
                    onDragCancel = {
                        isDragging = false
                        latestOnFinish?.invoke()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackH = trackHeight.toPx()
            val trackY = (size.height - trackH) * 0.5f
            val baseThumbR = 7.dp.toPx()
            val thumbR = thumbDiameter.toPx() * 0.5f
            val haloR = if (isDragging) thumbR + 5.dp.toPx() else thumbR + 3.dp.toPx()
            val usableW = (size.width - baseThumbR * 2f).coerceAtLeast(1f)
            val thumbX = baseThumbR + usableW * clampedFraction
            val corner = CornerRadius(trackH * 0.5f, trackH * 0.5f)

            // Translucent glass inactive track.
            drawRoundRect(
                color = Color.White.copy(alpha = if (enabled) 0.22f else 0.12f),
                topLeft = Offset(baseThumbR, trackY),
                size = Size(usableW, trackH),
                cornerRadius = corner
            )

            // Subtle center tick mark (50% = 1.0x on speed slider).
            if (showCenterTick) {
                val centerTickX = baseThumbR + usableW * 0.5f
                val tickH = trackH + 5.dp.toPx()
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.65f),
                    topLeft = Offset(centerTickX - 1.dp.toPx(), (size.height - tickH) * 0.5f),
                    size = Size(2.dp.toPx(), tickH),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                )
            }

            // Bright cyan active progress fill.
            val activeW = (thumbX - baseThumbR).coerceAtLeast(0f)
            if (activeW > 0f && enabled) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(IceBlue, ElectricCyan, ElectricCyanGlow),
                        startX = baseThumbR,
                        endX = thumbX
                    ),
                    topLeft = Offset(baseThumbR, trackY),
                    size = Size(activeW, trackH),
                    cornerRadius = corner
                )
            }

            // Compact glowing circular thumb.
            val center = Offset(thumbX, size.height * 0.5f)
            if (enabled) {
                drawCircle(
                    color = ElectricCyanGlow.copy(alpha = if (isDragging) 0.42f else 0.28f),
                    radius = haloR,
                    center = center
                )
                drawCircle(
                    color = Color.White,
                    radius = thumbR,
                    center = center
                )
                drawCircle(
                    color = ElectricCyanGlow.copy(alpha = 0.85f),
                    radius = thumbR,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            } else {
                drawCircle(
                    color = SlateLight.copy(alpha = 0.45f),
                    radius = thumbR * 0.85f,
                    center = center
                )
            }
        }
    }
}

/**
 * Circular Shuffle button with unmistakable glowing cyan active state and indicator dot.
 */
@Composable
private fun ShuffleCrystalButton(
    isEnabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .crystalGlassInteractive(
                isSelected = isEnabled,
                shape = CircleShape,
                pressedScale = 1.09f,
                selectedScale = 1.07f,
                onClick = onClick
            )
            .clip(CircleShape)
            .background(
                if (isEnabled) ElectricCyan.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f)
            )
            .border(
                width = if (isEnabled) 1.6.dp else 0.85.dp,
                brush = if (isEnabled) ShuffleActiveBorderBrush else DefaultGlassBorderBrush,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Shuffle,
            contentDescription = stringResource(R.string.action_shuffle),
            tint = if (isEnabled) ElectricCyanGlow else Color.White,
            modifier = Modifier.size(20.dp)
        )
        if (isEnabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .size(4.5.dp)
                    .clip(CircleShape)
                    .background(ElectricCyanGlow)
            )
        }
    }
}

/**
 * Circular spinning CD/vinyl disc with draw-phase rotation and pause-in-place angle preservation.
 * Priority: 1. Song custom image -> 2. Embedded album art -> 3. Dark-blue glass disc with music note.
 */
@Composable
private fun SpinningCdDisc(
    trackId: Long?,
    albumArtUri: Uri?,
    customImagePath: String?,
    customImageVersion: Long,
    contentDescription: String,
    isPlaying: Boolean,
    discSize: Dp
) {
    val context = LocalContext.current
    var rotationAngle by remember(trackId) { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, trackId) {
        if (isPlaying) {
            var lastFrameNanos = withFrameNanos { it }
            while (isActive) {
                val frameNanos = withFrameNanos { it }
                val deltaSeconds = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                lastFrameNanos = frameNanos
                rotationAngle = (rotationAngle + deltaSeconds * CD_DEGREES_PER_SECOND) % 360f
            }
        }
    }

    val validCustomFile = remember(customImagePath, customImageVersion) {
        customImagePath?.takeIf { it.isNotBlank() }?.let { path ->
            File(path).takeIf { it.exists() }
        }
    }
    val modelData: Any? = validCustomFile ?: albumArtUri
    val imageRequest = remember(context, modelData, customImageVersion) {
        if (modelData == null) {
            null
        } else {
            ImageRequest.Builder(context)
                .data(modelData)
                .apply {
                    if (validCustomFile != null) {
                        memoryCacheKey("${validCustomFile.absolutePath}|$customImageVersion")
                    }
                    size(720)
                    memoryCachePolicy(CachePolicy.ENABLED)
                    diskCachePolicy(CachePolicy.ENABLED)
                    crossfade(true)
                }
                .build()
        }
    }

    // Outer luminous glass halo rim (stays static while the disc rotates inside).
    Box(
        modifier = Modifier
            .size(discSize + 14.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.045f))
            .border(
                width = 1.6.dp,
                brush = if (isPlaying) DiscOuterRimBrush else DefaultGlassBorderBrush,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        // Rotating CD surface — rotationZ read strictly in the draw/layer phase (zero recomposition).
        Box(
            modifier = Modifier
                .size(discSize)
                .graphicsLayer {
                    rotationZ = rotationAngle
                    clip = false
                }
                .clip(CircleShape)
                .background(DiscFallbackBrush)
                .border(1.1.dp, SelectedGlassBorderBrush, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // Fallback dark-blue glass music note icon (spins smoothly when no cover image is present).
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = ElectricCyanGlow,
                modifier = Modifier.size(84.dp)
            )

            if (imageRequest != null) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Subtle rotating CD gloss reflection & concentric vinyl/CD groove rings.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension * 0.5f
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                drawCircle(brush = DiscGlossSheenBrush, radius = radius, center = center)
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = radius * 0.90f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = radius * 0.72f,
                    center = center,
                    style = Stroke(width = 0.85.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = radius * 0.52f,
                    center = center,
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }

            // Translucent crystal center spindle ring & dark aperture detail (only over cover art so the fallback note stays clear).
            if (imageRequest != null) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(MidnightDeepest.copy(alpha = 0.86f))
                            .border(0.9.dp, ElectricCyanGlow.copy(alpha = 0.60f), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingSeekBar(
    positionFlow: StateFlow<PlaybackPosition>,
    fallbackDurationMs: Long,
    onSeekTo: (Long) -> Unit
) {
    val position by positionFlow.collectAsStateWithLifecycle()
    var dragFraction by remember { mutableStateOf<Float?>(null) }

    val durationMs = position.durationMs.takeIf { it > 0L } ?: fallbackDurationMs.coerceAtLeast(0L)
    val activeFraction = dragFraction ?: if (durationMs > 0L) {
        (position.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayPositionMs = (durationMs * activeFraction).toLong().coerceIn(0L, durationMs)
    val remainingMs = (durationMs - displayPositionMs).coerceAtLeast(0L)

    Column(modifier = Modifier.fillMaxWidth()) {
        SlimGlassSlider(
            valueFraction = activeFraction,
            onValueChangeFraction = { fraction ->
                dragFraction = fraction.coerceIn(0f, 1f)
            },
            onValueChangeFinished = {
                dragFraction?.let { fraction ->
                    onSeekTo((durationMs * fraction).toLong())
                }
                dragFraction = null
            },
            enabled = durationMs > 0L,
            touchHeight = 34.dp,
            trackHeight = 4.5.dp,
            showCenterTick = false
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDuration(displayPositionMs),
                style = TextStyle(
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = PureWhiteTextShadow
                )
            )
            Text(
                text = "-${formatDuration(remainingMs)}",
                style = TextStyle(
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = PureWhiteTextShadow
                )
            )
        }
    }
}

@Composable
private fun NowPlayingIconButton(
    size: Dp,
    iconSize: Dp,
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isSelected: Boolean = false
) {
    CrystalGlassSurface(
        modifier = Modifier.size(size),
        shape = CircleShape,
        isSelected = isSelected,
        elevationLevel = if (isSelected) 0.14f else 0.05f,
        enableFrost = false,
        enableHardwareBlur = false,
        useRootAlignment = false,
        contentAlignment = Alignment.Center,
        enabled = enabled,
        onClick = onClick,
        pressedScale = 1.09f,
        selectedScale = 1.07f
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

private fun nextRepeatModeOption(current: RepeatModeOption): RepeatModeOption = when (current) {
    RepeatModeOption.OFF -> RepeatModeOption.ALL
    RepeatModeOption.ALL -> RepeatModeOption.ONE
    RepeatModeOption.ONE -> RepeatModeOption.OFF
}

private fun repeatFeedbackLabel(mode: RepeatModeOption): String = when (mode) {
    RepeatModeOption.OFF -> "Repeat: Off"
    RepeatModeOption.ALL -> "Repeat: All Songs"
    RepeatModeOption.ONE -> "Repeat: Current Song"
}

private fun formatSpeedShort(speed: Float): String {
    return if (abs(speed - speed.toInt()) < 0.01f) {
        "${speed.toInt()}x"
    } else if (abs((speed * 10f) - (speed * 10f).toInt()) < 0.05f) {
        String.format(Locale.US, "%.1fx", speed)
    } else {
        String.format(Locale.US, "%.2fx", speed)
    }
}

private fun formatSpeedDetailed(speed: Float): String {
    return String.format(Locale.US, "%.2fx", speed)
}

@Composable
private fun ActiveSleepTimerBadge(
    onClick: () -> Unit
) {
    val sleepState by SleepTimerBus.state.collectAsStateWithLifecycle()
    AnimatedVisibility(
        visible = sleepState.isActive,
        enter = fadeIn(tween(160)) + scaleIn(tween(160), initialScale = 0.85f),
        exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.85f)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .crystalGlassInteractive(
                    shape = RoundedCornerShape(50),
                    pressedScale = 1.08f,
                    onClick = onClick
                )
                .clip(RoundedCornerShape(50))
                .background(ElectricCyan.copy(alpha = 0.18f))
                .border(0.85.dp, SelectedGlassBorderBrush, RoundedCornerShape(50))
                .padding(horizontal = 9.dp, vertical = 2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = "Sleep timer active",
                    tint = ElectricCyanGlow,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = sleepState.formatRemainingCompact(),
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = PureWhiteTextShadow
                    )
                )
            }
        }
    }
}
