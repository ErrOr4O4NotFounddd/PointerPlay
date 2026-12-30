package com.pointerplay.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pointerplay.music.R
import com.pointerplay.music.data.model.PLAYBACK_SPEED_PRESETS
import com.pointerplay.music.data.model.PlaybackUiState
import com.pointerplay.music.data.model.RepeatModeOption
import com.pointerplay.music.ui.components.AlbumArtThumbnail
import com.pointerplay.music.ui.components.CrystalGlassSurface
import com.pointerplay.music.ui.components.DefaultGlassBorderBrush
import com.pointerplay.music.ui.components.SelectedGlassBorderBrush
import com.pointerplay.music.ui.components.crystalGlassInteractive
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.IceBlue
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.ui.util.formatDuration
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NowPlayingScreen(
    playback: PlaybackUiState,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onSpeedChanged: (Float) -> Unit,
    onAddToPlaylistClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val track = playback.currentTrack
    val durationMs = playback.durationMs.coerceAtLeast(0L)

    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var showSpeedPanel by remember { mutableStateOf(false) }

    val activeFraction = dragFraction ?: playback.progressFraction
    val displayPositionMs = (durationMs * activeFraction).toLong().coerceIn(0L, durationMs)
    val remainingMs = (durationMs - displayPositionMs).coerceAtLeast(0L)
    val queueLabel = if (playback.queueSize > 0 && playback.queueIndex >= 0) {
        "#${playback.queueIndex + 1}/${playback.queueSize}"
    } else {
        "#0/0"
    }
    val speedLabel = formatSpeedShort(playback.playbackSpeed)

    // Subtle atmospheric scrim keeping the Midnight Liquid Glass backdrop alive behind the sheet.
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MidnightDeepest.copy(alpha = 0.28f),
                        MidnightDeepest.copy(alpha = 0.42f),
                        MidnightDeepest.copy(alpha = 0.62f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 18.dp,
                    end = 18.dp,
                    top = 8.dp,
                    bottom = navBarBottom + 24.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: dismiss button, title, and speed toggle button.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CrystalGlassSurface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    elevationLevel = 0.18f,
                    enableFrost = true,
                    enableHardwareBlur = true,
                    useRootAlignment = true,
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
                            tint = CrispWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.now_playing_title).uppercase(Locale.getDefault()),
                        color = ElectricCyanGlow.copy(alpha = 0.90f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = queueLabel,
                        color = SlateLight.copy(alpha = 0.80f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                CrystalGlassSurface(
                    modifier = Modifier.height(40.dp),
                    shape = RoundedCornerShape(50),
                    isSelected = showSpeedPanel || abs(playback.playbackSpeed - 1.0f) > 0.01f,
                    elevationLevel = 0.18f,
                    enableFrost = true,
                    enableHardwareBlur = false,
                    useRootAlignment = true,
                    contentAlignment = Alignment.Center,
                    onClick = { showSpeedPanel = !showSpeedPanel },
                    pressedScale = 1.08f,
                    selectedScale = 1.05f
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = stringResource(R.string.action_speed),
                            tint = if (showSpeedPanel || abs(playback.playbackSpeed - 1.0f) > 0.01f) {
                                ElectricCyanGlow
                            } else {
                                CrispWhite
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = speedLabel,
                            color = CrispWhite,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Large luminous glass-framed album artwork.
            CrystalGlassSurface(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .widthIn(max = 310.dp)
                    .aspectRatio(1f),
                shape = RoundedCornerShape(28.dp),
                isSelected = playback.isPlaying,
                elevationLevel = 0.14f,
                customBorderBrush = SelectedGlassBorderBrush,
                borderWidth = 1.35.dp,
                enableFrost = true,
                enableHardwareBlur = true,
                useRootAlignment = true,
                maxBlurRadiusDp = 24.dp,
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AlbumArtThumbnail(
                        albumArtUri = track?.albumArtUri,
                        contentDescription = track?.album,
                        size = null,
                        cornerRadius = 22.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Track metadata card.
            CrystalGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevationLevel = 0.14f,
                tintColor = Color(0xFF060E22),
                minTintAlpha = 0.34f,
                enableFrost = true,
                enableHardwareBlur = true,
                useRootAlignment = true,
                maxBlurRadiusDp = 22.dp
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
                        color = CrispWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = track?.artist ?: "Select a song from your library",
                        color = ElectricCyanGlow,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = track?.album ?: "PointerPlay Offline",
                            color = SlateLight.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(ElectricCyanGlow.copy(alpha = 0.16f))
                                .border(0.75.dp, ElectricCyanGlow.copy(alpha = 0.48f), RoundedCornerShape(7.dp))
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

            // Interactive seek bar with live elapsed & remaining timestamps.
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = activeFraction,
                    onValueChange = { fraction ->
                        dragFraction = fraction.coerceIn(0f, 1f)
                    },
                    onValueChangeFinished = {
                        dragFraction?.let { fraction ->
                            onSeekTo((durationMs * fraction).toLong())
                        }
                        dragFraction = null
                    },
                    enabled = durationMs > 0L,
                    colors = SliderDefaults.colors(
                        thumbColor = CrispWhite,
                        activeTrackColor = ElectricCyanGlow,
                        inactiveTrackColor = Color.White.copy(alpha = 0.18f),
                        disabledThumbColor = SlateLight.copy(alpha = 0.5f),
                        disabledActiveTrackColor = SlateLight.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(displayPositionMs),
                        color = CrispWhite.copy(alpha = 0.90f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "-${formatDuration(remainingMs)}",
                        color = SlateLight.copy(alpha = 0.78f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Core playback controls row (Shuffle | Prev | Play/Pause | Next | Repeat).
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                NowPlayingIconButton(
                    size = 44.dp,
                    iconSize = 20.dp,
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = stringResource(R.string.action_shuffle),
                    isSelected = playback.shuffleEnabled,
                    tint = if (playback.shuffleEnabled) ElectricCyanGlow else CrispWhite,
                    onClick = onToggleShuffle
                )

                NowPlayingIconButton(
                    size = 54.dp,
                    iconSize = 28.dp,
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.action_previous),
                    enabled = playback.hasTrack,
                    tint = if (playback.hasTrack) CrispWhite else SlateLight.copy(alpha = 0.45f),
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
                    tint = if (playback.hasTrack) CrispWhite else SlateLight.copy(alpha = 0.45f),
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
                        CrispWhite
                    },
                    onClick = onCycleRepeatMode
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Mode indicator pills (Repeat | Add to Playlist | Speed quick toggles).
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CrystalGlassSurface(
                    shape = RoundedCornerShape(50),
                    isSelected = playback.repeatMode != RepeatModeOption.OFF,
                    elevationLevel = 0.14f,
                    enableFrost = false,
                    contentAlignment = Alignment.Center,
                    onClick = onCycleRepeatMode,
                    pressedScale = 1.07f,
                    selectedScale = 1.04f
                ) {
                    Text(
                        text = "Repeat: ${playback.repeatMode.label}",
                        color = if (playback.repeatMode != RepeatModeOption.OFF) {
                            CrispWhite
                        } else {
                            SlateLight.copy(alpha = 0.85f)
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }

                NowPlayingIconButton(
                    size = 40.dp,
                    iconSize = 20.dp,
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    contentDescription = stringResource(R.string.action_add_to_playlist),
                    enabled = playback.hasTrack,
                    tint = if (playback.hasTrack) ElectricCyanGlow else SlateLight.copy(alpha = 0.40f),
                    onClick = onAddToPlaylistClick
                )

                CrystalGlassSurface(
                    shape = RoundedCornerShape(50),
                    isSelected = showSpeedPanel || abs(playback.playbackSpeed - 1.0f) > 0.01f,
                    elevationLevel = 0.14f,
                    enableFrost = false,
                    contentAlignment = Alignment.Center,
                    onClick = { showSpeedPanel = !showSpeedPanel },
                    pressedScale = 1.07f,
                    selectedScale = 1.04f
                ) {
                    Text(
                        text = "Speed: $speedLabel",
                        color = if (showSpeedPanel || abs(playback.playbackSpeed - 1.0f) > 0.01f) {
                            CrispWhite
                        } else {
                            SlateLight.copy(alpha = 0.85f)
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            // Expandable glass Speed control panel (presets + smooth pitch-preserving slider).
            AnimatedVisibility(
                visible = showSpeedPanel,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                CrystalGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    shape = RoundedCornerShape(22.dp),
                    isSelected = true,
                    elevationLevel = 0.24f,
                    tintColor = Color(0xFF060E22),
                    minTintAlpha = 0.48f,
                    enableFrost = true,
                    enableHardwareBlur = true,
                    useRootAlignment = true,
                    maxBlurRadiusDp = 22.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PLAYBACK SPEED (PITCH PRESERVED)",
                                color = ElectricCyanGlow,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .border(0.75.dp, DefaultGlassBorderBrush, RoundedCornerShape(50))
                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = formatSpeedDetailed(playback.playbackSpeed),
                                    color = ElectricCyanGlow,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PLAYBACK_SPEED_PRESETS.forEach { preset ->
                                val isPresetActive = abs(playback.playbackSpeed - preset) < 0.02f
                                CrystalGlassSurface(
                                    shape = RoundedCornerShape(50),
                                    isSelected = isPresetActive,
                                    elevationLevel = if (isPresetActive) 0.20f else 0.0f,
                                    enableFrost = false,
                                    contentAlignment = Alignment.Center,
                                    onClick = { onSpeedChanged(preset) },
                                    pressedScale = 1.08f,
                                    selectedScale = 1.07f
                                ) {
                                    Text(
                                        text = formatSpeedShort(preset),
                                        color = if (isPresetActive) CrispWhite else SlateLight,
                                        fontSize = 12.sp,
                                        fontWeight = if (isPresetActive) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        Slider(
                            value = playback.playbackSpeed.coerceIn(0.5f, 2.0f),
                            onValueChange = { raw ->
                                // Round softly to 0.05x increments for clean user control.
                                val stepped = ((raw * 20f).toInt() / 20f).coerceIn(0.5f, 2.0f)
                                onSpeedChanged(stepped)
                            },
                            valueRange = 0.5f..2.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = CrispWhite,
                                activeTrackColor = ElectricCyanGlow,
                                inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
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
        elevationLevel = if (isSelected) 0.22f else 0.14f,
        enableFrost = true,
        enableHardwareBlur = false,
        useRootAlignment = true,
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
