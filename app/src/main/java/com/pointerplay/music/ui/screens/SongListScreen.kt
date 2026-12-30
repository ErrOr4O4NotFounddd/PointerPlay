package com.pointerplay.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pointerplay.music.R
import com.pointerplay.music.data.model.AlbumGroup
import com.pointerplay.music.data.model.ArtistGroup
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.data.model.LibraryTab
import com.pointerplay.music.data.model.PlaylistRecord
import com.pointerplay.music.data.model.SortOrder
import com.pointerplay.music.ui.components.AlbumsGrid
import com.pointerplay.music.ui.components.ArtistsList
import com.pointerplay.music.ui.components.CrystalGlassSurface
import com.pointerplay.music.ui.components.FastScrollLetterBubble
import com.pointerplay.music.ui.components.FastScrollRail
import com.pointerplay.music.ui.components.FloatingMiniPlayer
import com.pointerplay.music.ui.components.FloatingSelectionBar
import com.pointerplay.music.ui.components.GroupedSongsSheet
import com.pointerplay.music.ui.components.InlineActionBar
import com.pointerplay.music.ui.components.LibraryTopBar
import com.pointerplay.music.ui.components.PlaylistTabContent
import com.pointerplay.music.ui.components.SelectedGlassBorderBrush
import com.pointerplay.music.ui.components.SongListItem
import com.pointerplay.music.ui.components.TrackDetailsSheet
import com.pointerplay.music.ui.components.crystalGlassInteractive
import com.pointerplay.music.ui.components.rememberTrackDragDropState
import com.pointerplay.music.ui.components.trackDragHandle
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.ErrorCoral
import com.pointerplay.music.ui.theme.IceBlue
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.viewmodel.SongListUiState
import kotlinx.coroutines.launch

