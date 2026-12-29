package com.pointerplay.music

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pointerplay.music.data.repository.MediaStoreAudioRepository
import com.pointerplay.music.ui.components.PermissionScreen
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

    val repository = remember(context.applicationContext) {
        MediaStoreAudioRepository(context.applicationContext.contentResolver)
    }
    val viewModel: SongListViewModel = viewModel(
        factory = remember(repository) { SongListViewModel.Factory(repository) }
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
        }
    }

    if (permissionGranted) {
        SongListScreen(
            uiState = uiState,
            onSearchQueryChange = viewModel::onSearchQueryChanged,
            onToggleHideShortAudio = viewModel::onToggleHideShortAudio,
            onRescanClick = viewModel::scanLibrary
        )
    } else {
        PermissionScreen(
            hasRequestedOnce = hasRequestedOnce,
            isPermanentlyDenied = isPermanentlyDenied,
            onRequestPermission = { permissionLauncher.launch(audioPermission) },
            onOpenSettings = { openAppSettings(context) }
        )
    }
}
