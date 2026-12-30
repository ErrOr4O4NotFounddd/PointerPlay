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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlaylistRemove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pointerplay.music.R
import com.pointerplay.music.data.local.ResolvedTrackInfo
import com.pointerplay.music.data.local.ToneTarget
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.data.model.SleepTimerMode
import com.pointerplay.music.service.AudioEffectsBus
import com.pointerplay.music.service.SleepTimerBus
import com.pointerplay.music.ui.screens.SlimCyanHorizontalSlider
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.ErrorCoral
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.MidnightSpotlightBlue
import com.pointerplay.music.ui.theme.MidnightSpotlightIndigo
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.ui.util.formatAudioFormatLabel
import com.pointerplay.music.ui.util.formatDateAdded
import com.pointerplay.music.ui.util.formatDuration
import com.pointerplay.music.ui.util.formatFileSize
import com.pointerplay.music.ui.util.formatSongCountLabel
import java.io.File
import kotlin.math.roundToInt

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
    onRemoveSongBackground: (() -> Unit)? = null,
    onTrimAudio: (() -> Unit)? = null,
    onRenameTrack: (() -> Unit)? = null,
    onSetAsRingtone: (() -> Unit)? = null,
    onShareTrack: (() -> Unit)? = null,
    onShowSongInfo: (() -> Unit)? = null,
    onDeleteTrack: (() -> Unit)? = null,
    showNowPlayingQuickActions: Boolean = true,
    onOpenEqualizer: (() -> Unit)? = null,
    onOpenSleepTimer: (() -> Unit)? = null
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
                .navigationBarsPadding()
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
                    .verticalScroll(rememberScrollState())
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

                val showAddToPlaylist = showNowPlayingQuickActions && onAddToPlaylist != null
                val showSetBg = showNowPlayingQuickActions && onSetSongBackground != null
                val showRemoveBg = showNowPlayingQuickActions && onRemoveSongBackground != null
                val hasQuickActions = showAddToPlaylist ||
                    onStartMultiSelect != null ||
                    showSetBg ||
                    showRemoveBg ||
                    onMoveToTop != null ||
                    onMoveToBottom != null ||
                    onRemoveFromPlaylist != null

                if (hasQuickActions) {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        if (showAddToPlaylist) {
                            ActiveActionRow(
                                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                label = stringResource(R.string.action_add_to_playlist),
                                tint = ElectricCyanGlow,
                                isHighlighted = true,
                                onClick = onAddToPlaylist!!
                            )
                        }
                        if (showSetBg) {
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
                                onClick = onSetSongBackground!!
                            )
                        }
                        if (showRemoveBg) {
                            ActiveActionRow(
                                icon = Icons.Rounded.HideImage,
                                label = stringResource(R.string.action_remove_song_background),
                                tint = ErrorCoral,
                                onClick = onRemoveSongBackground!!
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

                val hasPlaybackAudioTools = onOpenEqualizer != null || onOpenSleepTimer != null
                if (hasPlaybackAudioTools) {
                    Text(
                        text = "PLAYBACK & AUDIO",
                        color = ElectricCyanGlow.copy(alpha = 0.90f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        if (onOpenEqualizer != null) {
                            EqualizerBadgeActionRow(onClick = onOpenEqualizer)
                        }
                        if (onOpenSleepTimer != null) {
                            SleepTimerBadgeActionRow(onClick = onOpenSleepTimer)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }

                val hasFileTools = onTrimAudio != null ||
                    onRenameTrack != null ||
                    onSetAsRingtone != null ||
                    onShareTrack != null ||
                    onShowSongInfo != null ||
                    onDeleteTrack != null

                if (hasFileTools) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "AUDIO & FILE TOOLS",
                        color = ElectricCyanGlow.copy(alpha = 0.90f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        if (onTrimAudio != null) {
                            ActiveActionRow(
                                icon = Icons.Rounded.ContentCut,
                                label = stringResource(R.string.action_trim_audio),
                                tint = ElectricCyanGlow,
                                isHighlighted = true,
                                onClick = onTrimAudio
                            )
                        }
                        if (onRenameTrack != null) {
                            ActiveActionRow(
                                icon = Icons.Rounded.DriveFileRenameOutline,
                                label = stringResource(R.string.action_rename),
                                onClick = onRenameTrack
                            )
                        }
                        if (onSetAsRingtone != null) {
                            ActiveActionRow(
                                icon = Icons.Rounded.NotificationsActive,
                                label = stringResource(R.string.action_set_ringtone),
                                onClick = onSetAsRingtone
                            )
                        }
                        if (onShareTrack != null) {
                            ActiveActionRow(
                                icon = Icons.Rounded.Share,
                                label = stringResource(R.string.action_share_audio),
                                onClick = onShareTrack
                            )
                        }
                        if (onShowSongInfo != null) {
                            ActiveActionRow(
                                icon = Icons.Rounded.Info,
                                label = stringResource(R.string.action_song_info),
                                onClick = onShowSongInfo
                            )
                        }
                        if (onDeleteTrack != null) {
                            ActiveActionRow(
                                icon = Icons.Rounded.DeleteOutline,
                                label = stringResource(R.string.action_delete_from_device),
                                tint = ErrorCoral,
                                onClick = onDeleteTrack
                            )
                        }
                    }
                }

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
private fun EqualizerBadgeActionRow(onClick: () -> Unit) {
    val eqState by AudioEffectsBus.state.collectAsStateWithLifecycle()
    ActiveActionRowWithBadge(
        icon = Icons.Rounded.Equalizer,
        label = "Equalizer",
        badgeText = eqState.compactStatusBadge,
        badgeHighlighted = eqState.isEnabled,
        onClick = onClick
    )
}

@Composable
private fun SleepTimerBadgeActionRow(onClick: () -> Unit) {
    val sleepState by SleepTimerBus.state.collectAsStateWithLifecycle()
    ActiveActionRowWithBadge(
        icon = Icons.Rounded.Bedtime,
        label = "Sleep Timer",
        badgeText = sleepState.formatRemainingCompact(),
        badgeHighlighted = sleepState.isActive,
        onClick = onClick
    )
}

@Composable
private fun ActiveActionRowWithBadge(
    icon: ImageVector,
    label: String,
    badgeText: String,
    badgeHighlighted: Boolean,
    onClick: () -> Unit
) {
    CrystalGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        isSelected = badgeHighlighted,
        elevationLevel = if (badgeHighlighted) 0.16f else 0.06f,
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
                tint = if (badgeHighlighted) ElectricCyanGlow else CrispWhite,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                color = CrispWhite,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (badgeHighlighted) ElectricCyan.copy(alpha = 0.20f)
                        else Color.White.copy(alpha = 0.08f)
                    )
                    .border(
                        width = 0.8.dp,
                        brush = if (badgeHighlighted) SelectedGlassBorderBrush else DefaultGlassBorderBrush,
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeText,
                    color = if (badgeHighlighted) ElectricCyanGlow else SlateLight.copy(alpha = 0.86f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timerState by SleepTimerBus.state.collectAsStateWithLifecycle()

    var customMinutes by remember { mutableIntStateOf(20) }
    var fadeOutEnabled by remember { mutableStateOf(true) }
    var finishCurrentTrack by remember { mutableStateOf(false) }

    LaunchedEffect(timerState.isActive) {
        if (timerState.isActive) {
            fadeOutEnabled = timerState.fadeOutEnabled
            if (timerState.mode == SleepTimerMode.TIMED) {
                finishCurrentTrack = timerState.finishCurrentTrack
            }
        }
    }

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
            minTintAlpha = 0.66f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = false,
            maxBlurRadiusDp = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(ElectricCyan.copy(alpha = 0.16f))
                                .border(0.9.dp, SelectedGlassBorderBrush, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = ElectricCyanGlow,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Sleep Timer",
                                color = CrispWhite,
                                fontSize = 17.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (timerState.isActive) {
                                    "Running in background"
                                } else {
                                    "Auto-pause music with gentle fade-out"
                                },
                                color = if (timerState.isActive) ElectricCyanGlow else SlateLight.copy(alpha = 0.72f),
                                fontSize = 11.5.sp
                            )
                        }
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

                // Active Countdown Readout + Progress + +5 min / Cancel actions.
                if (timerState.isActive) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ElectricCyan.copy(alpha = 0.10f))
                            .border(1.dp, SelectedGlassBorderBrush, RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (timerState.mode == SleepTimerMode.END_OF_TRACK || timerState.waitingForTrackEnd) {
                                "Stops after current song"
                            } else {
                                timerState.formatRemainingCompact()
                            },
                            style = TextStyle(
                                color = ElectricCyanGlow,
                                fontSize = if (timerState.mode == SleepTimerMode.END_OF_TRACK || timerState.waitingForTrackEnd) {
                                    17.sp
                                } else {
                                    30.sp
                                },
                                fontWeight = FontWeight.Bold,
                                shadow = PureWhiteTextShadow
                            )
                        )

                        if (timerState.mode == SleepTimerMode.TIMED && !timerState.waitingForTrackEnd) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.14f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(timerState.progressFraction.coerceIn(0.02f, 1f))
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Brush.horizontalGradient(listOf(ElectricCyan, ElectricCyanGlow)))
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CrystalGlassSurface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                isSelected = true,
                                elevationLevel = 0.16f,
                                enableFrost = false,
                                onClick = { SleepTimerBus.addMinutes(5) },
                                pressedScale = 1.05f
                            ) {
                                Text(
                                    text = "+5 min",
                                    color = CrispWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 9.dp)
                                )
                            }

                            CrystalGlassSurface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                elevationLevel = 0.08f,
                                customBorderBrush = Brush.linearGradient(
                                    listOf(ErrorCoral.copy(alpha = 0.72f), ErrorCoral.copy(alpha = 0.36f))
                                ),
                                enableFrost = false,
                                onClick = { SleepTimerBus.cancel() },
                                pressedScale = 1.05f
                            ) {
                                Text(
                                    text = "Cancel Timer",
                                    color = ErrorCoral,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 9.dp)
                                )
                            }
                        }
                    }
                }

                // Quick Presets 3x2 Grid.
                Text(
                    text = "QUICK PRESETS",
                    color = ElectricCyanGlow.copy(alpha = 0.90f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )

                val row1 = listOf(10, 15, 30)
                val row2 = listOf(45, 60)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row1.forEach { minutes ->
                            SleepPresetPill(
                                label = "$minutes min",
                                onClick = {
                                    SleepTimerBus.startTimed(
                                        durationMs = minutes * 60_000L,
                                        fadeOutEnabled = fadeOutEnabled,
                                        finishCurrentTrack = finishCurrentTrack
                                    )
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row2.forEach { minutes ->
                            SleepPresetPill(
                                label = "$minutes min",
                                onClick = {
                                    SleepTimerBus.startTimed(
                                        durationMs = minutes * 60_000L,
                                        fadeOutEnabled = fadeOutEnabled,
                                        finishCurrentTrack = finishCurrentTrack
                                    )
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        SleepPresetPill(
                            label = "End of Song",
                            isHighlighted = timerState.isActive && timerState.mode == SleepTimerMode.END_OF_TRACK,
                            onClick = {
                                SleepTimerBus.startEndOfTrack(fadeOutEnabled = fadeOutEnabled)
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Custom Duration Slider (5 min - 120 min).
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.055f))
                        .border(0.85.dp, DefaultGlassBorderBrush, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Custom Duration",
                            color = CrispWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$customMinutes min",
                            color = ElectricCyanGlow,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    SlimCyanHorizontalSlider(
                        fraction = ((customMinutes - 5) / 115f).coerceIn(0f, 1f),
                        enabled = true,
                        sliderKey = "sleepCustomMinutes",
                        onFractionChanged = { frac ->
                            customMinutes = (5 + frac * 115f).roundToInt().coerceIn(5, 120)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                    )

                    PrimaryCrystalButton(
                        label = "Set $customMinutes min",
                        icon = Icons.Rounded.Bedtime,
                        onClick = {
                            SleepTimerBus.startTimed(
                                durationMs = customMinutes * 60_000L,
                                fadeOutEnabled = fadeOutEnabled,
                                finishCurrentTrack = finishCurrentTrack
                            )
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Options: Gentle Fade-Out (5s) & Finish Current Song.
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SleepOptionToggleRow(
                        title = "Gentle Fade-Out (5s)",
                        subtitle = "Smoothly lower volume during final 5 seconds",
                        checked = fadeOutEnabled,
                        onCheckedChange = { fadeOutEnabled = it }
                    )
                    SleepOptionToggleRow(
                        title = "Finish Current Song",
                        subtitle = "Wait for active song to end when timer reaches 0",
                        checked = finishCurrentTrack,
                        onCheckedChange = { finishCurrentTrack = it }
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}

@Composable
private fun SleepPresetPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false
) {
    CrystalGlassSurface(
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(13.dp),
        isSelected = isHighlighted,
        elevationLevel = if (isHighlighted) 0.18f else 0.08f,
        enableFrost = false,
        contentAlignment = Alignment.Center,
        onClick = onClick,
        pressedScale = 1.05f
    ) {
        Text(
            text = label,
            color = if (isHighlighted) ElectricCyanGlow else CrispWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun SleepOptionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(0.75.dp, DefaultGlassBorderBrush, RoundedCornerShape(15.dp))
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = CrispWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = SlateLight.copy(alpha = 0.72f),
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ElectricCyan.copy(alpha = 0.75f),
                checkedBorderColor = ElectricCyanGlow,
                uncheckedThumbColor = SlateLight,
                uncheckedTrackColor = Color.White.copy(alpha = 0.10f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.30f)
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TonePickerSheet(
    track: AudioTrack,
    initialTargets: Set<ToneTarget> = setOf(ToneTarget.SIM1_RINGTONE),
    showLengthSelector: Boolean = true,
    confirmLabelOverride: String? = null,
    onApplyFullSong: (Set<ToneTarget>) -> Unit,
    onSelectCustomPortion: (Set<ToneTarget>) -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTargets by remember(track.id, initialTargets) {
        mutableStateOf(initialTargets.ifEmpty { setOf(ToneTarget.SIM1_RINGTONE) })
    }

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
            minTintAlpha = 0.64f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = false,
            maxBlurRadiusDp = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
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
                            text = "Set as Ringtone / Alarm",
                            color = CrispWhite,
                            fontSize = 17.5.sp,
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

                // Clean single-mode badge above targets (custom length opens via bottom button).
                if (showLengthSelector) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.055f))
                            .border(0.85.dp, DefaultGlassBorderBrush, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = ElectricCyanGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Apply Full Song  •  or pick a custom cut below",
                            color = SlateLight.copy(alpha = 0.88f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToneTargetCheckboxRow(
                        icon = Icons.Rounded.SimCard,
                        title = ToneTarget.SIM1_RINGTONE.label,
                        caption = "Default incoming call ringtone (Ringtones/PointerPlay)",
                        checked = ToneTarget.SIM1_RINGTONE in selectedTargets,
                        onToggle = {
                            selectedTargets = toggleTarget(selectedTargets, ToneTarget.SIM1_RINGTONE)
                        }
                    )
                    ToneTargetCheckboxRow(
                        icon = Icons.Rounded.SimCard,
                        title = ToneTarget.SIM2_RINGTONE.label,
                        caption = "Best-effort dual-SIM write; saves to Ringtones/PointerPlay",
                        checked = ToneTarget.SIM2_RINGTONE in selectedTargets,
                        onToggle = {
                            selectedTargets = toggleTarget(selectedTargets, ToneTarget.SIM2_RINGTONE)
                        }
                    )
                    ToneTargetCheckboxRow(
                        icon = Icons.Rounded.Alarm,
                        title = ToneTarget.ALARM.label,
                        caption = "Sets default alarm tone (Alarms/PointerPlay)",
                        checked = ToneTarget.ALARM in selectedTargets,
                        onToggle = {
                            selectedTargets = toggleTarget(selectedTargets, ToneTarget.ALARM)
                        }
                    )
                    ToneTargetCheckboxRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = ToneTarget.WHATSAPP_NOTIFICATION.label,
                        caption = "Sets default notification tone & saves for WhatsApp",
                        checked = ToneTarget.WHATSAPP_NOTIFICATION in selectedTargets,
                        onToggle = {
                            selectedTargets = toggleTarget(selectedTargets, ToneTarget.WHATSAPP_NOTIFICATION)
                        }
                    )
                }

                val hasSelection = selectedTargets.isNotEmpty()
                val primaryLabel = when {
                    confirmLabelOverride != null -> {
                        if (hasSelection) "$confirmLabelOverride (${selectedTargets.size})" else "Select a target"
                    }
                    hasSelection -> "Apply (${selectedTargets.size})"
                    else -> "Select a target"
                }

                PrimaryCrystalButton(
                    label = primaryLabel,
                    icon = Icons.Rounded.NotificationsActive,
                    enabled = hasSelection,
                    onClick = { onApplyFullSong(selectedTargets) },
                    modifier = Modifier.fillMaxWidth()
                )

                if (showLengthSelector) {
                    CrystalGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        elevationLevel = 0.08f,
                        enableFrost = false,
                        enabled = hasSelection,
                        onClick = { onSelectCustomPortion(selectedTargets) },
                        pressedScale = 1.03f
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCut,
                                contentDescription = null,
                                tint = if (hasSelection) ElectricCyanGlow else SlateLight.copy(alpha = 0.42f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = "Select Custom Portion",
                                color = if (hasSelection) CrispWhite else SlateLight.copy(alpha = 0.42f),
                                fontSize = 13.sp,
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

private fun toggleTarget(current: Set<ToneTarget>, target: ToneTarget): Set<ToneTarget> {
    return if (target in current) current - target else current + target
}

@Composable
private fun ToneTargetCheckboxRow(
    icon: ImageVector,
    title: String,
    caption: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    CrystalGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        isSelected = checked,
        elevationLevel = if (checked) 0.14f else 0.03f,
        enableFrost = false,
        onClick = onToggle,
        pressedScale = 1.025f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (checked) ElectricCyan.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f)
                    )
                    .border(
                        width = 0.9.dp,
                        brush = if (checked) SelectedGlassBorderBrush else DefaultGlassBorderBrush,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) ElectricCyanGlow else CrispWhite.copy(alpha = 0.82f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (checked) CrispWhite else CrispWhite.copy(alpha = 0.92f),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = caption,
                    color = SlateLight.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    lineHeight = 14.5.sp
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            GlassSelectionCheckbox(
                checked = checked,
                size = 23.dp
            )
        }
    }
}

@Composable
fun ReplaceOriginalConfirmDialog(
    trackTitle: String,
    newDurationMs: Long,
    onConfirmReplace: () -> Unit,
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
            minTintAlpha = 0.64f,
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
                            .background(ElectricCyan.copy(alpha = 0.16f))
                            .border(1.dp, SelectedGlassBorderBrush, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCut,
                            contentDescription = null,
                            tint = ElectricCyanGlow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "Replace Original Song?",
                        color = CrispWhite,
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "This will update the original song file \"$trackTitle\" with your trimmed/split audio (New length: ${formatDuration(newDurationMs)}).",
                    color = SlateLight.copy(alpha = 0.88f),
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
                        label = "Save & Replace",
                        icon = Icons.Rounded.ContentCut,
                        onClick = onConfirmReplace
                    )
                }
            }
        }
    }
}

@Composable
fun RenameTrackDialog(
    initialBaseName: String,
    extensionWithDot: String,
    sanitize: (String) -> String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(initialBaseName) { mutableStateOf(initialBaseName) }
    val focusRequester = remember { FocusRequester() }
    val sanitized = remember(draft) { sanitize(draft) }
    val hasIllegalChars = draft.trim().isNotEmpty() && draft.trim() != sanitized

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ElectricCyan.copy(alpha = 0.16f))
                            .border(1.dp, SelectedGlassBorderBrush, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DriveFileRenameOutline,
                            contentDescription = null,
                            tint = ElectricCyanGlow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Rename Song",
                            color = CrispWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Original format extension is preserved",
                            color = SlateLight.copy(alpha = 0.72f),
                            fontSize = 11.5.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(
                            width = 1.dp,
                            brush = if (sanitized.isNotEmpty()) SelectedGlassBorderBrush else DefaultGlassBorderBrush,
                            shape = RoundedCornerShape(15.dp)
                        )
                        .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (draft.isEmpty()) {
                            Text(
                                text = "Track file name",
                                color = SlateLight.copy(alpha = 0.56f),
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = draft,
                            onValueChange = { if (it.length <= 120) draft = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = CrispWhite,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            cursorBrush = SolidColor(ElectricCyanGlow),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (sanitized.isNotEmpty()) {
                                        onConfirm(sanitized)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }
                    if (extensionWithDot.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ElectricCyan.copy(alpha = 0.16f))
                                .border(0.8.dp, ElectricCyanGlow.copy(alpha = 0.52f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = extensionWithDot,
                                color = ElectricCyanGlow,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                when {
                    draft.isNotEmpty() && sanitized.isEmpty() -> {
                        Text(
                            text = "Name cannot be empty or contain only invalid characters (/ \\ : * ? \" < > |).",
                            color = ErrorCoral,
                            fontSize = 11.5.sp
                        )
                    }
                    hasIllegalChars -> {
                        Text(
                            text = "Will save as: \"$sanitized$extensionWithDot\"",
                            color = ElectricCyanGlow.copy(alpha = 0.88f),
                            fontSize = 11.5.sp
                        )
                    }
                }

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
                        label = "Save",
                        enabled = sanitized.isNotEmpty(),
                        onClick = { onConfirm(sanitized) }
                    )
                }
            }
        }
    }
}

@Composable
fun DeleteTracksConfirmDialog(
    tracks: List<AudioTrack>,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val isSingle = tracks.size == 1
    val titleText = if (isSingle) "Delete Song?" else "Delete ${tracks.size} Songs?"
    val bodyText = if (isSingle) {
        "Permanently delete \"${tracks.first().title}\" from your device storage? This cannot be undone."
    } else {
        "Permanently delete ${tracks.size} selected audio files from your device storage? This cannot be undone."
    }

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
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = ErrorCoral,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = titleText,
                        color = CrispWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = bodyText,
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
                        label = stringResource(R.string.action_delete),
                        isDestructive = true,
                        onClick = onConfirmDelete
                    )
                }
            }
        }
    }
}

@Composable
fun WriteSettingsPermissionDialog(
    onOpenSettings: () -> Unit,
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
                            .background(ElectricCyan.copy(alpha = 0.16f))
                            .border(1.dp, SelectedGlassBorderBrush, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = ElectricCyanGlow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "Allow Ringtone Access",
                        color = CrispWhite,
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Android requires the \"Modify system settings\" permission so PointerPlay can update your phone's default ringtone. Tap Open Settings, enable the toggle, and return to continue.",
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
                        label = stringResource(R.string.action_open_settings),
                        onClick = onOpenSettings
                    )
                }
            }
        }
    }
}

