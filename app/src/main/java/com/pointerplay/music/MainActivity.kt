package com.pointerplay.music

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pointerplay.music.data.local.BackgroundImageManager
import com.pointerplay.music.data.local.PointerPlayDatabase
import com.pointerplay.music.data.model.AlbumGroup
import com.pointerplay.music.data.model.ArtistGroup
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.data.model.PlaylistRecord
import com.pointerplay.music.data.repository.MediaStoreAudioRepository
import com.pointerplay.music.data.repository.PlaylistRepository
import com.pointerplay.music.data.repository.SharedPreferencesSettingsRepository
import com.pointerplay.music.data.repository.TrackBackgroundRepository
import com.pointerplay.music.ui.components.AddToPlaylistPickerSheet
import com.pointerplay.music.ui.components.AmbientBackdropLayer
import com.pointerplay.music.ui.components.ClearAllBackgroundsDialog
import com.pointerplay.music.ui.components.CreateOrRenamePlaylistDialog
import com.pointerplay.music.ui.components.DeletePlaylistDialog
import com.pointerplay.music.ui.components.FloatingMiniPlayer
import com.pointerplay.music.ui.components.GlassToastOverlay
import com.pointerplay.music.ui.components.MidnightBackdropContainer
import com.pointerplay.music.ui.components.PermissionScreen
import com.pointerplay.music.ui.components.SongBackgroundSheet
import com.pointerplay.music.ui.screens.GroupedSongsOverlayScreen
import com.pointerplay.music.ui.screens.NowPlayingScreen
import com.pointerplay.music.ui.screens.PlaylistDetailScreen
import com.pointerplay.music.ui.screens.SettingsScreen
import com.pointerplay.music.ui.screens.SongListScreen
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.PointerPlayTheme
import com.pointerplay.music.ui.util.findActivity
import com.pointerplay.music.ui.util.hasAudioPermission
import com.pointerplay.music.ui.util.openAppSettings
import com.pointerplay.music.ui.util.requiredAudioPermission
import com.pointerplay.music.viewmodel.SongListViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            PointerPlayTheme {
                PointerPlayRoot()
            }
        }
    }
}

