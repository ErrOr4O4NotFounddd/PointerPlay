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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pointerplay.music.data.repository.MediaStoreAudioRepository
import com.pointerplay.music.data.repository.SharedPreferencesSettingsRepository
import com.pointerplay.music.ui.components.LocalAmbientBackdrop
import com.pointerplay.music.ui.components.MidnightBackdropContainer
import com.pointerplay.music.ui.components.PermissionScreen
import com.pointerplay.music.ui.screens.NowPlayingScreen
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

    val repository = remember(context.applicationContext) {
        MediaStoreAudioRepository(context.applicationContext.contentResolver)
    }
    val settingsRepository = remember(context.applicationContext) {
        SharedPreferencesSettingsRepository(context.applicationContext)
    }
    val viewModel: SongListViewModel = viewModel(
        factory = remember(repository, settingsRepository, context.applicationContext) {
            SongListViewModel.Factory(
                audioRepository = repository,
                settingsRepository = settingsRepository,
                appContext = context.applicationContext
            )
        }
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
                    }
                )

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
                            onSpeedChanged = viewModel::onPlaybackSpeedChanged
                        )
                    }
                }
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