@Composable
fun SongListScreen(
    uiState: SongListUiState,
    isSettingsOpen: Boolean,
    onTabSelected: (LibraryTab) -> Unit,
    onSettingsClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleHideShortAudio: () -> Unit,
    onToggleHideRecordings: () -> Unit,
    onShowAllAudio: () -> Unit,
    onSortOrderSelected: (SortOrder) -> Unit,
    onRescanClick: () -> Unit,
    onTrackSelected: (AudioTrack, List<AudioTrack>) -> Unit,
    onShuffleAndPlay: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onCustomOrderCommitted: (List<Long>) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onOpenPlaylist: (PlaylistRecord) -> Unit,
    onPlayPlaylist: (PlaylistRecord) -> Unit,
    onShufflePlaylist: (PlaylistRecord) -> Unit,
    onRenamePlaylistClick: (PlaylistRecord) -> Unit,
    onDeletePlaylistClick: (PlaylistRecord) -> Unit,
    onAddTracksToPlaylistRequest: (List<Long>, (() -> Unit)?) -> Unit,
    modifier: Modifier = Modifier
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPadding = navBarBottom + 122.dp
    val miniPlayerBottomPadding = navBarBottom + 10.dp

    val songListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var activeRailSymbol by remember { mutableStateOf<String?>(null) }
    var activeRailFraction by remember { mutableFloatStateOf(0.5f) }
    var detailsTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var detailsFromSongsTab by remember { mutableStateOf(false) }
    var openedAlbum by remember { mutableStateOf<AlbumGroup?>(null) }
    var openedArtist by remember { mutableStateOf<ArtistGroup?>(null) }

    var isMultiSelectMode by remember { mutableStateOf(false) }
    var selectedTrackIds by remember { mutableStateOf(emptySet<Long>()) }

    val visibleSongIdSet = remember(uiState.filteredSongs) {
        uiState.filteredSongs.map { it.id }.toSet()
    }
    val activeSelectedIds = remember(selectedTrackIds, visibleSongIdSet) {
        selectedTrackIds.intersect(visibleSongIdSet)
    }
    val allVisibleSelected = uiState.filteredSongs.isNotEmpty() &&
        activeSelectedIds.size == uiState.filteredSongs.size
    val showSongMultiSelectBar = isMultiSelectMode && uiState.selectedTab == LibraryTab.SONGS

    val dragDropState = rememberTrackDragDropState(
        lazyListState = songListState,
        tracks = uiState.filteredSongs,
        bottomClearanceDp = navBarBottom.value + 122f,
        onOrderCommitted = onCustomOrderCommitted
    )

    BackHandler(enabled = showSongMultiSelectBar) {
        isMultiSelectMode = false
        selectedTrackIds = emptySet()
    }

    val playback = uiState.playback
    val currentTrackId = playback.currentTrack?.id

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top frosted glass header extending behind status bar.
            LibraryTopBar(
                selectedTab = uiState.selectedTab,
                isSettingsOpen = isSettingsOpen,
                onTabSelected = { tab ->
                    if (tab != LibraryTab.SONGS && isMultiSelectMode) {
                        isMultiSelectMode = false
                        selectedTrackIds = emptySet()
                    }
                    onTabSelected(tab)
                },
                onSettingsClick = onSettingsClick
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Inline glass search pill + quick action crystal buttons.
            InlineActionBar(
                activeTab = uiState.selectedTab,
                activeCount = uiState.activeTabCount,
                searchQuery = uiState.searchQuery,
                hideShortAudio = uiState.hideShortAudio,
                hiddenShortCount = uiState.hiddenShortCount,
                hideRecordings = uiState.hideRecordings,
                hiddenRecordingsCount = uiState.hiddenRecordingsCount,
                sortOrder = uiState.sortOrder,
                isLoading = uiState.isLoading,
                onSearchQueryChange = onSearchQueryChange,
                onRescanClick = onRescanClick,
                onToggleHideShortAudio = onToggleHideShortAudio,
                onToggleHideRecordings = onToggleHideRecordings,
                onShuffleClick = onShuffleAndPlay,
                onSortOrderSelected = onSortOrderSelected,
                modifier = Modifier.padding(horizontal = 10.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 3. Active tab content region with smooth crystal crossfade.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    uiState.isLoading && !uiState.hasScannedOnce -> {
                        LoadingState(bottomPadding = listBottomPadding)
                    }

                    uiState.errorMessage != null && uiState.allSongs.isEmpty() -> {
                        GlassStateCard(
                            icon = Icons.Rounded.ErrorOutline,
                            iconTint = ErrorCoral,
                            title = stringResource(R.string.error_scan_title),
                            subtitle = uiState.errorMessage,
                            actionLabel = stringResource(R.string.action_try_again),
                            onAction = onRescanClick,
                            bottomPadding = listBottomPadding
                        )
                    }

                    else -> {
                        AnimatedContent(
                            targetState = uiState.selectedTab,
                            transitionSpec = {
                                (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.985f))
                                    .togetherWith(fadeOut(tween(150)))
                            },
                            label = "libraryTabTransition"
                        ) { tab ->
                            when {
                                tab == LibraryTab.PLAYLIST -> {
                                    PlaylistTabContent(
                                        playlists = uiState.filteredPlaylists,
                                        totalPlaylistCount = uiState.playlists.size,
                                        searchQuery = uiState.searchQuery,
                                        bottomPadding = listBottomPadding,
                                        onCreatePlaylistClick = onCreatePlaylistClick,
                                        onPlaylistClick = onOpenPlaylist,
                                        onPlayPlaylist = onPlayPlaylist,
                                        onShufflePlaylist = onShufflePlaylist,
                                        onRenamePlaylistClick = onRenamePlaylistClick,
                                        onDeletePlaylistClick = onDeletePlaylistClick,
                                        onClearSearch = { onSearchQueryChange("") }
                                    )
                                }

                                uiState.filteredSongs.isEmpty() -> {
                                    EmptyLibraryState(
                                        uiState = uiState,
                                        onClearSearch = { onSearchQueryChange("") },
                                        onShowAllAudio = onShowAllAudio,
                                        onRescan = onRescanClick,
                                        bottomPadding = listBottomPadding
                                    )
                                }

                                tab == LibraryTab.SONGS -> {
                                    val showFastScroll = uiState.sortOrder.isAlphabetical && !isMultiSelectMode
                                    val showDragHandles = uiState.sortOrder == SortOrder.CUSTOM_ORDER && !isMultiSelectMode
                                    val songsToRender = if (dragDropState.displayTracks.isNotEmpty() || dragDropState.isDragging) {
                                        dragDropState.displayTracks
                                    } else {
                                        uiState.filteredSongs
                                    }

                                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                        val usableRailHeight = (maxHeight - listBottomPadding - 8.dp)
                                            .coerceAtLeast(66.dp)
                                        val bubbleOffsetY = ((usableRailHeight - 66.dp) * activeRailFraction)
                                            .coerceAtLeast(4.dp)

                                        LazyColumn(
                                            state = songListState,
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(
                                                start = 14.dp,
                                                end = if (showFastScroll) 44.dp else 14.dp,
                                                top = 6.dp,
                                                bottom = listBottomPadding
                                            ),
                                            verticalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            items(
                                                items = songsToRender,
                                                key = { it.id }
                                            ) { track ->
                                                val isDragging = dragDropState.draggingTrackId == track.id
                                                val isChecked = track.id in activeSelectedIds

                                                SongListItem(
                                                    track = track,
                                                    isSelected = track.id == currentTrackId,
                                                    isMultiSelectMode = isMultiSelectMode,
                                                    isChecked = isChecked,
                                                    showDragHandle = showDragHandles,
                                                    isDragging = isDragging,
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
                                                            onTrackSelected(track, uiState.filteredSongs)
                                                        }
                                                    },
                                                    onLongClick = {
                                                        if (!isMultiSelectMode) {
                                                            isMultiSelectMode = true
                                                            selectedTrackIds = setOf(track.id)
                                                        }
                                                    },
                                                    onMoreClick = {
                                                        detailsFromSongsTab = true
                                                        detailsTrack = track
                                                    },
                                                    modifier = Modifier
                                                        .then(if (!isDragging) Modifier.animateItem() else Modifier)
                                                        .graphicsLayer {
                                                            translationY = dragDropState.translationYFor(track.id)
                                                        }
                                                )
                                            }
                                        }

                                        if (showFastScroll) {
                                            FastScrollRail(
                                                onSymbolSelected = { symbol ->
                                                    val targetIndex = if (symbol == "△") {
                                                        0
                                                    } else {
                                                        uiState.filteredSongs.indexOfFirst { track ->
                                                            track.title.trimStart()
                                                                .startsWith(symbol, ignoreCase = true)
                                                        }
                                                    }
                                                    if (targetIndex >= 0) {
                                                        coroutineScope.launch {
                                                            songListState.scrollToItem(targetIndex)
                                                        }
                                                    }
                                                },
                                                onActiveSymbolChanged = { symbol, fraction ->
                                                    activeRailSymbol = symbol
                                                    activeRailFraction = fraction
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.CenterEnd)
                                                    .padding(
                                                        top = 6.dp,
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

                                tab == LibraryTab.ALBUMS -> {
                                    AlbumsGrid(
                                        albums = uiState.albums,
                                        selectedAlbumKey = openedAlbum?.key,
                                        bottomPadding = listBottomPadding,
                                        onAlbumClick = { openedAlbum = it }
                                    )
                                }

                                tab == LibraryTab.ARTISTS -> {
                                    ArtistsList(
                                        artists = uiState.artists,
                                        selectedArtistName = openedArtist?.name,
                                        bottomPadding = listBottomPadding,
                                        onArtistClick = { openedArtist = it }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subtle bottom fade scrim so scrolling rows dissolve smoothly beneath the Mini-Player dock.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(navBarBottom + 126.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.38f to MidnightDeepest.copy(alpha = 0.52f),
                            0.72f to MidnightDeepest.copy(alpha = 0.86f),
                            1.0f to MidnightDeepest.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        // 4. Floating docked ultra-transparent glass mini-player capsule (hidden during Multi-Select).
        AnimatedVisibility(
            visible = !showSongMultiSelectBar,
            enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut(tween(140)) + slideOutVertically(targetOffsetY = { it / 2 }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 12.dp, end = 12.dp, bottom = miniPlayerBottomPadding)
        ) {
            FloatingMiniPlayer(
                currentTrack = playback.currentTrack,
                nextTrack = playback.nextTrack,
                isPlaying = playback.isPlaying,
                progressFraction = playback.progressFraction,
                queueIndex = playback.queueIndex,
                queueSize = playback.queueSize,
                canStartPlayback = uiState.filteredSongs.isNotEmpty(),
                onPreviousClick = onPreviousClick,
                onPlayPauseClick = onTogglePlayPause,
                onNextClick = onNextClick,
                onBarClick = onOpenNowPlaying
            )
        }

        // Floating Liquid Glass Multi-Select action bar in SONGS tab.
        AnimatedVisibility(
            visible = showSongMultiSelectBar,
            enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut(tween(140)) + slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 12.dp, end = 12.dp, bottom = miniPlayerBottomPadding)
        ) {
            FloatingSelectionBar(
                selectedCount = activeSelectedIds.size,
                allVisibleSelected = allVisibleSelected,
                hasVisibleItems = uiState.filteredSongs.isNotEmpty(),
                primaryActionLabel = stringResource(R.string.action_add_to_playlist),
                onToggleSelectAll = {
                    selectedTrackIds = if (allVisibleSelected) {
                        emptySet()
                    } else {
                        visibleSongIdSet
                    }
                },
                onPrimaryAction = {
                    if (activeSelectedIds.isNotEmpty()) {
                        onAddTracksToPlaylistRequest(activeSelectedIds.toList()) {
                            isMultiSelectMode = false
                            selectedTrackIds = emptySet()
                        }
                    }
                },
                onClose = {
                    isMultiSelectMode = false
                    selectedTrackIds = emptySet()
                }
            )
        }
    }

    // Track overflow details, Add to Playlist, Multi-Select & coming-soon tools glass bottom sheet.
    detailsTrack?.let { track ->
        TrackDetailsSheet(
            track = track,
            onDismiss = { detailsTrack = null },
            onAddToPlaylist = {
                detailsTrack = null
                onAddTracksToPlaylistRequest(listOf(track.id), null)
            },
            onStartMultiSelect = if (detailsFromSongsTab) {
                {
                    detailsTrack = null
                    isMultiSelectMode = true
                    selectedTrackIds = setOf(track.id)
                }
            } else {
                null
            }
        )
    }

    // Filtered songs sheet for a tapped Album card (uses album's songs as active queue).
    openedAlbum?.let { album ->
        GroupedSongsSheet(
            title = album.name,
            subtitle = album.artist,
            albumArtUri = album.albumArtUri,
            songs = album.songs,
            selectedTrackId = currentTrackId,
            onSongClick = { track -> onTrackSelected(track, album.songs) },
            onSongMoreClick = { track ->
                detailsFromSongsTab = false
                detailsTrack = track
            },
            onDismiss = { openedAlbum = null }
        )
    }

    // Filtered songs sheet for a tapped Artist row (uses artist's songs as active queue).
    openedArtist?.let { artist ->
        GroupedSongsSheet(
            title = artist.name,
            subtitle = if (artist.albumCount == 1) "1 album" else "${artist.albumCount} albums",
            albumArtUri = artist.albumArtUri,
            songs = artist.songs,
            selectedTrackId = currentTrackId,
            onSongClick = { track -> onTrackSelected(track, artist.songs) },
            onSongMoreClick = { track ->
                detailsFromSongsTab = false
                detailsTrack = track
            },
            onDismiss = { openedArtist = null }
        )
    }
}

@Composable
private fun LoadingState(bottomPadding: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = bottomPadding),
        contentAlignment = Alignment.Center
    ) {
        CrystalGlassSurface(
            shape = RoundedCornerShape(24.dp),
            isSelected = true,
            elevationLevel = 0.14f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = true,
            maxBlurRadiusDp = 22.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = ElectricCyanGlow,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    strokeWidth = 3.dp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Scanning local audio…",
                    color = CrispWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(
    uiState: SongListUiState,
    onClearSearch: () -> Unit,
    onShowAllAudio: () -> Unit,
    onRescan: () -> Unit,
    bottomPadding: Dp
) {
    when {
        uiState.searchQuery.isNotBlank() -> {
            GlassStateCard(
                icon = Icons.Rounded.SearchOff,
                iconTint = ElectricCyanGlow,
                title = stringResource(R.string.empty_search_title),
                subtitle = stringResource(R.string.empty_search_subtitle),
                actionLabel = stringResource(R.string.action_clear_search),
                onAction = onClearSearch,
                bottomPadding = bottomPadding
            )
        }

        uiState.activeFilterCount > 0 && uiState.allSongs.isNotEmpty() -> {
            GlassStateCard(
                icon = Icons.Rounded.FilterAlt,
                iconTint = ElectricCyanGlow,
                title = stringResource(R.string.empty_filtered_title),
                subtitle = stringResource(R.string.empty_filtered_subtitle),
                actionLabel = "Show all audio",
                onAction = onShowAllAudio,
                bottomPadding = bottomPadding
            )
        }

        else -> {
            GlassStateCard(
                icon = Icons.Rounded.LibraryMusic,
                iconTint = ElectricCyanGlow,
                title = stringResource(R.string.empty_no_songs_title),
                subtitle = stringResource(R.string.empty_no_songs_subtitle),
                actionLabel = stringResource(R.string.action_rescan),
                onAction = onRescan,
                bottomPadding = bottomPadding
            )
        }
    }
}

@Composable
private fun GlassStateCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    bottomPadding: Dp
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
                    .padding(horizontal = 24.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.1.dp, SelectedGlassBorderBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = title,
                    color = CrispWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    color = SlateLight.copy(alpha = 0.80f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .crystalGlassInteractive(
                            shape = RoundedCornerShape(14.dp),
                            pressedScale = 1.06f,
                            onClick = onAction
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(ElectricCyanGlow, ElectricCyan, IceBlue)))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionLabel,
                        color = MidnightDeepest,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
