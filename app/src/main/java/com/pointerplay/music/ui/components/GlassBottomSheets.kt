package com.pointerplay.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlaylistRemove
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pointerplay.music.R
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.ErrorCoral
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.MidnightSpotlightBlue
import com.pointerplay.music.ui.theme.MidnightSpotlightIndigo
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.ui.theme.SlateMuted
import com.pointerplay.music.ui.theme.SlateSubtle
import com.pointerplay.music.ui.util.formatDateAdded
import com.pointerplay.music.ui.util.formatDuration
import com.pointerplay.music.ui.util.formatSongCountLabel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackDetailsSheet(
    track: AudioTrack,
    onDismiss: () -> Unit,
    onAddToPlaylist: (() -> Unit)? = null,
    onStartMultiSelect: (() -> Unit)? = null,
    onMoveToTop: (() -> Unit)? = null,
    onMoveToBottom: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    hasCustomBackground: Boolean = false,
    onSetSongBackground: (() -> Unit)? = null,
    onRemoveSongBackground: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = MidnightDeepest.copy(alpha = 0.56f),
        dragHandle = null
    ) {
        CrystalGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            shape = RoundedCornerShape(28.dp),
            isSelected = true,
            elevationLevel = 0.54f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = false,
            maxBlurRadiusDp = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.34f))
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtThumbnail(
                        albumArtUri = track.albumArtUri,
                        contentDescription = track.album,
                        size = 56.dp,
                        cornerRadius = 14.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = CrispWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = track.artist,
                            color = ElectricCyanGlow,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.055f))
                        .border(0.85.dp, DefaultGlassBorderBrush, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetadataRow(label = "Duration", value = formatDuration(track.duration))
                    MetadataRow(label = "Album", value = track.album)
                    MetadataRow(label = "Date Added", value = formatDateAdded(track.dateAdded))
                    MetadataRow(
                        label = "File Path",
                        value = track.filePath.ifBlank { track.contentUri.toString() },
                        maxLines = 2
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                val hasQuickActions = onAddToPlaylist != null ||
                    onStartMultiSelect != null ||
                    onSetSongBackground != null ||
                    onRemoveSongBackground != null ||
                    onMoveToTop != null ||
                    onMoveToBottom != null ||
                    onRemoveFromPlaylist != null

                if (hasQuickActions) {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        if (onAddToPlaylist != null) {
                            ActiveActionRow(
                                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                label = stringResource(R.string.action_add_to_playlist),
                                tint = ElectricCyanGlow,
                                isHighlighted = true,
                                onClick = onAddToPlaylist
                            )
                        }
                        if (onSetSongBackground != null) {
                            ActiveActionRow(
                                icon = Icons.Rounded.Wallpaper,
                                label = stringResource(
                                    if (hasCustomBackground) {
                                        R.string.action_change_song_background
                                    } else {
                                        R.string.action_set_song_background
                                    }
                                ),
                                tint = if (hasCustomBackground) ElectricCyanGlow else CrispWhite,
                                isHighlighted = hasCustomBackground,
                                onClick = onSetSongBackground
                            )
                        }
                        if (onRemoveSongBackground != null) {
                            ActiveActionRow(
                                icon = Icons.Rounded.HideImage,
                                label = stringResource(R.string.action_remove_song_background),
                                tint = ErrorCoral,
                                onClick = onRemoveSongBackground
                            )
                        }
                        if (onStartMultiSelect != null) {
                            ActiveActionRow(
                                icon = Icons.Rounded.Checklist,
                                label = stringResource(R.string.action_multi_select),
                                onClick = onStartMultiSelect
                            )
                        }
                        if (onMoveToTop != null) {
                            ActiveActionRow(
                                icon = Icons.Rounded.VerticalAlignTop,
                                label = "Move to Top",
                                onClick = onMoveToTop
                            )
                        }
                        if (onMoveToBottom != null) {
                            ActiveActionRow(
                                icon = Icons.Rounded.VerticalAlignBottom,
                                label = "Move to Bottom",
                                onClick = onMoveToBottom
                            )
                        }
                        if (onRemoveFromPlaylist != null) {
                            ActiveActionRow(
                                icon = Icons.Rounded.PlaylistRemove,
                                label = "Remove from Playlist",
                                tint = ErrorCoral,
                                onClick = onRemoveFromPlaylist
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "TOOLS (COMING SOON)",
                    color = ElectricCyanGlow.copy(alpha = 0.85f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                DisabledActionRow(
                    icon = Icons.Rounded.ContentCut,
                    label = stringResource(R.string.coming_soon_trim)
                )
                DisabledActionRow(
                    icon = Icons.Rounded.DriveFileRenameOutline,
                    label = stringResource(R.string.coming_soon_rename)
                )
                DisabledActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    label = stringResource(R.string.coming_soon_delete)
                )
                DisabledActionRow(
                    icon = Icons.Rounded.NotificationsActive,
                    label = stringResource(R.string.coming_soon_ringtone)
                )

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun MetadataRow(
    label: String,
    value: String,
    maxLines: Int = 1
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = SlateLight.copy(alpha = 0.68f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(84.dp)
        )
        Text(
            text = value,
            color = CrispWhite.copy(alpha = 0.92f),
            fontSize = 12.sp,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ActiveActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = CrispWhite,
    isHighlighted: Boolean = false,
    onClick: () -> Unit
) {
    CrystalGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        isSelected = isHighlighted,
        elevationLevel = if (isHighlighted) 0.16f else 0.06f,
        enableFrost = false,
        onClick = onClick,
        pressedScale = 1.03f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                color = if (tint == ErrorCoral) ErrorCoral else CrispWhite,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DisabledActionRow(
    icon: ImageVector,
    label: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SlateSubtle,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = SlateLight.copy(alpha = 0.56f),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.08f))
                .border(0.75.dp, DefaultGlassBorderBrush, RoundedCornerShape(50))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = stringResource(R.string.coming_soon_badge),
                color = SlateMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupedSongsSheet(
    title: String,
    subtitle: String,
    albumArtUri: android.net.Uri?,
    songs: List<AudioTrack>,
    selectedTrackId: Long?,
    onSongClick: (AudioTrack) -> Unit,
    onSongMoreClick: (AudioTrack) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = MidnightDeepest.copy(alpha = 0.56f),
        dragHandle = null
    ) {
        CrystalGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            shape = RoundedCornerShape(28.dp),
            isSelected = true,
            elevationLevel = 0.54f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = false,
            maxBlurRadiusDp = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.34f))
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtThumbnail(
                        albumArtUri = albumArtUri,
                        contentDescription = title,
                        size = 54.dp,
                        cornerRadius = 14.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = CrispWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$subtitle  •  ${formatSongCountLabel(songs.size)}",
                            color = ElectricCyanGlow,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.padding(horizontal = 18.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(
                        items = songs,
                        key = { it.id },
                        contentType = { "song" }
                    ) { track ->
                        SongListItem(
                            track = track,
                            isSelected = track.id == selectedTrackId,
                            onClick = { onSongClick(track) },
                            onMoreClick = { onSongMoreClick(track) },
                            enableFrost = false
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongBackgroundSheet(
    track: AudioTrack,
    backgroundPath: String?,
    backgroundUpdatedAt: Long,
    onChooseImage: () -> Unit,
    onRemoveBackground: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val hasCustomBg = !backgroundPath.isNullOrBlank() && File(backgroundPath).exists()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = MidnightDeepest.copy(alpha = 0.56f),
        dragHandle = null
    ) {
        CrystalGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            shape = RoundedCornerShape(28.dp),
            isSelected = true,
            elevationLevel = 0.56f,
            tintColor = Color(0xFF060E22),
            minTintAlpha = 0.58f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = false,
            maxBlurRadiusDp = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.34f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Song Background",
                            color = CrispWhite,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = track.title,
                            color = ElectricCyanGlow.copy(alpha = 0.90f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    CrystalGlassSurface(
                        modifier = Modifier.size(34.dp),
                        shape = CircleShape,
                        elevationLevel = 0.14f,
                        enableFrost = false,
                        contentAlignment = Alignment.Center,
                        onClick = onDismiss,
                        pressedScale = 1.09f
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = CrispWhite,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                // Live thumbnail preview of this song's background (or default indicator).
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MidnightSpotlightBlue.copy(alpha = 0.55f),
                                    MidnightSpotlightIndigo.copy(alpha = 0.72f),
                                    MidnightDeepest
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = if (hasCustomBg) SelectedGlassBorderBrush else DefaultGlassBorderBrush,
                            shape = RoundedCornerShape(18.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasCustomBg) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(File(backgroundPath!!))
                                .memoryCacheKey("$backgroundPath|$backgroundUpdatedAt")
                                .crossfade(true)
                                .build(),
                            contentDescription = "Song background preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MidnightDeepest.copy(alpha = 0.25f))
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wallpaper,
                                contentDescription = null,
                                tint = ElectricCyanGlow,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = "Using Global / Default Background",
                                color = SlateLight.copy(alpha = 0.85f),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                PrimaryCrystalButton(
                    label = stringResource(
                        if (hasCustomBg) R.string.action_change_song_background else R.string.action_set_song_background
                    ),
                    icon = Icons.Rounded.Wallpaper,
                    onClick = onChooseImage,
                    modifier = Modifier.fillMaxWidth()
                )

                if (hasCustomBg) {
                    CrystalGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        elevationLevel = 0.08f,
                        enableFrost = false,
                        onClick = onRemoveBackground,
                        pressedScale = 1.03f
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HideImage,
                                contentDescription = null,
                                tint = ErrorCoral,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_remove_song_background),
                                color = ErrorCoral,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}

@Composable
fun ClearAllBackgroundsDialog(
    count: Int,
    onConfirmClear: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CrystalGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(26.dp),
            isSelected = true,
            elevationLevel = 0.58f,
            tintColor = Color(0xFF060E22),
            minTintAlpha = 0.62f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = false,
            maxBlurRadiusDp = 26.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ErrorCoral.copy(alpha = 0.16f))
                            .border(1.dp, ErrorCoral.copy(alpha = 0.48f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HideImage,
                            contentDescription = null,
                            tint = ErrorCoral,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "Clear Song Backgrounds?",
                        color = CrispWhite,
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                val label = if (count == 1) "1 song background" else "$count song backgrounds"
                Text(
                    text = "Remove $label from PointerPlay? Your Global App Background and original gallery photos will not be affected.",
                    color = SlateLight.copy(alpha = 0.86f),
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CrystalGlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        elevationLevel = 0.08f,
                        enableFrost = false,
                        onClick = onDismiss,
                        pressedScale = 1.06f
                    ) {
                        Text(
                            text = "Cancel",
                            color = SlateLight,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }

                    PrimaryCrystalButton(
                        label = "Clear All",
                        isDestructive = true,
                        onClick = onConfirmClear
                    )
                }
            }
        }
    }
}