@Composable
fun SongInfoDialog(
    track: AudioTrack,
    resolvedInfo: ResolvedTrackInfo,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CrystalGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            shape = RoundedCornerShape(26.dp),
            isSelected = true,
            elevationLevel = 0.58f,
            tintColor = Color(0xFF060E22),
            minTintAlpha = 0.64f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = false,
            maxBlurRadiusDp = 26.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(ElectricCyan.copy(alpha = 0.16f))
                                .border(1.dp, SelectedGlassBorderBrush, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = ElectricCyanGlow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.action_song_info),
                            color = CrispWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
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

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.055f))
                        .border(0.85.dp, DefaultGlassBorderBrush, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    MetadataRow(label = "Title", value = track.title, maxLines = 2)
                    MetadataRow(label = "Artist", value = track.artist, maxLines = 2)
                    MetadataRow(label = "Album", value = track.album, maxLines = 2)
                    MetadataRow(label = "Duration", value = formatDuration(track.duration))
                    MetadataRow(label = "File Size", value = formatFileSize(resolvedInfo.fileSizeBytes))
                    MetadataRow(
                        label = "Format",
                        value = formatAudioFormatLabel(
                            mimeType = resolvedInfo.mimeType,
                            filePath = track.filePath,
                            displayName = resolvedInfo.displayName
                        ),
                        maxLines = 2
                    )
                    MetadataRow(
                        label = "Folder",
                        value = resolvedInfo.folderPath,
                        maxLines = 3
                    )
                    MetadataRow(label = "Date Added", value = formatDateAdded(track.dateAdded))
                }

                PrimaryCrystalButton(
                    label = "Done",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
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
