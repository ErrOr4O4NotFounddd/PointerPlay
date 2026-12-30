package com.pointerplay.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pointerplay.music.R
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.data.model.PlaybackPosition
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.IceBlue
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.SlateLight
import kotlinx.coroutines.flow.StateFlow

private val MiniPlayerGlassTint = Color(0xFF060E22)
private val MiniProgressBrush = Brush.horizontalGradient(
    listOf(IceBlue, ElectricCyan, ElectricCyanGlow)
)

@Composable
fun FloatingMiniPlayer(
    currentTrack: AudioTrack?,
    nextTrack: AudioTrack?,
    isPlaying: Boolean,
    positionFlow: StateFlow<PlaybackPosition>,
    queueIndex: Int,
    queueSize: Int,
    canStartPlayback: Boolean,
    customImagePath: String? = null,
    customImageVersion: Long = 0L,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onBarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasTrack = currentTrack != null
    val playEnabled = hasTrack || canStartPlayback
    val queueLabel = if (queueSize > 0 && queueIndex >= 0) {
        "#${queueIndex + 1}/$queueSize"
    } else {
        "#0/0"
    }

    CrystalGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        isSelected = hasTrack,
        elevationLevel = 0.34f,
        tintColor = MiniPlayerGlassTint,
        minTintAlpha = 0.68f,
        customBorderBrush = SelectedGlassBorderBrush,
        borderWidth = 1.25.dp,
        enableFrost = true,
        enableHardwareBlur = true,
        useRootAlignment = true,
        maxBlurRadiusDp = 26.dp,
        contentAlignment = Alignment.Center,
        enabled = hasTrack,
        onClick = onBarClick,
        pressedScale = 1.02f,
        selectedScale = 1.0f
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 9.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Uses per-song custom image if set; otherwise falls back to album art or transparent note icon.
                AlbumArtThumbnail(
                    albumArtUri = currentTrack?.albumArtUri,
                    contentDescription = currentTrack?.album,
                    size = 46.dp,
                    cornerRadius = 13.dp,
                    customImagePath = customImagePath,
                    customImageVersion = customImageVersion,
                    decodeSizePx = 96,
                    enableCrossfade = false
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = currentTrack?.title ?: "Tap a song to play",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = currentTrack?.artist ?: "PointerPlay Offline",
                            color = SlateLight.copy(alpha = 0.90f),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(ElectricCyanGlow.copy(alpha = 0.16f))
                                .border(
                                    width = 0.75.dp,
                                    color = ElectricCyanGlow.copy(alpha = 0.48f),
                                    shape = RoundedCornerShape(7.dp)
                                )
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = queueLabel,
                                color = ElectricCyanGlow,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    Text(
                        text = when {
                            nextTrack != null -> ">> ${nextTrack.title}"
                            hasTrack -> ">> End of queue"
                            else -> ">> Ready to play"
                        },
                        color = SlateLight.copy(alpha = 0.72f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniPlayerTransportButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.action_previous),
                        enabled = hasTrack,
                        onClick = onPreviousClick
                    )

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .crystalGlassInteractive(
                                enabled = playEnabled,
                                shape = CircleShape,
                                pressedScale = 1.10f,
                                onClick = onPlayPauseClick
                            )
                            .clip(CircleShape)
                            .background(
                                if (playEnabled) {
                                    Brush.linearGradient(listOf(ElectricCyanGlow, ElectricCyan, IceBlue))
                                } else {
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.16f),
                                            Color.White.copy(alpha = 0.08f)
                                        )
                                    )
                                }
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.72f),
                                        ElectricCyanGlow.copy(alpha = 0.35f),
                                        Color.White.copy(alpha = 0.20f)
                                    )
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) {
                                Icons.Rounded.Pause
                            } else {
                                Icons.Rounded.PlayArrow
                            },
                            contentDescription = stringResource(
                                if (isPlaying) R.string.action_pause else R.string.action_play
                            ),
                            tint = if (playEnabled) MidnightDeepest else SlateLight.copy(alpha = 0.55f),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    MiniPlayerTransportButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.action_next),
                        enabled = hasTrack,
                        onClick = onNextClick
                    )
                }
            }

            // Isolated leaf composable collecting 250ms playback position ticks so nothing else recomposes.
            MiniPlayerProgressBar(positionFlow = positionFlow)
        }
    }
}

@Composable
private fun MiniPlayerProgressBar(positionFlow: StateFlow<PlaybackPosition>) {
    val position by positionFlow.collectAsStateWithLifecycle()
    val clampedProgress = position.progressFraction

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(bottom = 5.dp)
            .height(2.5.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.14f))
    ) {
        if (clampedProgress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clampedProgress)
                    .clip(RoundedCornerShape(50))
                    .background(MiniProgressBrush)
            )
        }
    }
}

@Composable
private fun MiniPlayerTransportButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    CrystalGlassSurface(
        modifier = Modifier.size(34.dp),
        shape = CircleShape,
        elevationLevel = 0.08f,
        enableFrost = false,
        contentAlignment = Alignment.Center,
        enabled = enabled,
        onClick = onClick,
        pressedScale = 1.12f
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) CrispWhite else SlateLight.copy(alpha = 0.40f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
