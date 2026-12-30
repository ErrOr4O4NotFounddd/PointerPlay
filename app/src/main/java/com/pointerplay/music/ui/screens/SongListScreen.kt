package com.pointerplay.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import com.pointerplay.music.data.model.SortOrder
import com.pointerplay.music.ui.components.AlbumsGrid
import com.pointerplay.music.ui.components.ArtistsList
import com.pointerplay.music.ui.components.CrystalGlassSurface
import com.pointerplay.music.ui.components.FastScrollLetterBubble
import com.pointerplay.music.ui.components.FastScrollRail
import com.pointerplay.music.ui.components.FloatingMiniPlayer
import com.pointerplay.music.ui.components.GroupedSongsSheet
import com.pointerplay.music.ui.components.InlineActionBar
import com.pointerplay.music.ui.components.LibraryTopBar
import com.pointerplay.music.ui.components.PlaylistEmptyState
import com.pointerplay.music.ui.components.SelectedGlassBorderBrush
import com.pointerplay.music.ui.components.SongListItem
import com.pointerplay.music.ui.components.TrackDetailsSheet
import com.pointerplay.music.ui.components.crystalGlassInteractive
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
    onSortOrderSelected: (SortOrder) -> Unit,
    onRescanClick: () -> Unit,
    onTrackSelected: (AudioTrack) -> Unit,
    onShufflePreview: () -> Unit,
    onPreviewPrevious: () -> Unit,
    onPreviewNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPadding = navBarBottom + 120.dp
    val miniPlayerBottomPadding = navBarBottom + 10.dp

    val songListState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val playbackComingSoon = stringResource(R.string.playback_coming_soon)

    var activeRailSymbol by remember { mutableStateOf<String?>(null) }
    var activeRailFraction by remember { mutableFloatStateOf(0.5f) }
    var detailsTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var openedAlbum by remember { mutableStateOf<AlbumGroup?>(null) }
    var openedArtist by remember { mutableStateOf<ArtistGroup?>(null) }

    fun showPlaybackNotice() {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = playbackComingSoon,
                duration = SnackbarDuration.Short
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top frosted glass header extending behind status bar.
            LibraryTopBar(
                selectedTab = uiState.selectedTab,
                isSettingsOpen = isSettingsOpen,
                onTabSelected = onTabSelected,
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
                sortOrder = uiState.sortOrder,
                isLoading = uiState.isLoading,
                onSearchQueryChange = onSearchQueryChange,
                onRescanClick = onRescanClick,
                onToggleHideShortAudio = onToggleHideShortAudio,
                onShuffleClick = {
                    onShufflePreview()
                    showPlaybackNotice()
                },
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
                                    PlaylistEmptyState(bottomPadding = listBottomPadding)
                                }

                                uiState.filteredSongs.isEmpty() -> {
                                    EmptyLibraryState(
                                        uiState = uiState,
                                        onClearSearch = { onSearchQueryChange("") },
                                        onShowShortAudio = onToggleHideShortAudio,
                                        onRescan = onRescanClick,
                                        bottomPadding = listBottomPadding
                                    )
                                }

                                tab == LibraryTab.SONGS -> {
                                    val currentTrackId = uiState.currentPreviewTrack?.id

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
                                                end = 44.dp,
                                                top = 6.dp,
                                                bottom = listBottomPadding
                                            ),
                                            verticalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            items(
                                                items = uiState.filteredSongs,
                                                key = { it.id }
                                            ) { track ->
                                                SongListItem(
                                                    track = track,
                                                    isSelected = track.id == currentTrackId,
                                                    onClick = { onTrackSelected(track) },
                                                    onMoreClick = { detailsTrack = track }
                                                )
                                            }
                                        }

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
                .height(navBarBottom + 124.dp)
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

        // Frosted crystal snackbar above the floating mini-player lens.
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = navBarBottom + 106.dp)
        ) { data ->
            CrystalGlassSurface(
                shape = RoundedCornerShape(50),
                isSelected = true,
                elevationLevel = 0.50f,
                enableFrost = true,
                enableHardwareBlur = true,
                useRootAlignment = true,
                maxBlurRadiusDp = 22.dp
            ) {
                Text(
                    text = data.visuals.message,
                    color = CrispWhite,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }

        // 4. Floating docked ultra-transparent glass mini-player capsule.
        FloatingMiniPlayer(
            currentTrack = uiState.currentPreviewTrack,
            nextTrack = uiState.nextPreviewTrack,
            queueIndex = uiState.currentPreviewIndex,
            queueSize = uiState.filteredSongs.size,
            onPreviousClick = {
                onPreviewPrevious()
                showPlaybackNotice()
            },
            onPlayClick = { showPlaybackNotice() },
            onNextClick = {
                onPreviewNext()
                showPlaybackNotice()
            },
            onBarClick = {
                uiState.currentPreviewTrack?.let { detailsTrack = it }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 12.dp, end = 12.dp, bottom = miniPlayerBottomPadding)
        )
    }

    // Track overflow details & coming-soon tools glass bottom sheet.
    detailsTrack?.let { track ->
        TrackDetailsSheet(
            track = track,
            onDismiss = { detailsTrack = null }
        )
    }

    // Filtered songs sheet for a tapped Album card.
    openedAlbum?.let { album ->
        GroupedSongsSheet(
            title = album.name,
            subtitle = album.artist,
            albumArtUri = album.albumArtUri,
            songs = album.songs,
            selectedTrackId = uiState.currentPreviewTrack?.id,
            onSongClick = { track -> onTrackSelected(track) },
            onSongMoreClick = { track -> detailsTrack = track },
            onDismiss = { openedAlbum = null }
        )
    }

    // Filtered songs sheet for a tapped Artist row.
    openedArtist?.let { artist ->
        GroupedSongsSheet(
            title = artist.name,
            subtitle = if (artist.albumCount == 1) "1 album" else "${artist.albumCount} albums",
            albumArtUri = artist.albumArtUri,
            songs = artist.songs,
            selectedTrackId = uiState.currentPreviewTrack?.id,
            onSongClick = { track -> onTrackSelected(track) },
            onSongMoreClick = { track -> detailsTrack = track },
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
    onShowShortAudio: () -> Unit,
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

        uiState.hideShortAudio && uiState.allSongs.isNotEmpty() -> {
            GlassStateCard(
                icon = Icons.Rounded.FilterAlt,
                iconTint = ElectricCyanGlow,
                title = stringResource(R.string.empty_filtered_title),
                subtitle = stringResource(R.string.empty_filtered_subtitle),
                actionLabel = "Show all audio",
                onAction = onShowShortAudio,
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
