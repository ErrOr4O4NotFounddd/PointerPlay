package com.pointerplay.music

import android.Manifest
import android.app.Activity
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
import androidx.activity.result.IntentSenderRequest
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.pointerplay.music.data.local.AudioFileManager
import com.pointerplay.music.data.local.AudioTrimmerEngine
import com.pointerplay.music.data.local.BackgroundImageManager
import com.pointerplay.music.data.local.FileOperationResult
import com.pointerplay.music.data.local.PointerPlayDatabase
import com.pointerplay.music.data.local.ResolvedTrackInfo
import com.pointerplay.music.data.local.ToneFollowUpAction
import com.pointerplay.music.data.local.ToneTarget
import com.pointerplay.music.data.model.AlbumGroup
import com.pointerplay.music.data.model.ArtistGroup
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.data.model.PlaylistRecord
import com.pointerplay.music.data.repository.MediaStoreAudioRepository
import com.pointerplay.music.data.repository.PlaylistRepository
import com.pointerplay.music.data.repository.SharedPreferencesSettingsRepository
import com.pointerplay.music.data.repository.TrackBackgroundRepository
import com.pointerplay.music.service.AudioEffectsBus
import com.pointerplay.music.ui.components.AddToPlaylistPickerSheet
import com.pointerplay.music.ui.components.AmbientBackdropLayer
import com.pointerplay.music.ui.components.ClearAllBackgroundsDialog
import com.pointerplay.music.ui.components.CreateOrRenamePlaylistDialog
import com.pointerplay.music.ui.components.DeletePlaylistDialog
import com.pointerplay.music.ui.components.DeleteTracksConfirmDialog
import com.pointerplay.music.ui.components.FloatingMiniPlayer
import com.pointerplay.music.ui.components.GlassToastOverlay
import com.pointerplay.music.ui.components.MidnightBackdropContainer
import com.pointerplay.music.ui.components.PermissionScreen
import com.pointerplay.music.ui.components.RenameTrackDialog
import com.pointerplay.music.ui.components.SleepTimerSheet
import com.pointerplay.music.ui.components.SongBackgroundSheet
import com.pointerplay.music.ui.components.SongInfoDialog
import com.pointerplay.music.ui.components.TonePickerSheet
import com.pointerplay.music.ui.components.TrackDetailsSheet
import com.pointerplay.music.ui.components.WriteSettingsPermissionDialog
import com.pointerplay.music.ui.screens.AudioTrimmerScreen
import com.pointerplay.music.ui.screens.EqualizerScreen
import com.pointerplay.music.ui.screens.GroupedSongsOverlayScreen
import com.pointerplay.music.ui.screens.NowPlayingScreen
import com.pointerplay.music.ui.screens.PlaylistDetailScreen
import com.pointerplay.music.ui.screens.SettingsScreen
import com.pointerplay.music.ui.screens.SongListScreen
import com.pointerplay.music.ui.screens.TrimmerMode
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.PointerPlayTheme
import com.pointerplay.music.ui.util.canWriteSystemSettings
import com.pointerplay.music.ui.util.findActivity
import com.pointerplay.music.ui.util.hasAudioPermission
import com.pointerplay.music.ui.util.openAppSettings
import com.pointerplay.music.ui.util.openSoundSettings
import com.pointerplay.music.ui.util.openWhatsAppToneSettings
import com.pointerplay.music.ui.util.openWriteSettingsScreen
import com.pointerplay.music.ui.util.requiredAudioPermission
import com.pointerplay.music.viewmodel.SongListViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private sealed interface PendingScopedStorageAction {
    data class Rename(
        val track: AudioTrack,
        val sanitizedBaseName: String
    ) : PendingScopedStorageAction

    data class Delete(
        val tracks: List<AudioTrack>,
        val alreadyDeletedIds: List<Long>,
        val onComplete: (() -> Unit)?
    ) : PendingScopedStorageAction

    data class OverwriteOriginal(
        val track: AudioTrack,
        val tempFile: File,
        val newDurationMs: Long
    ) : PendingScopedStorageAction

    data class DeleteReplacedOriginal(
        val oldTrack: AudioTrack
    ) : PendingScopedStorageAction
}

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
    var showEqualizer by rememberSaveable { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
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

    // Step 5: File operations & Audio Trimmer overlay state.
    var renameTargetTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var deleteConfirmTracks by remember { mutableStateOf<List<AudioTrack>?>(null) }
    var deleteConfirmCallback by remember { mutableStateOf<(() -> Unit)?>(null) }
    var songInfoTargetTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var nowPlayingDetailsTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var tonePickerTargetTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var trimmerTargetTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var trimmerMode by remember { mutableStateOf<TrimmerMode>(TrimmerMode.EditMainSong) }
    var lastTrimmerTargetTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var showWriteSettingsDialog by remember { mutableStateOf(false) }
    var awaitingWriteSettingsReturn by remember { mutableStateOf(false) }
    var pendingRingtoneTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var pendingToneTargets by remember { mutableStateOf<Set<ToneTarget>>(setOf(ToneTarget.SIM1_RINGTONE)) }
    var pendingTrimRingtoneAutoTrigger by remember { mutableStateOf(false) }
    var trimRingtoneAutoTriggerToken by remember { mutableIntStateOf(0) }
    var pendingScopedAction by remember { mutableStateOf<PendingScopedStorageAction?>(null) }
    var pendingLegacyWriteRetry by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Remembered target for Photo Picker so results survive process/configuration recreation.
    var pendingBgIsGlobal by rememberSaveable { mutableStateOf(false) }
    var pendingBgTrackId by rememberSaveable { mutableStateOf<Long?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val audioFileManager = remember(context.applicationContext) {
        AudioFileManager(context.applicationContext)
    }
    val audioTrimmerEngine = remember(context.applicationContext) {
        AudioTrimmerEngine(context.applicationContext)
    }

    LaunchedEffect(context.applicationContext) {
        AudioEffectsBus.ensureLoaded(context.applicationContext)
    }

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
    LaunchedEffect(trimmerTargetTrack) { if (trimmerTargetTrack != null) lastTrimmerTargetTrack = trimmerTargetTrack }

    // Automatically dismiss Now Playing if deleting the last track emptied the queue.
    LaunchedEffect(uiState.playback.hasTrack) {
        if (!uiState.playback.hasTrack && showNowPlaying) {
            showNowPlaying = false
        }
    }

    val legacyWritePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val retry = pendingLegacyWriteRetry
        pendingLegacyWriteRetry = null
        if (granted) {
            retry?.invoke()
        } else {
            viewModel.showToast("Storage write permission is required")
        }
    }

    val scopedActionRunner = remember {
        object {
            var run: (PendingScopedStorageAction, Boolean) -> Unit = { _, _ -> }
        }
    }

    val intentSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val action = pendingScopedAction
        pendingScopedAction = null
        if (action == null) return@rememberLauncherForActivityResult

        if (result.resultCode == Activity.RESULT_OK) {
            when (action) {
                is PendingScopedStorageAction.Rename -> {
                    scopedActionRunner.run(action, true)
                }
                is PendingScopedStorageAction.Delete -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val ids = action.tracks.map { it.id }
                        val msg = if (ids.size == 1) {
                            "Deleted \"${action.tracks.first().title}\""
                        } else {
                            "Deleted ${ids.size} songs"
                        }
                        if (trimmerTargetTrack?.id in ids) trimmerTargetTrack = null
                        viewModel.onTracksDeleted(ids, msg)
                        action.onComplete?.invoke()
                    } else {
                        // Android 10 (API 29): retry remaining tracks after RecoverableSecurityException approval.
                        scopedActionRunner.run(action, true)
                    }
                }
                is PendingScopedStorageAction.OverwriteOriginal -> {
                    scopedActionRunner.run(action, true)
                }
                is PendingScopedStorageAction.DeleteReplacedOriginal -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        viewModel.showToast("Updated \"${action.oldTrack.title}\"")
                        viewModel.scanLibrary()
                    } else {
                        scopedActionRunner.run(action, true)
                    }
                }
            }
        } else {
            when (action) {
                is PendingScopedStorageAction.Rename -> viewModel.showToast("Rename cancelled")
                is PendingScopedStorageAction.Delete -> {
                    if (action.alreadyDeletedIds.isNotEmpty()) {
                        viewModel.onTracksDeleted(
                            action.alreadyDeletedIds,
                            "Deleted ${action.alreadyDeletedIds.size} song(s)"
                        )
                    } else {
                        viewModel.showToast("Delete cancelled")
                    }
                }
                is PendingScopedStorageAction.OverwriteOriginal -> {
                    runCatching { if (action.tempFile.exists()) action.tempFile.delete() }
                    viewModel.showToast("Edit cancelled — original song unchanged")
                }
                is PendingScopedStorageAction.DeleteReplacedOriginal -> {
                    viewModel.showToast("Updated song saved; original file was kept")
                    viewModel.scanLibrary()
                }
            }
        }
    }

    scopedActionRunner.run = { action, isRetry ->
        coroutineScope.launch {
            when (action) {
                is PendingScopedStorageAction.Rename -> {
                    when (val outcome = audioFileManager.renameTrack(action.track, action.sanitizedBaseName)) {
                        is FileOperationResult.Success -> {
                            val updated = outcome.updatedTrack
                            if (updated != null) {
                                viewModel.onTrackRenamed(updated, outcome.message)
                            } else {
                                viewModel.showToast(outcome.message)
                            }
                        }
                        is FileOperationResult.NeedsIntentSender -> {
                            if (isRetry) {
                                viewModel.showToast("Couldn't obtain permission to rename file")
                            } else {
                                pendingScopedAction = action
                                runCatching {
                                    intentSenderLauncher.launch(IntentSenderRequest.Builder(outcome.intentSender).build())
                                }.onFailure {
                                    pendingScopedAction = null
                                    viewModel.showToast("Unable to open rename permission prompt")
                                }
                            }
                        }
                        FileOperationResult.NeedsLegacyWritePermission -> {
                            pendingLegacyWriteRetry = { scopedActionRunner.run(action, true) }
                            legacyWritePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        }
                        FileOperationResult.NeedsWriteSettings -> Unit
                        is FileOperationResult.ToneReport -> Unit
                        is FileOperationResult.Error -> viewModel.showToast(outcome.message)
                    }
                }

                is PendingScopedStorageAction.Delete -> {
                    val remaining = action.tracks.filterNot { it.id in action.alreadyDeletedIds }
                    if (remaining.isEmpty()) {
                        val ids = action.alreadyDeletedIds
                        val msg = if (ids.size == 1) "Deleted 1 song" else "Deleted ${ids.size} songs"
                        if (trimmerTargetTrack?.id in ids) trimmerTargetTrack = null
                        viewModel.onTracksDeleted(ids, msg)
                        action.onComplete?.invoke()
                        return@launch
                    }

                    when (val outcome = audioFileManager.deleteTracks(remaining)) {
                        is FileOperationResult.Success -> {
                            val allDeleted = (action.alreadyDeletedIds + outcome.deletedTrackIds).distinct()
                            val msg = if (allDeleted.size == 1) {
                                outcome.message
                            } else {
                                "Deleted ${allDeleted.size} songs"
                            }
                            if (trimmerTargetTrack?.id in allDeleted) trimmerTargetTrack = null
                            viewModel.onTracksDeleted(allDeleted, msg)
                            action.onComplete?.invoke()
                        }
                        is FileOperationResult.NeedsIntentSender -> {
                            val mergedDeleted = (action.alreadyDeletedIds + outcome.alreadyDeletedIds).distinct()
                            pendingScopedAction = action.copy(alreadyDeletedIds = mergedDeleted)
                            runCatching {
                                intentSenderLauncher.launch(IntentSenderRequest.Builder(outcome.intentSender).build())
                            }.onFailure {
                                pendingScopedAction = null
                                if (mergedDeleted.isNotEmpty()) {
                                    viewModel.onTracksDeleted(mergedDeleted, "Deleted ${mergedDeleted.size} song(s)")
                                } else {
                                    viewModel.showToast("Unable to open delete confirmation")
                                }
                            }
                        }
                        FileOperationResult.NeedsLegacyWritePermission -> {
                            pendingLegacyWriteRetry = { scopedActionRunner.run(action, true) }
                            legacyWritePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        }
                        FileOperationResult.NeedsWriteSettings -> Unit
                        is FileOperationResult.ToneReport -> Unit
                        is FileOperationResult.Error -> {
                            if (action.alreadyDeletedIds.isNotEmpty()) {
                                viewModel.onTracksDeleted(
                                    action.alreadyDeletedIds,
                                    "Partially deleted ${action.alreadyDeletedIds.size} song(s)"
                                )
                            } else {
                                viewModel.showToast(outcome.message)
                            }
                        }
                    }
                }

                is PendingScopedStorageAction.OverwriteOriginal -> {
                    when (val outcome = audioFileManager.overwriteOriginalAudio(
                        track = action.track,
                        editedTempFile = action.tempFile,
                        newDurationMs = action.newDurationMs
                    )) {
                        is FileOperationResult.Success -> {
                            runCatching { if (action.tempFile.exists()) action.tempFile.delete() }
                            trimmerTargetTrack = null
                            val updated = outcome.updatedTrack
                            if (updated != null) {
                                viewModel.onOriginalTrackOverwritten(updated, outcome.message)
                            } else {
                                viewModel.showToast(outcome.message)
                                viewModel.scanLibrary()
                            }
                        }
                        is FileOperationResult.NeedsIntentSender -> {
                            if (isRetry) {
                                runCatching { if (action.tempFile.exists()) action.tempFile.delete() }
                                viewModel.showToast("Permission denied updating original song")
                            } else {
                                pendingScopedAction = action
                                runCatching {
                                    intentSenderLauncher.launch(IntentSenderRequest.Builder(outcome.intentSender).build())
                                }.onFailure {
                                    pendingScopedAction = null
                                    runCatching { if (action.tempFile.exists()) action.tempFile.delete() }
                                    viewModel.showToast("Unable to request write permission")
                                }
                            }
                        }
                        FileOperationResult.NeedsLegacyWritePermission -> {
                            pendingLegacyWriteRetry = { scopedActionRunner.run(action, true) }
                            legacyWritePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        }
                        FileOperationResult.NeedsWriteSettings -> Unit
                        is FileOperationResult.ToneReport -> Unit
                        is FileOperationResult.Error -> {
                            runCatching { if (action.tempFile.exists()) action.tempFile.delete() }
                            viewModel.showToast(outcome.message)
                        }
                    }
                }

                is PendingScopedStorageAction.DeleteReplacedOriginal -> {
                    when (val outcome = audioFileManager.deleteTracks(listOf(action.oldTrack))) {
                        is FileOperationResult.Success -> {
                            viewModel.showToast("Updated \"${action.oldTrack.title}\"")
                            viewModel.scanLibrary()
                        }
                        is FileOperationResult.NeedsIntentSender -> {
                            if (isRetry) {
                                viewModel.showToast("Updated song saved; original file was kept")
                                viewModel.scanLibrary()
                            } else {
                                pendingScopedAction = action
                                runCatching {
                                    intentSenderLauncher.launch(IntentSenderRequest.Builder(outcome.intentSender).build())
                                }.onFailure {
                                    pendingScopedAction = null
                                    viewModel.showToast("Updated song saved; original file was kept")
                                    viewModel.scanLibrary()
                                }
                            }
                        }
                        FileOperationResult.NeedsLegacyWritePermission -> {
                            pendingLegacyWriteRetry = { scopedActionRunner.run(action, true) }
                            legacyWritePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        }
                        FileOperationResult.NeedsWriteSettings -> Unit
                        is FileOperationResult.ToneReport -> Unit
                        is FileOperationResult.Error -> {
                            viewModel.showToast("Updated song saved; original file was kept")
                            viewModel.scanLibrary()
                        }
                    }
                }
            }
        }
    }

    fun executeScopedAction(action: PendingScopedStorageAction, isRetry: Boolean) {
        scopedActionRunner.run(action, isRetry)
    }

    fun requestDeleteTracks(tracks: List<AudioTrack>, onComplete: (() -> Unit)? = null) {
        if (tracks.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11+ displays its own OS confirmation dialog via MediaStore.createDeleteRequest.
            executeScopedAction(
                PendingScopedStorageAction.Delete(
                    tracks = tracks,
                    alreadyDeletedIds = emptyList(),
                    onComplete = onComplete
                ),
                false
            )
        } else {
            // Android 8–10: show our Liquid Glass confirmation dialog before deleting.
            deleteConfirmTracks = tracks
            deleteConfirmCallback = onComplete
        }
    }

    fun openTonePicker(track: AudioTrack) {
        tonePickerTargetTrack = track
    }

    fun executeSetAsToneTargets(track: AudioTrack, targets: Set<ToneTarget>) {
        if (targets.isEmpty()) return
        if (!canWriteSystemSettings(context)) {
            pendingRingtoneTrack = track
            pendingToneTargets = targets
            pendingTrimRingtoneAutoTrigger = false
            showWriteSettingsDialog = true
            return
        }
        coroutineScope.launch {
            when (val outcome = audioFileManager.setTrackAsToneTargets(track, targets)) {
                is FileOperationResult.ToneReport -> {
                    viewModel.showToast(
                        message = outcome.report.message,
                        actions = outcome.report.actions
                    )
                }
                is FileOperationResult.Success -> viewModel.showToast(outcome.message)
                FileOperationResult.NeedsWriteSettings -> {
                    pendingRingtoneTrack = track
                    pendingToneTargets = targets
                    pendingTrimRingtoneAutoTrigger = false
                    showWriteSettingsDialog = true
                }
                FileOperationResult.NeedsLegacyWritePermission -> {
                    pendingLegacyWriteRetry = { executeSetAsToneTargets(track, targets) }
                    legacyWritePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
                is FileOperationResult.NeedsIntentSender -> Unit
                is FileOperationResult.Error -> viewModel.showToast(outcome.message)
            }
        }
    }

    fun shareTrack(track: AudioTrack) {
        runCatching {
            context.startActivity(audioFileManager.buildShareIntent(track))
        }.onFailure {
            viewModel.showToast("No app available to share this audio file")
        }
    }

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

    // Re-check audio & WRITE_SETTINGS permissions whenever the user returns from system Settings.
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
                if (awaitingWriteSettingsReturn) {
                    awaitingWriteSettingsReturn = false
                    if (canWriteSystemSettings(context)) {
                        if (pendingTrimRingtoneAutoTrigger && trimmerTargetTrack != null) {
                            pendingTrimRingtoneAutoTrigger = false
                            trimRingtoneAutoTriggerToken += 1
                        } else {
                            val ringtoneTarget = pendingRingtoneTrack
                            val chosenTargets = pendingToneTargets
                            pendingRingtoneTrack = null
                            if (ringtoneTarget != null && chosenTargets.isNotEmpty()) {
                                executeSetAsToneTargets(ringtoneTarget, chosenTargets)
                            }
                        }
                    } else {
                        pendingRingtoneTrack = null
                        pendingTrimRingtoneAutoTrigger = false
                        viewModel.showToast("Ringtone permission not granted")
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
        !showEqualizer &&
        trimmerTargetTrack == null &&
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
                    onTrimTrack = { track ->
                        trimmerMode = TrimmerMode.EditMainSong
                        trimmerTargetTrack = track
                    },
                    onRenameTrack = { track -> renameTargetTrack = track },
                    onDeleteTracks = { tracks, onComplete -> requestDeleteTracks(tracks, onComplete) },
                    onSetAsRingtone = { track -> openTonePicker(track) },
                    onShareTrack = { track -> shareTrack(track) },
                    onShowSongInfo = { track -> songInfoTargetTrack = track },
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
                                onRemoveSongBackground = { track -> viewModel.removeTrackBackground(track.id) },
                                onTrimTrack = { track ->
                                    trimmerMode = TrimmerMode.EditMainSong
                                    trimmerTargetTrack = track
                                },
                                onRenameTrack = { track -> renameTargetTrack = track },
                                onDeleteTrack = { track -> requestDeleteTracks(listOf(track), null) },
                                onSetAsRingtone = { track -> openTonePicker(track) },
                                onShareTrack = { track -> shareTrack(track) },
                                onShowSongInfo = { track -> songInfoTargetTrack = track }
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
                                onRemoveSongBackground = { track -> viewModel.removeTrackBackground(track.id) },
                                onTrimTrack = { track ->
                                    trimmerMode = TrimmerMode.EditMainSong
                                    trimmerTargetTrack = track
                                },
                                onRenameTrack = { track -> renameTargetTrack = track },
                                onDeleteTrack = { track -> requestDeleteTracks(listOf(track), null) },
                                onSetAsRingtone = { track -> openTonePicker(track) },
                                onShareTrack = { track -> shareTrack(track) },
                                onShowSongInfo = { track -> songInfoTargetTrack = track }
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
                                onTrimTrack = { track ->
                                    trimmerMode = TrimmerMode.EditMainSong
                                    trimmerTargetTrack = track
                                },
                                onRenameTrack = { track -> renameTargetTrack = track },
                                onDeleteTrack = { track -> requestDeleteTracks(listOf(track), null) },
                                onSetAsRingtone = { track -> openTonePicker(track) },
                                onShareTrack = { track -> shareTrack(track) },
                                onShowSongInfo = { track -> songInfoTargetTrack = track },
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
                            onOpenEqualizer = { showEqualizer = true },
                            onOpenSleepTimer = { showSleepTimerSheet = true },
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
                            },
                            onTrimClick = {
                                if (currentTrack != null) {
                                    trimmerMode = TrimmerMode.EditMainSong
                                    trimmerTargetTrack = currentTrack
                                }
                            },
                            onMoreClick = {
                                if (currentTrack != null) {
                                    nowPlayingDetailsTrack = currentTrack
                                }
                            },
                            onOpenSleepTimer = { showSleepTimerSheet = true }
                        )
                    }
                }

                // Layer 5b: Full-screen Native Audio Trimmer overlay (above Now Playing).
                AnimatedVisibility(
                    visible = trimmerTargetTrack != null,
                    enter = fadeIn(tween(200)) + slideInVertically(
                        initialOffsetY = { it / 4 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    exit = fadeOut(tween(160)) + slideOutVertically(
                        targetOffsetY = { it / 4 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                ) {
                    val activeTrimTrack = trimmerTargetTrack ?: lastTrimmerTargetTrack
                    if (activeTrimTrack != null) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AmbientBackdropLayer(crossfade = true)
                            AudioTrimmerScreen(
                                track = activeTrimTrack,
                                mode = trimmerMode,
                                trimmerEngine = audioTrimmerEngine,
                                fileManager = audioFileManager,
                                ringtoneAutoTriggerToken = trimRingtoneAutoTriggerToken,
                                onPauseMainPlayback = viewModel::pausePlayback,
                                onRequestWriteSettings = { targets ->
                                    pendingTrimRingtoneAutoTrigger = true
                                    pendingRingtoneTrack = null
                                    pendingToneTargets = targets
                                    showWriteSettingsDialog = true
                                },
                                onRequestLegacyWritePermission = {
                                    legacyWritePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                                },
                                onSaveEditedOriginal = { originalTrack, tempFile, newDurationMs ->
                                    if (audioFileManager.isMp4ReplaceableTrack(originalTrack)) {
                                        executeScopedAction(
                                            PendingScopedStorageAction.OverwriteOriginal(
                                                track = originalTrack,
                                                tempFile = tempFile,
                                                newDurationMs = newDurationMs
                                            ),
                                            false
                                        )
                                    } else {
                                        coroutineScope.launch {
                                            when (val inserted = audioFileManager.insertReplacementM4a(
                                                originalTrack = originalTrack,
                                                editedTempFile = tempFile,
                                                newDurationMs = newDurationMs
                                            )) {
                                                is FileOperationResult.Success -> {
                                                    runCatching { if (tempFile.exists()) tempFile.delete() }
                                                    trimmerTargetTrack = null
                                                    val newTrack = inserted.updatedTrack
                                                    if (newTrack != null) {
                                                        viewModel.onOriginalTrackReplacedWithNewId(
                                                            oldTrackId = originalTrack.id,
                                                            newTrack = newTrack,
                                                            message = "Updating \"${newTrack.title}\"…",
                                                            onMigrated = {
                                                                executeScopedAction(
                                                                    PendingScopedStorageAction.DeleteReplacedOriginal(originalTrack),
                                                                    false
                                                                )
                                                            }
                                                        )
                                                    } else {
                                                        viewModel.showToast(inserted.message)
                                                        viewModel.scanLibrary()
                                                    }
                                                }
                                                FileOperationResult.NeedsLegacyWritePermission -> {
                                                    pendingLegacyWriteRetry = {
                                                        coroutineScope.launch {
                                                            val retry = audioFileManager.insertReplacementM4a(
                                                                originalTrack = originalTrack,
                                                                editedTempFile = tempFile,
                                                                newDurationMs = newDurationMs
                                                            )
                                                            runCatching { if (tempFile.exists()) tempFile.delete() }
                                                            trimmerTargetTrack = null
                                                            if (retry is FileOperationResult.Success && retry.updatedTrack != null) {
                                                                viewModel.onOriginalTrackReplacedWithNewId(
                                                                    oldTrackId = originalTrack.id,
                                                                    newTrack = retry.updatedTrack,
                                                                    message = "Updated \"${retry.updatedTrack.title}\"",
                                                                    onMigrated = {
                                                                        executeScopedAction(
                                                                            PendingScopedStorageAction.DeleteReplacedOriginal(originalTrack),
                                                                            false
                                                                        )
                                                                    }
                                                                )
                                                            } else if (retry is FileOperationResult.Error) {
                                                                viewModel.showToast(retry.message)
                                                            }
                                                        }
                                                    }
                                                    legacyWritePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                                                }
                                                is FileOperationResult.Error -> {
                                                    runCatching { if (tempFile.exists()) tempFile.delete() }
                                                    viewModel.showToast(inserted.message)
                                                }
                                                else -> {
                                                    runCatching { if (tempFile.exists()) tempFile.delete() }
                                                }
                                            }
                                        }
                                    }
                                },
                                onToneSaved = { message, actions ->
                                    trimmerTargetTrack = null
                                    viewModel.onTrimCompleted(message, actions)
                                },
                                onError = { message ->
                                    viewModel.showToast(message)
                                },
                                onDismiss = { trimmerTargetTrack = null }
                            )
                        }
                    }
                }

                // Layer 5c: Full-screen Liquid Glass Equalizer overlay (above Now Playing & Settings).
                AnimatedVisibility(
                    visible = showEqualizer,
                    enter = fadeIn(tween(200)) + slideInHorizontally(
                        initialOffsetX = { it / 4 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    exit = fadeOut(tween(160)) + slideOutHorizontally(
                        targetOffsetX = { it / 4 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AmbientBackdropLayer(crossfade = true)
                        EqualizerScreen(onBack = { showEqualizer = false })
                    }
                }

                // Layer 6: Floating Liquid Glass confirmation toast / actionable tone banner.
                GlassToastOverlay(
                    toast = uiState.toastMessage,
                    onDismiss = viewModel::dismissToast,
                    onActionClick = { action ->
                        when (action) {
                            ToneFollowUpAction.OPEN_SOUND_SETTINGS -> openSoundSettings(context)
                            ToneFollowUpAction.OPEN_WHATSAPP_SETTINGS -> openWhatsAppToneSettings(context)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 12.dp, start = 16.dp, end = 16.dp)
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

            // Step 5: Rename Song / File Glass Dialog (preserves original file extension).
            renameTargetTrack?.let { target ->
                val split = remember(target.id, target.displayName, target.filePath) {
                    audioFileManager.splitFileName(target)
                }
                RenameTrackDialog(
                    initialBaseName = split.baseName,
                    extensionWithDot = split.extensionWithDot,
                    sanitize = audioFileManager::sanitizeFileName,
                    onConfirm = { sanitizedBase ->
                        renameTargetTrack = null
                        executeScopedAction(
                            PendingScopedStorageAction.Rename(
                                track = target,
                                sanitizedBaseName = sanitizedBase
                            ),
                            false
                        )
                    },
                    onDismiss = { renameTargetTrack = null }
                )
            }

            // Step 5: Delete Confirmation Glass Dialog (used on API 26–29 where OS has no system dialog).
            deleteConfirmTracks?.let { targets ->
                DeleteTracksConfirmDialog(
                    tracks = targets,
                    onConfirmDelete = {
                        val callback = deleteConfirmCallback
                        deleteConfirmTracks = null
                        deleteConfirmCallback = null
                        executeScopedAction(
                            PendingScopedStorageAction.Delete(
                                tracks = targets,
                                alreadyDeletedIds = emptyList(),
                                onComplete = callback
                            ),
                            false
                        )
                    },
                    onDismiss = {
                        deleteConfirmTracks = null
                        deleteConfirmCallback = null
                    }
                )
            }

            // Now Playing top-right 3-dot Song Options Glass Bottom Sheet (hides duplicate Add to Playlist & Song Background).
            nowPlayingDetailsTrack?.let { track ->
                TrackDetailsSheet(
                    track = track,
                    onDismiss = { nowPlayingDetailsTrack = null },
                    showNowPlayingQuickActions = false,
                    onOpenEqualizer = {
                        nowPlayingDetailsTrack = null
                        showEqualizer = true
                    },
                    onOpenSleepTimer = {
                        nowPlayingDetailsTrack = null
                        showSleepTimerSheet = true
                    },
                    onTrimAudio = {
                        nowPlayingDetailsTrack = null
                        trimmerMode = TrimmerMode.EditMainSong
                        trimmerTargetTrack = track
                    },
                    onRenameTrack = {
                        nowPlayingDetailsTrack = null
                        renameTargetTrack = track
                    },
                    onSetAsRingtone = {
                        nowPlayingDetailsTrack = null
                        openTonePicker(track)
                    },
                    onShareTrack = {
                        nowPlayingDetailsTrack = null
                        shareTrack(track)
                    },
                    onShowSongInfo = {
                        nowPlayingDetailsTrack = null
                        songInfoTargetTrack = track
                    },
                    onDeleteTrack = {
                        nowPlayingDetailsTrack = null
                        requestDeleteTracks(listOf(track), null)
                    }
                )
            }

            // Step 6: Background-safe Sleep Timer Liquid Glass Sheet.
            if (showSleepTimerSheet) {
                SleepTimerSheet(onDismiss = { showSleepTimerSheet = false })
            }

            // Multi-Target "Set as Ringtone / Alarm" Liquid Glass Picker Sheet.
            tonePickerTargetTrack?.let { track ->
                TonePickerSheet(
                    track = track,
                    onApplyFullSong = { targets ->
                        tonePickerTargetTrack = null
                        executeSetAsToneTargets(track, targets)
                    },
                    onSelectCustomPortion = { targets ->
                        tonePickerTargetTrack = null
                        trimmerMode = TrimmerMode.CustomTone(targets)
                        trimmerTargetTrack = track
                    },
                    onDismiss = { tonePickerTargetTrack = null }
                )
            }

            // Step 5: WRITE_SETTINGS Explanation Glass Dialog for setting default ringtone.
            if (showWriteSettingsDialog) {
                WriteSettingsPermissionDialog(
                    onOpenSettings = {
                        showWriteSettingsDialog = false
                        awaitingWriteSettingsReturn = true
                        runCatching {
                            openWriteSettingsScreen(context)
                        }.onFailure {
                            awaitingWriteSettingsReturn = false
                            pendingRingtoneTrack = null
                            pendingTrimRingtoneAutoTrigger = false
                            viewModel.showToast("Unable to open system settings")
                        }
                    },
                    onDismiss = {
                        showWriteSettingsDialog = false
                        pendingRingtoneTrack = null
                        pendingTrimRingtoneAutoTrigger = false
                    }
                )
            }

            // Step 5 Bonus: Song Info Liquid Glass Modal.
            songInfoTargetTrack?.let { target ->
                val resolvedInfo by produceState(
                    initialValue = ResolvedTrackInfo(
                        fileSizeBytes = target.fileSizeBytes,
                        mimeType = target.mimeType,
                        displayName = target.displayName,
                        folderPath = if (target.filePath.isNotBlank()) {
                            java.io.File(target.filePath).parent.orEmpty().ifBlank { "Internal Storage" }
                        } else {
                            "MediaStore Audio"
                        }
                    ),
                    key1 = target.id
                ) {
                    value = withContext(Dispatchers.IO) {
                        audioFileManager.resolveTrackInfo(target)
                    }
                }
                SongInfoDialog(
                    track = target,
                    resolvedInfo = resolvedInfo,
                    onDismiss = { songInfoTargetTrack = null }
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