@Composable
private fun PointerPlayRoot() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val audioPermission = remember { requiredAudioPermission() }
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val miniPlayerBottomPadding = navBarBottom + 10.dp

    var permissionGranted by remember { mutableStateOf(hasAudioPermission(context)) }
    var hasRequestedOnce by rememberSaveable { mutableStateOf(false) }
    var isPermanentlyDenied by rememberSaveable { mutableStateOf(false) }
    var notificationPrompted by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var openedPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openedAlbumKey by rememberSaveable { mutableStateOf<String?>(null) }
    var openedArtistName by rememberSaveable { mutableStateOf<String?>(null) }

    var isSongMultiSelectActive by remember { mutableStateOf(false) }
    var isPlaylistMultiSelectActive by remember { mutableStateOf(false) }
    var isAddSongsSheetOpen by remember { mutableStateOf(false) }

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var createPlaylistInitialTrackIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var onCreatePlaylistComplete by remember { mutableStateOf<(() -> Unit)?>(null) }

    var renameTargetPlaylist by remember { mutableStateOf<PlaylistRecord?>(null) }
    var deleteTargetPlaylist by remember { mutableStateOf<PlaylistRecord?>(null) }

    var pickerTrackIds by remember { mutableStateOf<List<Long>?>(null) }
    var pickerExcludePlaylistId by remember { mutableStateOf<Long?>(null) }
    var onPickerComplete by remember { mutableStateOf<(() -> Unit)?>(null) }

    var songBgSheetTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var showClearAllBgDialog by remember { mutableStateOf(false) }

    // Remembered target for Photo Picker so results survive process/configuration recreation.
    var pendingBgIsGlobal by rememberSaveable { mutableStateOf(false) }
    var pendingBgTrackId by rememberSaveable { mutableStateOf<Long?>(null) }

    val repository = remember(context.applicationContext) {
        MediaStoreAudioRepository(context.applicationContext.contentResolver)
    }
    val settingsRepository = remember(context.applicationContext) {
        SharedPreferencesSettingsRepository(context.applicationContext)
    }
    val database = remember(context.applicationContext) {
        PointerPlayDatabase.getInstance(context.applicationContext)
    }
    val playlistRepository = remember(database) {
        PlaylistRepository(database.pointerPlayDao())
    }
    val backgroundRepository = remember(database, context.applicationContext) {
        TrackBackgroundRepository(
            dao = database.trackBackgroundDao(),
            imageManager = BackgroundImageManager(context.applicationContext)
        )
    }
    val viewModel: SongListViewModel = viewModel(
        factory = remember(repository, settingsRepository, playlistRepository, backgroundRepository, context.applicationContext) {
            SongListViewModel.Factory(
                audioRepository = repository,
                settingsRepository = settingsRepository,
                playlistRepository = playlistRepository,
                backgroundRepository = backgroundRepository,
                appContext = context.applicationContext
            )
        }
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val openedPlaylist = remember(uiState.playlists, openedPlaylistId) {
        openedPlaylistId?.let { id -> uiState.playlists.firstOrNull { it.id == id } }
    }
    val openedAlbum = remember(uiState.albums, openedAlbumKey) {
        openedAlbumKey?.let { key -> uiState.albums.firstOrNull { it.key == key } }
    }
    val openedArtist = remember(uiState.artists, openedArtistName) {
        openedArtistName?.let { name -> uiState.artists.firstOrNull { it.name.equals(name, ignoreCase = true) } }
    }

    // Cache last active detail objects so exit slide animations finish smoothly.
    var lastOpenedPlaylist by remember { mutableStateOf<PlaylistRecord?>(null) }
    var lastOpenedAlbum by remember { mutableStateOf<AlbumGroup?>(null) }
    var lastOpenedArtist by remember { mutableStateOf<ArtistGroup?>(null) }
    LaunchedEffect(openedPlaylist) { if (openedPlaylist != null) lastOpenedPlaylist = openedPlaylist }
    LaunchedEffect(openedAlbum) { if (openedAlbum != null) lastOpenedAlbum = openedAlbum }
    LaunchedEffect(openedArtist) { if (openedArtist != null) lastOpenedArtist = openedArtist }

    fun handlePickedImageUri(uri: Uri?) {
        val isGlobal = pendingBgIsGlobal
        val trackId = pendingBgTrackId
        pendingBgIsGlobal = false
        pendingBgTrackId = null
        if (uri == null) return
        if (isGlobal) {
            viewModel.setGlobalBackground(uri)
        } else if (trackId != null) {
            viewModel.setTrackBackground(trackId, uri)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedImageUri(uri) }

    val fallbackImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> handlePickedImageUri(uri) }

    fun launchBackgroundPicker(targetTrackId: Long?) {
        pendingBgIsGlobal = targetTrackId == null
        pendingBgTrackId = targetTrackId
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: Exception) {
            fallbackImagePickerLauncher.launch("image/*")
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Non-blocking: Media3 audio playback works even if notifications are declined.
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasRequestedOnce = true
        permissionGranted = granted
        if (granted) {
            isPermanentlyDenied = false
            viewModel.scanLibrary()
        } else {
            val activity = context.findActivity()
            val shouldShowRationale = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(activity, audioPermission)
            isPermanentlyDenied = !shouldShowRationale
        }
    }

    // Re-check permission whenever the user returns from system Settings.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val grantedNow = hasAudioPermission(context)
                if (grantedNow != permissionGranted) {
                    permissionGranted = grantedNow
                    if (grantedNow) {
                        isPermanentlyDenied = false
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(permissionGranted) {
        if (permissionGranted) {
            viewModel.scanLibraryIfNeeded()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationPrompted) {
                val alreadyGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!alreadyGranted) {
                    notificationPrompted = true
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    // Main App Background and per-song images are strictly separated:
    // ALL browsing screens, Playlist/Album/Artist Detail, Settings, and Now Playing backdrop
    // ALWAYS use the Global App Background (or default Midnight Dark Blue mesh if unset).
    // Individual song images stay strictly scoped to the song's spinning CD disc & Mini-Player thumbnail.
    val currentTrackBg = uiState.playback.currentTrack?.id?.let { uiState.trackBackgrounds[it] }
    val activeBackdropPath = uiState.settings.globalBackgroundPath?.takeIf { it.isNotBlank() }
    val activeBackdropVersion = if (activeBackdropPath != null) {
        uiState.settings.globalBackgroundUpdatedAt
    } else {
        0L
    }

    // Persistent global FloatingMiniPlayer visibility rules across ALL browsing screens.
    val isOnRootTabs = openedPlaylist == null && openedAlbum == null && openedArtist == null
    val isAnyMultiSelectActive = isSongMultiSelectActive ||
        (openedPlaylist != null && isPlaylistMultiSelectActive)
    val showGlobalMiniPlayer = (uiState.playback.hasTrack || isOnRootTabs) &&
        !showNowPlaying &&
        !showSettings &&
        !isAddSongsSheetOpen &&
        !isAnyMultiSelectActive

    MidnightBackdropContainer(
        settings = uiState.settings,
        backdropImagePath = activeBackdropPath,
        backdropImageVersion = activeBackdropVersion
    ) {
        if (permissionGranted) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Layer 1: Main 4-tab Library (SONGS | ALBUMS | ARTISTS | PLAYLIST).
                SongListScreen(
                    uiState = uiState,
                    isSettingsOpen = showSettings,
                    isMiniPlayerVisible = showGlobalMiniPlayer,
                    openedAlbumKey = openedAlbumKey,
                    openedArtistName = openedArtistName,
                    onTabSelected = viewModel::onTabSelected,
                    onSettingsClick = { showSettings = true },
                    onSearchQueryChange = viewModel::onSearchQueryChanged,
                    onToggleHideShortAudio = viewModel::onToggleHideShortAudio,
                    onToggleHideRecordings = viewModel::onToggleHideRecordings,
                    onShowAllAudio = viewModel::onShowAllAudioFiltersOff,
                    onSortOrderSelected = viewModel::onSortOrderChanged,
                    onRescanClick = viewModel::scanLibrary,
                    onTrackSelected = viewModel::onTrackSelected,
                    onShuffleAndPlay = viewModel::onShuffleAndPlay,
                    onOpenAlbum = { album ->
                        openedArtistName = null
                        openedPlaylistId = null
                        openedAlbumKey = album.key
                    },
                    onOpenArtist = { artist ->
                        openedAlbumKey = null
                        openedPlaylistId = null
                        openedArtistName = artist.name
                    },
                    onCustomOrderCommitted = viewModel::saveCustomTrackOrder,
                    onCreatePlaylistClick = {
                        createPlaylistInitialTrackIds = emptyList()
                        onCreatePlaylistComplete = null
                        showCreatePlaylistDialog = true
                    },
                    onOpenPlaylist = { playlist ->
                        openedAlbumKey = null
                        openedArtistName = null
                        openedPlaylistId = playlist.id
                    },
                    onPlayPlaylist = { playlist ->
                        viewModel.playPlaylist(playlist = playlist, shuffle = false)
                    },
                    onShufflePlaylist = { playlist ->
                        viewModel.playPlaylist(playlist = playlist, shuffle = true)
                    },
                    onRenamePlaylistClick = { playlist ->
                        renameTargetPlaylist = playlist
                    },
                    onDeletePlaylistClick = { playlist ->
                        deleteTargetPlaylist = playlist
                    },
                    onAddTracksToPlaylistRequest = { trackIds, onComplete ->
                        pickerTrackIds = trackIds
                        pickerExcludePlaylistId = null
                        onPickerComplete = onComplete
                    },
                    onSetSongBackground = { track -> launchBackgroundPicker(track.id) },
                    onRemoveSongBackground = { track -> viewModel.removeTrackBackground(track.id) },
                    onSongMultiSelectChanged = { isSongMultiSelectActive = it }
                )

                // Layer 2a: Full-height in-window Album Detail overlay (below persistent Mini-Player).
                AnimatedVisibility(
                    visible = openedAlbum != null,
                    enter = fadeIn() + slideInHorizontally(
                        initialOffsetX = { it / 4 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    exit = fadeOut() + slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                ) {
                    val activeAlbum = openedAlbum ?: lastOpenedAlbum
                    if (activeAlbum != null) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AmbientBackdropLayer(crossfade = true)
                            GroupedSongsOverlayScreen(
                                title = activeAlbum.name,
                                subtitle = activeAlbum.artist,
                                albumArtUri = activeAlbum.albumArtUri,
                                songs = activeAlbum.songs,
                                currentTrackId = uiState.playback.currentTrack?.id,
                                isMiniPlayerVisible = showGlobalMiniPlayer,
                                trackBackgrounds = uiState.trackBackgrounds,
                                onBack = { openedAlbumKey = null },
                                onPlayAll = { songs ->
                                    songs.firstOrNull()?.let { first ->
                                        viewModel.onTrackSelected(first, songs)
                                    }
                                },
                                onShufflePlay = { songs ->
                                    viewModel.onShuffleAndPlayQueue(songs)
                                },
                                onSongClick = { track, queue ->
                                    viewModel.onTrackSelected(track, queue)
                                },
                                onAddTrackToPlaylist = { track ->
                                    pickerTrackIds = listOf(track.id)
                                    pickerExcludePlaylistId = null
                                    onPickerComplete = null
                                },
                                onSetSongBackground = { track -> launchBackgroundPicker(track.id) },
                                onRemoveSongBackground = { track -> viewModel.removeTrackBackground(track.id) }
                            )
                        }
                    }
                }

                // Layer 2b: Full-height in-window Artist Detail overlay (below persistent Mini-Player).
                AnimatedVisibility(
                    visible = openedArtist != null,
                    enter = fadeIn() + slideInHorizontally(
                        initialOffsetX = { it / 4 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    exit = fadeOut() + slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                ) {
                    val activeArtist = openedArtist ?: lastOpenedArtist
                    if (activeArtist != null) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AmbientBackdropLayer(crossfade = true)
                            GroupedSongsOverlayScreen(
                                title = activeArtist.name,
                                subtitle = if (activeArtist.albumCount == 1) "1 album" else "${activeArtist.albumCount} albums",
                                albumArtUri = activeArtist.albumArtUri,
                                songs = activeArtist.songs,
                                currentTrackId = uiState.playback.currentTrack?.id,
                                isMiniPlayerVisible = showGlobalMiniPlayer,
                                trackBackgrounds = uiState.trackBackgrounds,
                                onBack = { openedArtistName = null },
                                onPlayAll = { songs ->
                                    songs.firstOrNull()?.let { first ->
                                        viewModel.onTrackSelected(first, songs)
                                    }
                                },
                                onShufflePlay = { songs ->
                                    viewModel.onShuffleAndPlayQueue(songs)
                                },
                                onSongClick = { track, queue ->
                                    viewModel.onTrackSelected(track, queue)
                                },
                                onAddTrackToPlaylist = { track ->
                                    pickerTrackIds = listOf(track.id)
                                    pickerExcludePlaylistId = null
                                    onPickerComplete = null
                                },
                                onSetSongBackground = { track -> launchBackgroundPicker(track.id) },
                                onRemoveSongBackground = { track -> viewModel.removeTrackBackground(track.id) }
                            )
                        }
                    }
                }

                // Layer 2c: Full-height in-window Playlist Detail overlay (below persistent Mini-Player).
                AnimatedVisibility(
                    visible = openedPlaylist != null,
                    enter = fadeIn() + slideInHorizontally(
                        initialOffsetX = { it / 4 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    exit = fadeOut() + slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                ) {
                    val activePlaylist = openedPlaylist ?: lastOpenedPlaylist
                    if (activePlaylist != null) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AmbientBackdropLayer(crossfade = true)
                            PlaylistDetailScreen(
                                playlist = activePlaylist,
                                allSongs = uiState.allSongs,
                                currentTrackId = uiState.playback.currentTrack?.id,
                                isMiniPlayerVisible = showGlobalMiniPlayer,
                                trackBackgrounds = uiState.trackBackgrounds,
                                onBack = { openedPlaylistId = null },
                                onPlayAll = { playlist ->
                                    viewModel.playPlaylist(playlist = playlist, shuffle = false)
                                },
                                onShufflePlay = { playlist ->
                                    viewModel.playPlaylist(playlist = playlist, shuffle = true)
                                },
                                onTrackClick = { track, playlist ->
                                    viewModel.playPlaylist(
                                        playlist = playlist,
                                        startTrack = track,
                                        shuffle = false
                                    )
                                },
                                onAddTracks = viewModel::addTracksToPlaylist,
                                onRemoveTracks = viewModel::removeTracksFromPlaylist,
                                onReorderTracks = viewModel::reorderPlaylistTracks,
                                onMoveTrackToTop = viewModel::movePlaylistTrackToTop,
                                onMoveTrackToBottom = viewModel::movePlaylistTrackToBottom,
                                onSortModeChange = viewModel::updatePlaylistSortMode,
                                onRenameClick = { renameTargetPlaylist = it },
                                onDeleteClick = { deleteTargetPlaylist = it },
                                onAddTrackToAnotherPlaylist = { track ->
                                    pickerTrackIds = listOf(track.id)
                                    pickerExcludePlaylistId = activePlaylist.id
                                    onPickerComplete = null
                                },
                                onSetSongBackground = { track -> launchBackgroundPicker(track.id) },
                                onRemoveSongBackground = { track -> viewModel.removeTrackBackground(track.id) },
                                onMultiSelectChanged = { isPlaylistMultiSelectActive = it },
                                onAddSongsSheetVisibleChanged = { isAddSongsSheetOpen = it }
                            )
                        }
                    }
                }

                // Layer 3: Persistent Global Bottom Fade Scrim + Floating Mini-Player Capsule
                // Stays visible & interactive across all 4 tabs, Album Detail, Artist Detail, and Playlist Detail.
                AnimatedVisibility(
                    visible = showGlobalMiniPlayer,
                    enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { it / 2 }),
                    exit = fadeOut(tween(140)) + slideOutVertically(targetOffsetY = { it / 2 }),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(navBarBottom + 126.dp)
                                .background(
                                    brush = Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to ComposeColor.Transparent,
                                            0.38f to MidnightDeepest.copy(alpha = 0.52f),
                                            0.72f to MidnightDeepest.copy(alpha = 0.86f),
                                            1.0f to MidnightDeepest.copy(alpha = 0.94f)
                                        )
                                    )
                                )
                        )

                        FloatingMiniPlayer(
                            currentTrack = uiState.playback.currentTrack,
                            nextTrack = uiState.playback.nextTrack,
                            isPlaying = uiState.playback.isPlaying,
                            positionFlow = viewModel.playbackPosition,
                            queueIndex = uiState.playback.queueIndex,
                            queueSize = uiState.playback.queueSize,
                            canStartPlayback = uiState.filteredSongs.isNotEmpty(),
                            customImagePath = currentTrackBg?.imagePath,
                            customImageVersion = currentTrackBg?.updatedAt ?: 0L,
                            onPreviousClick = viewModel::onPreviousTrack,
                            onPlayPauseClick = viewModel::onTogglePlayPause,
                            onNextClick = viewModel::onNextTrack,
                            onBarClick = {
                                if (uiState.playback.hasTrack) {
                                    showNowPlaying = true
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(start = 12.dp, end = 12.dp, bottom = miniPlayerBottomPadding)
                        )
                    }
                }

                // Layer 4: Dedicated transparent Liquid Glass Settings overlay (above Mini-Player).
                AnimatedVisibility(
                    visible = showSettings,
                    enter = fadeIn() + slideInHorizontally(
                        initialOffsetX = { it / 5 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    exit = fadeOut() + slideOutHorizontally(
                        targetOffsetX = { it / 5 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AmbientBackdropLayer(crossfade = true)
                        SettingsScreen(
                            settings = uiState.settings,
                            totalLibraryCount = uiState.totalLibraryCount,
                            totalPlaylistCount = uiState.playlists.size,
                            songBackgroundCount = uiState.trackBackgrounds.size,
                            hiddenShortCount = uiState.hiddenShortCount,
                            hiddenRecordingsCount = uiState.hiddenRecordingsCount,
                            isLoading = uiState.isLoading,
                            onGlassTransparencyChange = viewModel::onGlassTransparencyChanged,
                            onBlurIntensityChange = viewModel::onBlurIntensityChanged,
                            onSongRowOpacityChange = viewModel::onSongRowOpacityChanged,
                            onBackgroundDimIntensityChange = viewModel::onBackgroundDimIntensityChanged,
                            onChooseAppBackgroundClick = { launchBackgroundPicker(targetTrackId = null) },
                            onResetAppBackgroundClick = viewModel::resetGlobalBackground,
                            onClearAllSongBackgroundsClick = { showClearAllBgDialog = true },
                            onCrystalTouchFeedbackChange = viewModel::onCrystalTouchFeedbackChanged,
                            onPressMagnificationChange = viewModel::onPressMagnificationChanged,
                            onHideShortAudioChange = viewModel::onHideShortAudioChanged,
                            onHideRecordingsChange = viewModel::onHideRecordingsChanged,
                            onDefaultSortOrderChange = viewModel::onDefaultSortOrderChanged,
                            onRescanClick = viewModel::scanLibrary,
                            onBack = { showSettings = false }
                        )
                    }
                }

                // Layer 5: Full-screen Apple Liquid Glass Now Playing overlay (above Playlist/Album/Artist Detail & Mini-Player).
                AnimatedVisibility(
                    visible = showNowPlaying,
                    enter = fadeIn() + slideInVertically(
                        initialOffsetY = { it / 4 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    exit = fadeOut() + slideOutVertically(
                        targetOffsetY = { it / 4 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                ) {
                    val currentTrack = uiState.playback.currentTrack
                    val currentBgEntry = currentTrack?.id?.let { uiState.trackBackgrounds[it] }
                    Box(modifier = Modifier.fillMaxSize()) {
                        AmbientBackdropLayer(crossfade = true)
                        NowPlayingScreen(
                            playback = uiState.playback,
                            positionFlow = viewModel.playbackPosition,
                            onDismiss = { showNowPlaying = false },
                            onTogglePlayPause = viewModel::onTogglePlayPause,
                            onPreviousClick = viewModel::onPreviousTrack,
                            onNextClick = viewModel::onNextTrack,
                            onSeekTo = viewModel::onSeekTo,
                            onToggleShuffle = viewModel::onToggleShuffle,
                            onCycleRepeatMode = viewModel::onCycleRepeatMode,
                            onSpeedChanged = viewModel::onPlaybackSpeedChanged,
                            onAddToPlaylistClick = {
                                val currentId = uiState.playback.currentTrack?.id
                                if (currentId != null) {
                                    pickerTrackIds = listOf(currentId)
                                    pickerExcludePlaylistId = null
                                    onPickerComplete = null
                                }
                            },
                            customImagePath = currentBgEntry?.imagePath,
                            customImageVersion = currentBgEntry?.updatedAt ?: 0L,
                            onOpenSongBackgroundSheet = {
                                songBgSheetTrack = currentTrack
                            }
                        )
                    }
                }

                // Layer 6: Floating Liquid Glass confirmation toast pill.
                GlassToastOverlay(
                    toast = uiState.toastMessage,
                    onDismiss = viewModel::dismissToast,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 12.dp, start = 20.dp, end = 20.dp)
                )
            }

            // Shared Add-to-Playlist Picker Glass Sheet (usable from Songs, Albums, Artists, Detail, Now Playing).
            pickerTrackIds?.let { targetIds ->
                AddToPlaylistPickerSheet(
                    trackIds = targetIds,
                    playlists = uiState.playlists,
                    trackBackgrounds = uiState.trackBackgrounds,
                    excludePlaylistId = pickerExcludePlaylistId,
                    onSelectPlaylist = { playlist ->
                        viewModel.addTracksToPlaylist(playlist.id, targetIds)
                        onPickerComplete?.invoke()
                        pickerTrackIds = null
                        pickerExcludePlaylistId = null
                        onPickerComplete = null
                    },
                    onCreateNewPlaylistClick = {
                        val callback = onPickerComplete
                        pickerTrackIds = null
                        pickerExcludePlaylistId = null
                        onPickerComplete = null
                        createPlaylistInitialTrackIds = targetIds
                        onCreatePlaylistComplete = callback
                        showCreatePlaylistDialog = true
                    },
                    onDismiss = {
                        pickerTrackIds = null
                        pickerExcludePlaylistId = null
                        onPickerComplete = null
                    }
                )
            }

            // Per-song Background Picker Glass Sheet (launched from Now Playing wallpaper button).
            songBgSheetTrack?.let { track ->
                val bgEntry = uiState.trackBackgrounds[track.id]
                SongBackgroundSheet(
                    track = track,
                    backgroundPath = bgEntry?.imagePath,
                    backgroundUpdatedAt = bgEntry?.updatedAt ?: 0L,
                    onChooseImage = {
                        songBgSheetTrack = null
                        launchBackgroundPicker(track.id)
                    },
                    onRemoveBackground = {
                        songBgSheetTrack = null
                        viewModel.removeTrackBackground(track.id)
                    },
                    onDismiss = { songBgSheetTrack = null }
                )
            }

            // Clear All Song Backgrounds Confirmation Glass Dialog.
            if (showClearAllBgDialog) {
                ClearAllBackgroundsDialog(
                    count = uiState.trackBackgrounds.size,
                    onConfirmClear = {
                        showClearAllBgDialog = false
                        viewModel.clearAllTrackBackgrounds()
                    },
                    onDismiss = { showClearAllBgDialog = false }
                )
            }

            // Create Playlist Glass Dialog (optionally attaches initialTrackIds atomically).
            if (showCreatePlaylistDialog) {
                CreateOrRenamePlaylistDialog(
                    title = "New Playlist",
                    confirmLabel = "Create",
                    onConfirm = { name ->
                        val initialTracks = createPlaylistInitialTrackIds
                        val callback = onCreatePlaylistComplete
                        showCreatePlaylistDialog = false
                        createPlaylistInitialTrackIds = emptyList()
                        onCreatePlaylistComplete = null
                        viewModel.createPlaylist(
                            name = name,
                            initialTrackIds = initialTracks,
                            onCreated = { callback?.invoke() }
                        )
                    },
                    onDismiss = {
                        showCreatePlaylistDialog = false
                        createPlaylistInitialTrackIds = emptyList()
                        onCreatePlaylistComplete = null
                    }
                )
            }

            // Rename Playlist Glass Dialog.
            renameTargetPlaylist?.let { target ->
                CreateOrRenamePlaylistDialog(
                    title = "Rename Playlist",
                    confirmLabel = "Save",
                    initialName = target.name,
                    onConfirm = { newName ->
                        renameTargetPlaylist = null
                        viewModel.renamePlaylist(target.id, newName)
                    },
                    onDismiss = { renameTargetPlaylist = null }
                )
            }

            // Delete Playlist Confirmation Glass Dialog.
            deleteTargetPlaylist?.let { target ->
                DeletePlaylistDialog(
                    playlistName = target.name,
                    onConfirmDelete = {
                        val deletingId = target.id
                        deleteTargetPlaylist = null
                        if (openedPlaylistId == deletingId) {
                            openedPlaylistId = null
                        }
                        viewModel.deletePlaylist(deletingId)
                    },
                    onDismiss = { deleteTargetPlaylist = null }
                )
            }
        } else {
            PermissionScreen(
                hasRequestedOnce = hasRequestedOnce,
                isPermanentlyDenied = isPermanentlyDenied,
                onRequestPermission = { permissionLauncher.launch(audioPermission) },
                onOpenSettings = { openAppSettings(context) }
            )
        }
    }
}
