package com.pointerplay.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pointerplay.music.R
import com.pointerplay.music.data.local.TrackBackgroundEntity
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.data.model.PlaylistRecord
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.ui.util.formatDuration
import com.pointerplay.music.ui.util.formatSongCountLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistPickerSheet(
    trackIds: List<Long>,
    playlists: List<PlaylistRecord>,
    trackBackgrounds: Map<Long, TrackBackgroundEntity> = emptyMap(),
    excludePlaylistId: Long? = null,
    onSelectPlaylist: (PlaylistRecord) -> Unit,
    onCreateNewPlaylistClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val availablePlaylists = remember(playlists, excludePlaylistId) {
        if (excludePlaylistId == null) playlists else playlists.filter { it.id != excludePlaylistId }
    }
    val targetSet = remember(trackIds) { trackIds.toSet() }
    val targetCount = targetSet.size
    val subtitle = if (targetCount == 1) "Add 1 song to a playlist" else "Add $targetCount songs to a playlist"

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
                    .padding(horizontal = 18.dp, vertical = 16.dp)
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
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.action_add_to_playlist),
                            color = CrispWhite,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = subtitle,
                            color = ElectricCyanGlow.copy(alpha = 0.90f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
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

                Spacer(modifier = Modifier.height(14.dp))

                // Prominent + New Playlist shortcut.
                CrystalGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    isSelected = true,
                    elevationLevel = 0.18f,
                    enableFrost = false,
                    onClick = onCreateNewPlaylistClick,
                    pressedScale = 1.03f
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElectricCyanGlow.copy(alpha = 0.20f))
                                .border(1.dp, SelectedGlassBorderBrush, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = ElectricCyanGlow,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "+ ${stringResource(R.string.action_new_playlist)}",
                                color = CrispWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Create & add immediately",
                                color = SlateLight.copy(alpha = 0.72f),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                if (availablePlaylists.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = availablePlaylists,
                            key = { it.id }
                        ) { playlist ->
                            val alreadyCount = targetSet.count { it in playlist.trackIdSet }
                            val allIncluded = targetCount > 0 && alreadyCount == targetCount

                            CrystalGlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(15.dp),
                                isSelected = allIncluded,
                                elevationLevel = if (allIncluded) 0.10f else 0.0f,
                                enableFrost = false,
                                onClick = { onSelectPlaylist(playlist) },
                                pressedScale = 1.025f
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val artworkRefs = remember(playlist.tracks, trackBackgrounds) {
                                        playlist.resolveArtworkRefs(trackBackgrounds)
                                    }
                                    PlaylistArtworkPreview(
                                        artworkRefs = artworkRefs,
                                        contentDescription = playlist.name,
                                        size = 44.dp,
                                        cornerRadius = 11.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            color = if (allIncluded) ElectricCyanGlow else CrispWhite,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatSongCountLabel(playlist.songCount),
                                            color = SlateLight.copy(alpha = 0.72f),
                                            fontSize = 11.5.sp
                                        )
                                    }

                                    when {
                                        allIncluded -> {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(ElectricCyanGlow.copy(alpha = 0.16f))
                                                    .border(0.75.dp, ElectricCyanGlow.copy(alpha = 0.50f), RoundedCornerShape(50))
                                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = ElectricCyanGlow,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "Added",
                                                    color = ElectricCyanGlow,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        alreadyCount > 0 -> {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(Color.White.copy(alpha = 0.10f))
                                                    .border(0.75.dp, DefaultGlassBorderBrush, RoundedCornerShape(50))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "$alreadyCount/$targetCount added",
                                                    color = SlateLight,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No other playlists yet. Tap above to create your first one.",
                        color = SlateLight.copy(alpha = 0.68f),
                        fontSize = 12.5.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSongsToPlaylistSheet(
    playlist: PlaylistRecord,
    allSongs: List<AudioTrack>,
    trackBackgrounds: Map<Long, TrackBackgroundEntity> = emptyMap(),
    onAddSelected: (List<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    var selectedIds by remember(playlist.id) { mutableStateOf(emptySet<Long>()) }

    val existingTrackIds = playlist.trackIdSet
    val visibleSongs = remember(allSongs, query) {
        val trimmed = query.trim()
        val sorted = allSongs.sortedBy { it.title.lowercase() }
        if (trimmed.isEmpty()) {
            sorted
        } else {
            sorted.filter { track ->
                track.title.contains(trimmed, ignoreCase = true) ||
                    track.artist.contains(trimmed, ignoreCase = true) ||
                    track.album.contains(trimmed, ignoreCase = true)
            }
        }
    }

    val selectableVisibleIds = remember(visibleSongs, existingTrackIds) {
        visibleSongs.asSequence()
            .filter { it.id !in existingTrackIds }
            .map { it.id }
            .toList()
    }
    val allVisibleSelected = selectableVisibleIds.isNotEmpty() &&
        selectableVisibleIds.all { it in selectedIds }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = MidnightDeepest.copy(alpha = 0.60f),
        dragHandle = null
    ) {
        CrystalGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            shape = RoundedCornerShape(28.dp),
            isSelected = true,
            elevationLevel = 0.58f,
            tintColor = Color(0xFF060E22),
            minTintAlpha = 0.60f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = false,
            maxBlurRadiusDp = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.34f))
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Header: Title + live selected count badge + Close.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Add Songs",
                            color = CrispWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "to ${playlist.name}",
                            color = ElectricCyanGlow.copy(alpha = 0.90f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Live selected count badge.
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selectedIds.isNotEmpty()) ElectricCyanGlow.copy(alpha = 0.22f)
                                else Color.White.copy(alpha = 0.08f)
                            )
                            .border(
                                width = 0.9.dp,
                                brush = if (selectedIds.isNotEmpty()) SelectedGlassBorderBrush else DefaultGlassBorderBrush,
                                shape = RoundedCornerShape(50)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${selectedIds.size} selected",
                            color = if (selectedIds.isNotEmpty()) ElectricCyanGlow else SlateLight,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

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

                Spacer(modifier = Modifier.height(12.dp))

                // Search bar + prominent 1-click Select All / Deselect All crystal pill button.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(
                                width = 0.9.dp,
                                brush = if (query.isNotEmpty()) SelectedGlassBorderBrush else DefaultGlassBorderBrush,
                                shape = RoundedCornerShape(50)
                            )
                            .padding(start = 12.dp, end = if (query.isNotEmpty()) 4.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = if (query.isNotEmpty()) ElectricCyanGlow else SlateLight.copy(alpha = 0.78f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search songs (${visibleSongs.size})",
                                    color = SlateLight.copy(alpha = 0.62f),
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = CrispWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(ElectricCyanGlow),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (query.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .crystalGlassInteractive(
                                        shape = CircleShape,
                                        pressedScale = 1.12f,
                                        onClick = { query = "" }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_clear_search),
                                    tint = CrispWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    SelectAllCrystalPill(
                        allSelected = allVisibleSelected,
                        enabled = selectableVisibleIds.isNotEmpty(),
                        compact = true,
                        onToggle = {
                            selectedIds = if (allVisibleSelected) {
                                selectedIds - selectableVisibleIds.toSet()
                            } else {
                                selectedIds + selectableVisibleIds
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                // Song checklist.
                if (visibleSongs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (allSongs.isEmpty()) "No songs scanned yet" else "No matching songs",
                            color = SlateLight.copy(alpha = 0.72f),
                            fontSize = 13.5.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        items(
                            items = visibleSongs,
                            key = { it.id },
                            contentType = { "song" }
                        ) { track ->
                            val alreadyInPlaylist = track.id in existingTrackIds
                            val isChecked = alreadyInPlaylist || track.id in selectedIds

                            CrystalGlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(15.dp),
                                isSelected = !alreadyInPlaylist && isChecked,
                                elevationLevel = if (!alreadyInPlaylist && isChecked) 0.14f else 0.0f,
                                enableFrost = false,
                                enabled = !alreadyInPlaylist,
                                onClick = {
                                    selectedIds = if (track.id in selectedIds) {
                                        selectedIds - track.id
                                    } else {
                                        selectedIds + track.id
                                    }
                                },
                                pressedScale = 1.02f
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GlassSelectionCheckbox(
                                        checked = isChecked,
                                        enabled = !alreadyInPlaylist,
                                        size = 22.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    val customBg = trackBackgrounds[track.id]
                                    AlbumArtThumbnail(
                                        albumArtUri = track.albumArtUri,
                                        contentDescription = track.album,
                                        size = 42.dp,
                                        cornerRadius = 10.dp,
                                        customImagePath = customBg?.imagePath,
                                        customImageVersion = customBg?.updatedAt ?: 0L,
                                        decodeSizePx = 96,
                                        enableCrossfade = false
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            color = when {
                                                alreadyInPlaylist -> SlateLight.copy(alpha = 0.52f)
                                                isChecked -> ElectricCyanGlow
                                                else -> CrispWhite
                                            },
                                            fontSize = 13.5.sp,
                                            fontWeight = if (isChecked && !alreadyInPlaylist) FontWeight.Bold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${formatDuration(track.duration)}  •  ${track.artist}",
                                            color = SlateLight.copy(alpha = if (alreadyInPlaylist) 0.42f else 0.68f),
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (alreadyInPlaylist) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(Color.White.copy(alpha = 0.08f))
                                                .border(0.75.dp, DefaultGlassBorderBrush, RoundedCornerShape(50))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "Added",
                                                color = SlateLight.copy(alpha = 0.72f),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Bottom pinned confirm bar.
                PrimaryCrystalButton(
                    label = if (selectedIds.isEmpty()) "Select songs to add" else "Add (${selectedIds.size})",
                    enabled = selectedIds.isNotEmpty(),
                    onClick = { onAddSelected(selectedIds.toList()) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
