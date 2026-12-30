package com.pointerplay.music.ui.components

import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.pointerplay.music.R
import com.pointerplay.music.data.local.TrackBackgroundEntity
import com.pointerplay.music.data.model.ArtworkRef
import com.pointerplay.music.data.model.PlaylistRecord
import java.io.File
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.ErrorCoral
import com.pointerplay.music.ui.theme.IceBlue
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.MidnightSpotlightBlue
import com.pointerplay.music.ui.theme.MidnightSpotlightIndigo
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.ui.util.formatSongCountLabel
import com.pointerplay.music.ui.util.formatTotalDuration

@Composable
fun PlaylistArtworkPreview(
    artworkRefs: List<ArtworkRef>,
    contentDescription: String?,
    size: Dp,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.04f))
            .border(
                width = 0.85.dp,
                brush = TransparentArtBorderBrush,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            artworkRefs.size >= 4 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f)) {
                        CollageTile(ref = artworkRefs[0], modifier = Modifier.weight(1f).fillMaxSize())
                        CollageTile(ref = artworkRefs[1], modifier = Modifier.weight(1f).fillMaxSize())
                    }
                    Row(modifier = Modifier.weight(1f)) {
                        CollageTile(ref = artworkRefs[2], modifier = Modifier.weight(1f).fillMaxSize())
                        CollageTile(ref = artworkRefs[3], modifier = Modifier.weight(1f).fillMaxSize())
                    }
                }
            }
            artworkRefs.isNotEmpty() -> {
                val first = artworkRefs.first()
                AlbumArtThumbnail(
                    albumArtUri = first.albumArtUri,
                    contentDescription = contentDescription,
                    size = null,
                    cornerRadius = cornerRadius,
                    customImagePath = first.customImagePath,
                    customImageVersion = first.customImageVersion,
                    decodeSizePx = 128,
                    enableCrossfade = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    ElectricCyanGlow.copy(alpha = 0.24f),
                                    Color.White.copy(alpha = 0.06f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = contentDescription,
                        tint = ElectricCyanGlow,
                        modifier = Modifier.size((size * 0.48f).coerceIn(20.dp, 46.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun CollageTile(
    ref: ArtworkRef,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val validCustomFile = remember(ref.customImagePath, ref.customImageVersion) {
        ref.customImagePath?.takeIf { it.isNotBlank() }?.let { path ->
            File(path).takeIf { it.exists() }
        }
    }
    val uriKey = ref.albumArtUri?.toString()
    val useUri = validCustomFile == null &&
        uriKey != null &&
        !AlbumArtNegativeCache.isFailed(uriKey)

    val request = remember(context, validCustomFile, uriKey, useUri, ref.customImageVersion) {
        when {
            validCustomFile != null -> {
                val version = if (ref.customImageVersion > 0L) ref.customImageVersion else validCustomFile.lastModified()
                val key = "${validCustomFile.absolutePath}#$version"
                ImageRequest.Builder(context)
                    .data(validCustomFile)
                    .memoryCacheKey(key)
                    .diskCacheKey(key)
                    .size(Size(96, 96))
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .allowHardware(true)
                    .crossfade(false)
                    .build()
            }
            useUri && ref.albumArtUri != null -> {
                val key = uriKey!!
                ImageRequest.Builder(context)
                    .data(ref.albumArtUri)
                    .listener(onError = { _, _ -> AlbumArtNegativeCache.markFailed(key) })
                    .size(Size(96, 96))
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .allowHardware(true)
                    .crossfade(false)
                    .build()
            }
            else -> null
        }
    }

    if (request != null) {
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(Color.White.copy(alpha = 0.04f))
        )
    }
}

@Composable
fun PlaylistTabContent(
    playlists: List<PlaylistRecord>,
    totalPlaylistCount: Int,
    trackBackgrounds: Map<Long, TrackBackgroundEntity>,
    searchQuery: String,
    bottomPadding: Dp,
    onCreatePlaylistClick: () -> Unit,
    onPlaylistClick: (PlaylistRecord) -> Unit,
    onPlayPlaylist: (PlaylistRecord) -> Unit,
    onShufflePlaylist: (PlaylistRecord) -> Unit,
    onRenamePlaylistClick: (PlaylistRecord) -> Unit,
    onDeletePlaylistClick: (PlaylistRecord) -> Unit,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Header row with count summary and prominent + New Playlist crystal pill.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 14.dp, top = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "YOUR PLAYLISTS",
                    color = ElectricCyanGlow.copy(alpha = 0.90f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )
                Text(
                    text = if (totalPlaylistCount == 1) "1 offline playlist" else "$totalPlaylistCount offline playlists",
                    color = SlateLight.copy(alpha = 0.72f),
                    fontSize = 11.5.sp
                )
            }

            CrystalGlassSurface(
                shape = RoundedCornerShape(50),
                isSelected = true,
                elevationLevel = 0.22f,
                enableFrost = false,
                onClick = onCreatePlaylistClick,
                pressedScale = 1.07f,
                selectedScale = 1.02f
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = ElectricCyanGlow,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_new_playlist),
                        color = CrispWhite,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        when {
            totalPlaylistCount == 0 -> {
                PlaylistEmptyStateCard(
                    bottomPadding = bottomPadding,
                    onCreatePlaylistClick = onCreatePlaylistClick
                )
            }
            playlists.isEmpty() && searchQuery.isNotBlank() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 24.dp, end = 24.dp, bottom = bottomPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CrystalGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        elevationLevel = 0.14f,
                        enableFrost = true,
                        enableHardwareBlur = true,
                        useRootAlignment = true,
                        maxBlurRadiusDp = 22.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = ElectricCyanGlow,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No matching playlists",
                                color = CrispWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            PrimaryCrystalButton(
                                label = stringResource(R.string.action_clear_search),
                                onClick = onClearSearch
                            )
                        }
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 2.dp,
                        bottom = bottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    items(
                        items = playlists,
                        key = { it.id }
                    ) { playlist ->
                        val artworkRefs = remember(playlist.tracks, trackBackgrounds) {
                            playlist.resolveArtworkRefs(trackBackgrounds)
                        }
                        PlaylistCardRow(
                            playlist = playlist,
                            artworkRefs = artworkRefs,
                            onClick = { onPlaylistClick(playlist) },
                            onPlay = { onPlayPlaylist(playlist) },
                            onShuffle = { onShufflePlaylist(playlist) },
                            onRename = { onRenamePlaylistClick(playlist) },
                            onDelete = { onDeletePlaylistClick(playlist) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistCardRow(
    playlist: PlaylistRecord,
    artworkRefs: List<ArtworkRef>,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val density = LocalDensity.current
    var showMenu by remember { mutableStateOf(false) }
    val popupOffsetY = with(density) { 42.dp.roundToPx() }

    CrystalGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevationLevel = 0.08f,
        enableFrost = true,
        enableHardwareBlur = false,
        useRootAlignment = true,
        onClick = onClick,
        pressedScale = 1.025f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlaylistArtworkPreview(
                artworkRefs = artworkRefs,
                contentDescription = playlist.name,
                size = 58.dp,
                cornerRadius = 14.dp
            )

            Spacer(modifier = Modifier.width(13.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = playlist.name,
                    color = CrispWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val durationLabel = if (playlist.songCount > 0) {
                    "  •  ${formatTotalDuration(playlist.totalDurationMs)}"
                } else {
                    ""
                }
                Text(
                    text = "${formatSongCountLabel(playlist.songCount)}$durationLabel",
                    color = ElectricCyanGlow.copy(alpha = 0.88f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .crystalGlassInteractive(
                            shape = CircleShape,
                            pressedScale = 1.12f,
                            onClick = { showMenu = true }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.action_more_options),
                        tint = SlateLight.copy(alpha = 0.82f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (showMenu) {
                    Popup(
                        alignment = Alignment.TopEnd,
                        offset = IntOffset(0, popupOffsetY),
                        onDismissRequest = { showMenu = false },
                        properties = PopupProperties(focusable = true)
                    ) {
                        CrystalGlassSurface(
                            modifier = Modifier.width(196.dp),
                            shape = RoundedCornerShape(20.dp),
                            isSelected = true,
                            elevationLevel = 0.56f,
                            enableFrost = true,
                            enableHardwareBlur = true,
                            useRootAlignment = false,
                            maxBlurRadiusDp = 24.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                PlaylistMenuActionRow(
                                    icon = Icons.Rounded.PlayArrow,
                                    label = "Play",
                                    enabled = playlist.songCount > 0,
                                    onClick = {
                                        showMenu = false
                                        onPlay()
                                    }
                                )
                                PlaylistMenuActionRow(
                                    icon = Icons.Rounded.Shuffle,
                                    label = "Shuffle",
                                    enabled = playlist.songCount > 0,
                                    onClick = {
                                        showMenu = false
                                        onShuffle()
                                    }
                                )
                                PlaylistMenuActionRow(
                                    icon = Icons.Rounded.Edit,
                                    label = "Rename",
                                    onClick = {
                                        showMenu = false
                                        onRename()
                                    }
                                )
                                PlaylistMenuActionRow(
                                    icon = Icons.Rounded.DeleteOutline,
                                    label = "Delete",
                                    tint = ErrorCoral,
                                    onClick = {
                                        showMenu = false
                                        onDelete()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistMenuActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = CrispWhite,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val effectiveTint = if (enabled) tint else SlateLight.copy(alpha = 0.38f)
    CrystalGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(13.dp),
        elevationLevel = 0.0f,
        enableFrost = false,
        enabled = enabled,
        onClick = onClick,
        pressedScale = 1.04f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = effectiveTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = effectiveTint,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun PlaylistEmptyStateCard(
    bottomPadding: Dp,
    onCreatePlaylistClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, bottom = bottomPadding),
        contentAlignment = Alignment.Center
    ) {
        CrystalGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            elevationLevel = 0.14f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = true,
            maxBlurRadiusDp = 22.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp, vertical = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    ElectricCyanGlow.copy(alpha = 0.30f),
                                    Color.White.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .border(1.2.dp, SelectedGlassBorderBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = ElectricCyanGlow,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = stringResource(R.string.empty_playlists_title),
                    color = CrispWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.empty_playlists_subtitle),
                    color = SlateLight.copy(alpha = 0.80f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                PrimaryCrystalButton(
                    label = "+ ${stringResource(R.string.action_create_playlist)}",
                    onClick = onCreatePlaylistClick
                )
            }
        }
    }
}

@Composable
fun PrimaryCrystalButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    isDestructive: Boolean = false,
    horizontalPadding: Dp = 20.dp
) {
    val brush = when {
        !enabled -> Brush.horizontalGradient(
            listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.05f))
        )
        isDestructive -> Brush.horizontalGradient(
            listOf(ErrorCoral.copy(alpha = 0.90f), Color(0xFFDC2626).copy(alpha = 0.86f))
        )
        else -> Brush.horizontalGradient(listOf(ElectricCyanGlow, ElectricCyan, IceBlue))
    }
    val textColor = when {
        !enabled -> SlateLight.copy(alpha = 0.45f)
        isDestructive -> CrispWhite
        else -> MidnightDeepest
    }

    Box(
        modifier = modifier
            .crystalGlassInteractive(
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                pressedScale = 1.06f,
                onClick = onClick
            )
            .clip(RoundedCornerShape(14.dp))
            .background(brush)
            .border(
                width = 1.dp,
                color = if (enabled) Color.White.copy(alpha = 0.52f) else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = label,
                color = textColor,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CreateOrRenamePlaylistDialog(
    title: String,
    confirmLabel: String,
    initialName: String = "",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    val focusRequester = remember { FocusRequester() }
    val trimmed = name.trim()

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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = title,
                    color = CrispWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(
                            width = 1.dp,
                            brush = if (trimmed.isNotEmpty()) SelectedGlassBorderBrush else DefaultGlassBorderBrush,
                            shape = RoundedCornerShape(15.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (name.isEmpty()) {
                        Text(
                            text = "Playlist name (e.g., Late Night Drives)",
                            color = SlateLight.copy(alpha = 0.56f),
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = name,
                        onValueChange = { if (it.length <= 60) name = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = CrispWhite,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(ElectricCyanGlow),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (trimmed.isNotEmpty()) {
                                    onConfirm(trimmed)
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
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
                        label = confirmLabel,
                        enabled = trimmed.isNotEmpty(),
                        onClick = { onConfirm(trimmed) }
                    )
                }
            }
        }
    }
}

@Composable
fun DeletePlaylistDialog(
    playlistName: String,
    onConfirmDelete: () -> Unit,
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
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = ErrorCoral,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "Delete Playlist?",
                        color = CrispWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Remove \"$playlistName\" from PointerPlay? Your audio files on this device will not be deleted.",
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
                        label = "Delete",
                        isDestructive = true,
                        onClick = onConfirmDelete
                    )
                }
            }
        }
    }
}
