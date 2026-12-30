package com.pointerplay.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.pointerplay.music.R
import com.pointerplay.music.data.local.TrackBackgroundEntity
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.data.model.PlaylistRecord
import com.pointerplay.music.data.model.SortOrder
import com.pointerplay.music.ui.components.AddSongsToPlaylistSheet
import com.pointerplay.music.ui.components.CrystalGlassSurface
import com.pointerplay.music.ui.components.FastScrollLetterBubble
import com.pointerplay.music.ui.components.FastScrollRail
import com.pointerplay.music.ui.components.FloatingSelectionBar
import com.pointerplay.music.ui.components.PlaylistArtworkPreview
import com.pointerplay.music.ui.components.PrimaryCrystalButton
import com.pointerplay.music.ui.components.SongListItem
import com.pointerplay.music.ui.components.TrackDetailsSheet
import com.pointerplay.music.ui.components.rememberTrackDragDropState
import com.pointerplay.music.ui.components.trackDragHandle
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.ErrorCoral
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.ui.util.formatSongCountLabel
import com.pointerplay.music.ui.util.formatTotalDuration
import kotlinx.coroutines.launch

@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistRecord,
    allSongs: List<AudioTrack>,
    currentTrackId: Long?,
    isMiniPlayerVisible: Boolean,
    trackBackgrounds: Map<Long, TrackBackgroundEntity>,
    onBack: () -> Unit,
    onPlayAll: (PlaylistRecord) -> Unit,
    onShufflePlay: (PlaylistRecord) -> Unit,
    onTrackClick: (AudioTrack, PlaylistRecord) -> Unit,
    onAddTracks: (Long, List<Long>) -> Unit,
    onRemoveTracks: (Long, List<Long>) -> Unit,
    onReorderTracks: (Long, List<Long>) -> Unit,
    onMoveTrackToTop: (Long, Long) -> Unit,
    onMoveTrackToBottom: (Long, Long) -> Unit,
    onSortModeChange: (Long, SortOrder) -> Unit,
    onRenameClick: (PlaylistRecord) -> Unit,
    onDeleteClick: (PlaylistRecord) -> Unit,
    onAddTrackToAnotherPlaylist: (AudioTrack) -> Unit,
    onSetSongBackground: (AudioTrack) -> Unit,
    onRemoveSongBackground: (AudioTrack) -> Unit,
    onTrimTrack: (AudioTrack) -> Unit,
    onRenameTrack: (AudioTrack) -> Unit,
    onDeleteTrack: (AudioTrack) -> Unit,
    onSetAsRingtone: (AudioTrack) -> Unit,
    onShareTrack: (AudioTrack) -> Unit,
    onShowSongInfo: (AudioTrack) -> Unit,
    onMultiSelectChanged: (Boolean) -> Unit,
    onAddSongsSheetVisibleChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showHeaderMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showAddSongsSheet by remember { mutableStateOf(false) }
    var detailsTrack by remember { mutableStateOf<AudioTrack?>(null) }

    var isMultiSelectMode by remember(playlist.id) { mutableStateOf(false) }
    var selectedTrackIds by remember(playlist.id) { mutableStateOf(emptySet<Long>()) }

    LaunchedEffect(isMultiSelectMode) {
        onMultiSelectChanged(isMultiSelectMode)
    }
    LaunchedEffect(showAddSongsSheet) {
        onAddSongsSheetVisibleChanged(showAddSongsSheet)
    }
    DisposableEffect(Unit) {
        onDispose {
            onMultiSelectChanged(false)
            onAddSongsSheetVisibleChanged(false)
        }
    }

    val listBottomPadding = navBarBottom + when {
        isMultiSelectMode -> 130.dp
        isMiniPlayerVisible -> 122.dp
        else -> 28.dp
    }

    var activeRailSymbol by remember { mutableStateOf<String?>(null) }
    var activeRailFraction by remember { mutableFloatStateOf(0.5f) }
    var lastRailScrollIndex by remember { mutableIntStateOf(-1) }

    // Keep selection synced if playlist tracks are removed/deleted externally.
    val visibleIdSet = remember(playlist.tracks) { playlist.tracks.map { it.id }.toSet() }
    val activeSelectedIds = remember(selectedTrackIds, visibleIdSet) {
        selectedTrackIds.intersect(visibleIdSet)
    }
    val allVisibleSelected = playlist.tracks.isNotEmpty() &&
        activeSelectedIds.size == playlist.tracks.size

    val showDragHandles = playlist.sortMode == SortOrder.CUSTOM_ORDER && !isMultiSelectMode
    val showFastScroll = playlist.sortMode.isAlphabetical && !isMultiSelectMode && playlist.tracks.isNotEmpty()

    val dragDropState = rememberTrackDragDropState(
        lazyListState = listState,
        tracks = playlist.tracks,
        bottomClearanceDp = listBottomPadding.value,
        onOrderCommitted = { orderedIds ->
            onReorderTracks(playlist.id, orderedIds)
        }
    )

    BackHandler {
        if (isMultiSelectMode) {
            isMultiSelectMode = false
            selectedTrackIds = emptySet()
        } else {
            onBack()
        }
    }

    val popupOffsetY = with(density) { 44.dp.roundToPx() }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top frosted header bar.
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
                            onClick = {
                                if (isMultiSelectMode) {
                                    isMultiSelectMode = false
                                    selectedTrackIds = emptySet()
                                } else {
                                    onBack()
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
                            Text(
                                text = playlist.name,
                                color = CrispWhite,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val durationSuffix = if (playlist.songCount > 0) {
                                "  •  ${formatTotalDuration(playlist.totalDurationMs)}"
                            } else {
                                ""
                            }
                            Text(
                                text = "${formatSongCountLabel(playlist.songCount)}$durationSuffix",
                                color = ElectricCyanGlow.copy(alpha = 0.88f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Box {
                            CrystalGlassSurface(
                                modifier = Modifier.size(40.dp),
                                shape = CircleShape,
                                elevationLevel = 0.20f,
                                enableFrost = false,
                                contentAlignment = Alignment.Center,
                                onClick = { showHeaderMenu = true },
                                pressedScale = 1.09f
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.action_more_options),
                                        tint = CrispWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            if (showHeaderMenu) {
                                Popup(
                                    alignment = Alignment.TopEnd,
                                    offset = IntOffset(0, popupOffsetY),
                                    onDismissRequest = { showHeaderMenu = false },
                                    properties = PopupProperties(focusable = true)
                                ) {
                                    CrystalGlassSurface(
                                        modifier = Modifier.width(188.dp),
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
                                            DetailHeaderMenuItem(
                                                icon = Icons.Rounded.Edit,
                                                label = "Rename Playlist",
                                                onClick = {
                                                    showHeaderMenu = false
                                                    onRenameClick(playlist)
                                                }
                                            )
                                            DetailHeaderMenuItem(
                                                icon = Icons.Rounded.DeleteOutline,
                                                label = "Delete Playlist",
                                                tint = ErrorCoral,
                                                onClick = {
                                                    showHeaderMenu = false
                                                    onDeleteClick(playlist)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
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

            // Hero header card: Artwork + Play All / Shuffle / + Add Songs.
            CrystalGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp),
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
                        val heroArtworkRefs = remember(playlist.tracks, trackBackgrounds) {
                            playlist.resolveArtworkRefs(trackBackgrounds)
                        }
                        PlaylistArtworkPreview(
                            artworkRefs = heroArtworkRefs,
                            contentDescription = playlist.name,
                            size = 66.dp,
                            cornerRadius = 16.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = playlist.name,
                                color = CrispWhite,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (playlist.songCount == 0) {
                                    "Empty playlist"
                                } else {
                                    "${formatSongCountLabel(playlist.songCount)}  •  ${formatTotalDuration(playlist.totalDurationMs)}"
                                },
                                color = ElectricCyanGlow.copy(alpha = 0.90f),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PrimaryCrystalButton(
                            label = "Play All",
                            icon = Icons.Rounded.PlayArrow,
                            enabled = playlist.tracks.isNotEmpty(),
                            onClick = { onPlayAll(playlist) },
                            modifier = Modifier.weight(1f)
                        )

                        CrystalGlassSurface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            elevationLevel = 0.14f,
                            enableFrost = false,
                            enabled = playlist.tracks.isNotEmpty(),
                            onClick = { onShufflePlay(playlist) },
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
                                    tint = if (playlist.tracks.isNotEmpty()) ElectricCyanGlow else SlateLight.copy(alpha = 0.42f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Shuffle",
                                    color = if (playlist.tracks.isNotEmpty()) CrispWhite else SlateLight.copy(alpha = 0.42f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        CrystalGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            isSelected = true,
                            elevationLevel = 0.18f,
                            enableFrost = false,
                            onClick = { showAddSongsSheet = true },
                            pressedScale = 1.06f
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = ElectricCyanGlow,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Add",
                                    color = CrispWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Sort / Reorder / Select toolbar row.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    CrystalGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(50),
                        isSelected = showSortMenu,
                        elevationLevel = 0.10f,
                        enableFrost = false,
                        onClick = { showSortMenu = true },
                        pressedScale = 1.04f
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = null,
                                tint = ElectricCyanGlow,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = playlist.sortMode.label,
                                color = CrispWhite,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (showSortMenu) {
                        Popup(
                            alignment = Alignment.TopStart,
                            offset = IntOffset(0, popupOffsetY),
                            onDismissRequest = { showSortMenu = false },
                            properties = PopupProperties(focusable = true)
                        ) {
                            CrystalGlassSurface(
                                modifier = Modifier.width(246.dp),
                                shape = RoundedCornerShape(22.dp),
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
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "PLAYLIST SORT ORDER",
                                        color = ElectricCyanGlow,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.9.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                    SortOrder.entries.forEach { order ->
                                        val selected = order == playlist.sortMode
                                        CrystalGlassSurface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(13.dp),
                                            isSelected = selected,
                                            elevationLevel = if (selected) 0.14f else 0.0f,
                                            enableFrost = false,
                                            onClick = {
                                                onSortModeChange(playlist.id, order)
                                                showSortMenu = false
                                            },
                                            pressedScale = 1.04f,
                                            selectedScale = 1.02f
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = order.label,
                                                    color = if (selected) CrispWhite else SlateLight,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = ElectricCyanGlow,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Reorder toggle pill (switches to Custom Order drag-and-drop mode).
                val isReorderActive = playlist.sortMode == SortOrder.CUSTOM_ORDER
                CrystalGlassSurface(
                    shape = RoundedCornerShape(50),
                    isSelected = isReorderActive,
                    elevationLevel = if (isReorderActive) 0.20f else 0.10f,
                    enableFrost = false,
                    onClick = {
                        val next = if (isReorderActive) SortOrder.TITLE_ASC else SortOrder.CUSTOM_ORDER
                        onSortModeChange(playlist.id, next)
                    },
                    pressedScale = 1.06f,
                    selectedScale = 1.03f
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = null,
                            tint = if (isReorderActive) ElectricCyanGlow else SlateLight,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Reorder",
                            color = if (isReorderActive) CrispWhite else SlateLight,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (playlist.tracks.isNotEmpty()) {
                    CrystalGlassSurface(
                        shape = RoundedCornerShape(50),
                        isSelected = isMultiSelectMode,
                        elevationLevel = if (isMultiSelectMode) 0.20f else 0.10f,
                        enableFrost = false,
                        onClick = {
                            if (isMultiSelectMode) {
                                isMultiSelectMode = false
                                selectedTrackIds = emptySet()
                            } else {
                                isMultiSelectMode = true
                                selectedTrackIds = emptySet()
                            }
                        },
                        pressedScale = 1.06f,
                        selectedScale = 1.03f
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = null,
                                tint = if (isMultiSelectMode) ElectricCyanGlow else SlateLight,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Select",
                                color = if (isMultiSelectMode) CrispWhite else SlateLight,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Songs list or empty playlist state.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (playlist.tracks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 24.dp, end = 24.dp, bottom = navBarBottom + 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CrystalGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            elevationLevel = 0.12f,
                            enableFrost = true,
                            enableHardwareBlur = true,
                            useRootAlignment = true,
                            maxBlurRadiusDp = 20.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No songs in this playlist yet",
                                    color = CrispWhite,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tap below to add songs with 1-click Select All.",
                                    color = SlateLight.copy(alpha = 0.78f),
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                PrimaryCrystalButton(
                                    label = stringResource(R.string.action_add_songs),
                                    icon = Icons.Rounded.Add,
                                    onClick = { showAddSongsSheet = true }
                                )
                            }
                        }
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val usableRailHeight = (maxHeight - listBottomPadding - 8.dp)
                            .coerceAtLeast(66.dp)
                        val bubbleOffsetY = ((usableRailHeight - 66.dp) * activeRailFraction)
                            .coerceAtLeast(4.dp)

                        val tracksToRender = if (dragDropState.displayTracks.isNotEmpty() || dragDropState.isDragging) {
                            dragDropState.displayTracks
                        } else {
                            playlist.tracks
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = if (showFastScroll) 44.dp else 14.dp,
                                top = 2.dp,
                                bottom = listBottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            items(
                                items = tracksToRender,
                                key = { it.id },
                                contentType = { "song" }
                            ) { track ->
                                val isDragging = dragDropState.draggingTrackId == track.id
                                val isChecked = track.id in activeSelectedIds
                                val customBg = trackBackgrounds[track.id]

                                SongListItem(
                                    track = track,
                                    isSelected = track.id == currentTrackId,
                                    isMultiSelectMode = isMultiSelectMode,
                                    isChecked = isChecked,
                                    showDragHandle = showDragHandles,
                                    isDragging = isDragging,
                                    customImagePath = customBg?.imagePath,
                                    customImageVersion = customBg?.updatedAt ?: 0L,
                                    dragHandleModifier = Modifier.trackDragHandle(
                                        state = dragDropState,
                                        trackId = track.id,
                                        enabled = showDragHandles
                                    ),
                                    onClick = {
                                        if (isMultiSelectMode) {
                                            selectedTrackIds = if (track.id in selectedTrackIds) {
                                                selectedTrackIds - track.id
                                            } else {
                                                selectedTrackIds + track.id
                                            }
                                        } else {
                                            onTrackClick(track, playlist)
                                        }
                                    },
                                    onLongClick = {
                                        if (!isMultiSelectMode) {
                                            isMultiSelectMode = true
                                            selectedTrackIds = setOf(track.id)
                                        }
                                    },
                                    onMoreClick = { detailsTrack = track },
                                    modifier = Modifier
                                        .then(if (showDragHandles && !isDragging) Modifier.animateItem() else Modifier)
                                        .then(
                                            if (isDragging) {
                                                Modifier.graphicsLayer {
                                                    translationY = dragDropState.translationYFor(track.id)
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                )
                            }
                        }

                        if (showFastScroll) {
                            FastScrollRail(
                                onSymbolSelected = { symbol ->
                                    val targetIndex = if (symbol == "△") {
                                        0
                                    } else {
                                        playlist.tracks.indexOfFirst { track ->
                                            track.title.trimStart()
                                                .startsWith(symbol, ignoreCase = true)
                                        }
                                    }
                                    if (targetIndex >= 0 && targetIndex != lastRailScrollIndex) {
                                        lastRailScrollIndex = targetIndex
                                        coroutineScope.launch {
                                            listState.scrollToItem(targetIndex)
                                        }
                                    }
                                },
                                onActiveSymbolChanged = { symbol, fraction ->
                                    activeRailSymbol = symbol
                                    activeRailFraction = fraction
                                    if (symbol == null) {
                                        lastRailScrollIndex = -1
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(
                                        top = 2.dp,
                                        end = 8.dp,
                                        bottom = listBottomPadding
                                    )
                            )

                            FastScrollLetterBubble(
                                symbol = activeRailSymbol,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(end = 48.dp)
                                    .offset(y = bubbleOffsetY)
                            )
                        }
                    }
                }
            }
        }

        // Bottom scrim + floating Multi-Select bar.
        AnimatedVisibility(
            visible = isMultiSelectMode,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 12.dp, end = 12.dp, bottom = navBarBottom + 12.dp)
        ) {
            FloatingSelectionBar(
                selectedCount = activeSelectedIds.size,
                allVisibleSelected = allVisibleSelected,
                hasVisibleItems = playlist.tracks.isNotEmpty(),
                primaryActionLabel = "Remove",
                isDestructiveAction = true,
                onToggleSelectAll = {
                    selectedTrackIds = if (allVisibleSelected) {
                        emptySet()
                    } else {
                        visibleIdSet
                    }
                },
                onPrimaryAction = {
                    if (activeSelectedIds.isNotEmpty()) {
                        onRemoveTracks(playlist.id, activeSelectedIds.toList())
                        isMultiSelectMode = false
                        selectedTrackIds = emptySet()
                    }
                },
                onClose = {
                    isMultiSelectMode = false
                    selectedTrackIds = emptySet()
                }
            )
        }
    }

    if (showAddSongsSheet) {
        AddSongsToPlaylistSheet(
            playlist = playlist,
            allSongs = allSongs,
            trackBackgrounds = trackBackgrounds,
            onAddSelected = { ids ->
                onAddTracks(playlist.id, ids)
                showAddSongsSheet = false
            },
            onDismiss = { showAddSongsSheet = false }
        )
    }

    detailsTrack?.let { track ->
        val hasCustomBg = track.id in trackBackgrounds.keys
        TrackDetailsSheet(
            track = track,
            onDismiss = { detailsTrack = null },
            onAddToPlaylist = {
                detailsTrack = null
                onAddTrackToAnotherPlaylist(track)
            },
            onStartMultiSelect = {
                detailsTrack = null
                isMultiSelectMode = true
                selectedTrackIds = setOf(track.id)
            },
            onMoveToTop = {
                detailsTrack = null
                onMoveTrackToTop(playlist.id, track.id)
            },
            onMoveToBottom = {
                detailsTrack = null
                onMoveTrackToBottom(playlist.id, track.id)
            },
            onRemoveFromPlaylist = {
                detailsTrack = null
                onRemoveTracks(playlist.id, listOf(track.id))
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

@Composable
private fun DetailHeaderMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = CrispWhite,
    onClick: () -> Unit
) {
    CrystalGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(13.dp),
        elevationLevel = 0.0f,
        enableFrost = false,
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
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = tint,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
