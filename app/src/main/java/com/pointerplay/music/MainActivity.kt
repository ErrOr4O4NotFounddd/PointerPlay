package com.pointerplay.music

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pointerplay.music.data.local.PointerPlayDatabase
import com.pointerplay.music.data.model.PlaylistRecord
import com.pointerplay.music.data.repository.MediaStoreAudioRepository
import com.pointerplay.music.data.repository.PlaylistRepository
import com.pointerplay.music.data.repository.SharedPreferencesSettingsRepository
import com.pointerplay.music.ui.components.AddToPlaylistPickerSheet
import com.pointerplay.music.ui.components.CreateOrRenamePlaylistDialog
import com.pointerplay.music.ui.components.DeletePlaylistDialog
import com.pointerplay.music.ui.components.GlassToastOverlay
import com.pointerplay.music.ui.components.LocalAmbientBackdrop
import com.pointerplay.music.ui.components.MidnightBackdropContainer
import com.pointerplay.music.ui.components.PermissionScreen
import com.pointerplay.music.ui.screens.NowPlayingScreen
import com.pointerplay.music.ui.screens.PlaylistDetailScreen
import com.pointerplay.music.ui.screens.SettingsScreen
import com.pointerplay.music.ui.screens.SongListScreen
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

    var permissionGranted by remember { mutableStateOf(hasAudioPermission(context)) }
    var hasRequestedOnce by rememberSaveable { mutableStateOf(false) }
    var isPermanentlyDenied by rememberSaveable { mutableStateOf(false) }
    var notificationPrompted by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var openedPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var createPlaylistInitialTrackIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var onCreatePlaylistComplete by remember { mutableStateOf<(() -> Unit)?>(null) }

    var renameTargetPlaylist by remember { mutableStateOf<PlaylistRecord?>(null) }
    var deleteTargetPlaylist by remember { mutableStateOf<PlaylistRecord?>(null) }

    var pickerTrackIds by remember { mutableStateOf<List<Long>?>(null) }
    var pickerExcludePlaylistId by remember { mutableStateOf<Long?>(null) }
    var onPickerComplete by remember { mutableStateOf<(() -> Unit)?>(null) }

    val repository = remember(context.applicationContext) {
        MediaStoreAudioRepository(context.applicationContext.contentResolver)
    }
    val settingsRepository = remember(context.applicationContext) {
        SharedPreferencesSettingsRepository(context.applicationContext)
    }
    val playlistRepository = remember(context.applicationContext) {
        val db = PointerPlayDatabase.getInstance(context.applicationContext)
        PlaylistRepository(db.pointerPlayDao())
    }
    val viewModel: SongListViewModel = viewModel(
        factory = remember(repository, settingsRepository, playlistRepository, context.applicationContext) {
            SongListViewModel.Factory(
                audioRepository = repository,
                settingsRepository = settingsRepository,
                playlistRepository = playlistRepository,
                appContext = context.applicationContext
            )
        }
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val openedPlaylist = remember(uiState.playlists, openedPlaylistId) {
        openedPlaylistId?.let { id -> uiState.playlists.firstOrNull { it.id == id } }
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

    MidnightBackdropContainer(settings = uiState.settings) {
        if (permissionGranted) {
            Box(modifier = Modifier.fillMaxSize()) {
                SongListScreen(
                    uiState = uiState,
                    isSettingsOpen = showSettings,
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
                    onTogglePlayPause = viewModel::onTogglePlayPause,
                    onPreviousClick = viewModel::onPreviousTrack,
                    onNextClick = viewModel::onNextTrack,
                    onOpenNowPlaying = {
                        if (uiState.playback.hasTrack) {
                            showNowPlaying = true
                        }
                    },
                    onCustomOrderCommitted = viewModel::saveCustomTrackOrder,
                    onCreatePlaylistClick = {
                        createPlaylistInitialTrackIds = emptyList()
                        onCreatePlaylistComplete = null
                        showCreatePlaylistDialog = true
                    },
                    onOpenPlaylist = { playlist ->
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
                    }
                )

                // Full-height Apple Liquid Glass Playlist Detail overlay.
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
                    val backdrop = LocalAmbientBackdrop.current
                    val activePlaylist = openedPlaylist
                    if (activePlaylist != null) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (backdrop != null) {
                                Image(
                                    bitmap = backdrop.wallpaperBitmap,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            PlaylistDetailScreen(
                                playlist = activePlaylist,
                                allSongs = uiState.allSongs,
                                currentTrackId = uiState.playback.currentTrack?.id,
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
                                }
                            )
                        }
                    }
                }

                // Dedicated transparent Liquid Glass Settings overlay with smooth slide transition.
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
                    val backdrop = LocalAmbientBackdrop.current
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (backdrop != null) {
                            Image(
                                bitmap = backdrop.wallpaperBitmap,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        SettingsScreen(
                            settings = uiState.settings,
                            totalLibraryCount = uiState.totalLibraryCount,
                            totalPlaylistCount = uiState.playlists.size,
                            hiddenShortCount = uiState.hiddenShortCount,
                            hiddenRecordingsCount = uiState.hiddenRecordingsCount,
                            isLoading = uiState.isLoading,
                            onGlassTransparencyChange = viewModel::onGlassTransparencyChanged,
                            onBlurIntensityChange = viewModel::onBlurIntensityChanged,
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

                // Full-screen Apple Liquid Glass Now Playing overlay.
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
                    val backdrop = LocalAmbientBackdrop.current
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (backdrop != null) {
                            Image(
                                bitmap = backdrop.wallpaperBitmap,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        NowPlayingScreen(
                            playback = uiState.playback,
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
                            }
                        )
                    }
                }

                // Floating Liquid Glass confirmation toast pill.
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
