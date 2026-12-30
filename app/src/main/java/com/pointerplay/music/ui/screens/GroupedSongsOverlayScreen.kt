package com.pointerplay.music.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pointerplay.music.R
import com.pointerplay.music.data.local.TrackBackgroundEntity
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.ui.components.AlbumArtThumbnail
import com.pointerplay.music.ui.components.CrystalGlassSurface
import com.pointerplay.music.ui.components.PrimaryCrystalButton
import com.pointerplay.music.ui.components.SongListItem
import com.pointerplay.music.ui.components.TrackDetailsSheet
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.ui.util.formatSongCountLabel
import com.pointerplay.music.ui.util.formatTotalDuration

/**
 * Full-height in-window Apple Liquid Glass overlay for Album and Artist detail views.
 * Rendered below the hoisted global FloatingMiniPlayer so playback controls remain persistently visible.
 */
@Composable
fun GroupedSongsOverlayScreen(
    title: String,
    subtitle: String,
    albumArtUri: Uri?,
    songs: List<AudioTrack>,
    currentTrackId: Long?,
    isMiniPlayerVisible: Boolean,
    trackBackgrounds: Map<Long, TrackBackgroundEntity>,
    onBack: () -> Unit,
    onPlayAll: (List<AudioTrack>) -> Unit,
    onShufflePlay: (List<AudioTrack>) -> Unit,
    onSongClick: (AudioTrack, List<AudioTrack>) -> Unit,
    onAddTrackToPlaylist: (AudioTrack) -> Unit,
    onSetSongBackground: (AudioTrack) -> Unit,
    onRemoveSongBackground: (AudioTrack) -> Unit,
    onTrimTrack: (AudioTrack) -> Unit,
    onRenameTrack: (AudioTrack) -> Unit,
    onDeleteTrack: (AudioTrack) -> Unit,
    onSetAsRingtone: (AudioTrack) -> Unit,
    onShareTrack: (AudioTrack) -> Unit,
    onShowSongInfo: (AudioTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPadding = navBarBottom + if (isMiniPlayerVisible) 122.dp else 28.dp
    val totalDurationMs = remember(songs) { songs.sumOf { it.duration } }
    var detailsTrack by remember { mutableStateOf<AudioTrack?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        // Frosted top navigation bar extending behind the status bar.
        CrystalGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RectangleShape,
            elevationLevel = 0.16f,
            borderWidth = 0.dp,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = true,
            maxBlurRadiusDp = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CrystalGlassSurface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        elevationLevel = 0.20f,
                        enableFrost = false,
                        contentAlignment = Alignment.Center,
                        onClick = onBack,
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
                        Text(
                            text = title,
                            color = CrispWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val durationSuffix = if (songs.isNotEmpty()) {
                            "  •  ${formatTotalDuration(totalDurationMs)}"
                        } else {
                            ""
                        }
                        Text(
                            text = "$subtitle  •  ${formatSongCountLabel(songs.size)}$durationSuffix",
                            color = ElectricCyanGlow.copy(alpha = 0.88f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                                    ElectricCyanGlow.copy(alpha = 0.28f),
                                    Color.White.copy(alpha = 0.08f)
                                )
                            )
                        )
                )
            }
        }

        // Hero summary card with artwork, Play All & Shuffle.
        CrystalGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
            shape = RoundedCornerShape(22.dp),
            elevationLevel = 0.12f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = true,
            maxBlurRadiusDp = 20.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtThumbnail(
                        albumArtUri = albumArtUri,
                        contentDescription = title,
                        size = 64.dp,
                        cornerRadius = 15.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = title,
                            color = CrispWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            color = SlateLight.copy(alpha = 0.85f),
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatSongCountLabel(songs.size)}  •  ${formatTotalDuration(totalDurationMs)}",
                            color = ElectricCyanGlow.copy(alpha = 0.90f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrimaryCrystalButton(
                        label = "Play All",
                        icon = Icons.Rounded.PlayArrow,
                        enabled = songs.isNotEmpty(),
                        onClick = { onPlayAll(songs) },
                        modifier = Modifier.weight(1f)
                    )

                    CrystalGlassSurface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        elevationLevel = 0.14f,
                        enableFrost = false,
                        enabled = songs.isNotEmpty(),
                        onClick = { onShufflePlay(songs) },
                        pressedScale = 1.05f
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = null,
                                tint = if (songs.isNotEmpty()) ElectricCyanGlow else SlateLight.copy(alpha = 0.42f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Shuffle",
                                color = if (songs.isNotEmpty()) CrispWhite else SlateLight.copy(alpha = 0.42f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 2.dp,
                bottom = listBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            items(
                items = songs,
                key = { it.id },
                contentType = { "song" }
            ) { track ->
                val customBg = trackBackgrounds[track.id]
                SongListItem(
                    track = track,
                    isSelected = track.id == currentTrackId,
                    onClick = { onSongClick(track, songs) },
                    onMoreClick = { detailsTrack = track },
                    customImagePath = customBg?.imagePath,
                    customImageVersion = customBg?.updatedAt ?: 0L
                )
            }
        }
    }

    detailsTrack?.let { track ->
        val hasCustomBg = track.id in trackBackgrounds.keys
        TrackDetailsSheet(
            track = track,
            onDismiss = { detailsTrack = null },
            onAddToPlaylist = {
                detailsTrack = null
                onAddTrackToPlaylist(track)
            },
            hasCustomBackground = hasCustomBg,
            onSetSongBackground = {
                detailsTrack = null
                onSetSongBackground(track)
            },
            onRemoveSongBackground = if (hasCustomBg) {
                {
                    detailsTrack = null
                    onRemoveSongBackground(track)
                }
            } else {
                null
            },
            onTrimAudio = {
                detailsTrack = null
                onTrimTrack(track)
            },
            onRenameTrack = {
                detailsTrack = null
                onRenameTrack(track)
            },
            onSetAsRingtone = {
                detailsTrack = null
                onSetAsRingtone(track)
            },
            onShareTrack = {
                detailsTrack = null
                onShareTrack(track)
            },
            onShowSongInfo = {
                detailsTrack = null
                onShowSongInfo(track)
            },
            onDeleteTrack = {
                detailsTrack = null
                onDeleteTrack(track)
            }
        )
    }
}
