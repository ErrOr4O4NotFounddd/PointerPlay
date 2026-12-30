package com.pointerplay.music.data.local

import android.app.RecoverableSecurityException
import android.content.ClipData
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.media.MediaScannerConnection
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.ui.util.hasLegacyWriteStoragePermission
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import kotlin.coroutines.resume

enum class ToneTarget(val label: String, val shortLabel: String) {
    SIM1_RINGTONE("SIM 1 Ringtone", "SIM 1"),
    SIM2_RINGTONE("SIM 2 Ringtone", "SIM 2"),
    ALARM("Alarm Tone", "Alarm"),
    WHATSAPP_NOTIFICATION("WhatsApp / Notification", "WhatsApp / Notif")
}

enum class ToneFollowUpAction {
    OPEN_SOUND_SETTINGS,
    OPEN_WHATSAPP_SETTINGS
}

data class ToneActionItem(
    val label: String,
    val action: ToneFollowUpAction
)

data class ToneApplyReport(
    val appliedTargets: List<ToneTarget>,
    val sim2SavedNeedsManual: Boolean,
    val whatsappSaved: Boolean,
    val message: String,
    val actions: List<ToneActionItem>,
    val errors: List<String> = emptyList()
)

data class SplitFileName(
    val baseName: String,
    val extensionWithDot: String
)

sealed interface FileOperationResult {
    data class Success(
        val message: String,
        val updatedTrack: AudioTrack? = null,
        val deletedTrackIds: List<Long> = emptyList(),
        val createdUri: Uri? = null
    ) : FileOperationResult

    data class ToneReport(
        val report: ToneApplyReport
    ) : FileOperationResult

    data class NeedsIntentSender(
        val intentSender: IntentSender,
        val alreadyDeletedIds: List<Long> = emptyList()
    ) : FileOperationResult

    data object NeedsLegacyWritePermission : FileOperationResult
    data object NeedsWriteSettings : FileOperationResult
    data class Error(val message: String) : FileOperationResult
}

data class ResolvedTrackInfo(
    val fileSizeBytes: Long,
    val mimeType: String,
    val displayName: String,
    val folderPath: String
)

/**
 * Handles Android 8–15 (API 26–35) Scoped Storage file operations on local audio tracks:
 * rename, single/multi delete, default ringtone export & assignment, share intents, and metadata lookup.
 */
class AudioFileManager(
    context: Context
) {
    private val appContext = context.applicationContext
    private val contentResolver = appContext.contentResolver

    fun splitFileName(track: AudioTrack): SplitFileName {
        val rawName = track.displayName
            .ifBlank { File(track.filePath).name }
            .trim()
        val dotIndex = rawName.lastIndexOf('.')
        if (dotIndex > 0 && dotIndex < rawName.lastIndex) {
            val base = rawName.substring(0, dotIndex).trim()
            val ext = rawName.substring(dotIndex).lowercase(Locale.US)
            if (ext.length in 2..6 && !ext.contains('/')) {
                return SplitFileName(
                    baseName = base.ifBlank { track.title },
                    extensionWithDot = ext
                )
            }
        }
        return SplitFileName(
            baseName = track.title.ifBlank { rawName.ifBlank { "Untitled" } },
            extensionWithDot = inferExtensionFromMime(track.mimeType)
        )
    }

    fun sanitizeFileName(raw: String): String {
        val cleaned = raw
            .replace(ILLEGAL_FILENAME_CHARS, "")
            .replace(CONTROL_CHARS, "")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
            .trim('.', ' ')
        return if (cleaned.length > MAX_BASE_NAME_LENGTH) {
            cleaned.substring(0, MAX_BASE_NAME_LENGTH).trimEnd('.', ' ')
        } else {
            cleaned
        }
    }

    fun resolveTrackInfo(track: AudioTrack): ResolvedTrackInfo {
        var size = track.fileSizeBytes
        var mime = track.mimeType
        var displayName = track.displayName
        val path = track.filePath

        if (size <= 0L || mime.isBlank() || displayName.isBlank()) {
            runCatching {
                contentResolver.query(
                    track.contentUri,
                    arrayOf(
                        MediaStore.Audio.Media.SIZE,
                        MediaStore.Audio.Media.MIME_TYPE,
                        MediaStore.Audio.Media.DISPLAY_NAME
                    ),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val sizeIdx = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                        val mimeIdx = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                        val nameIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                        if (size <= 0L && sizeIdx >= 0) size = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                        if (mime.isBlank() && mimeIdx >= 0) mime = cursor.getString(mimeIdx).orEmpty()
                        if (displayName.isBlank() && nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty()
                    }
                }
            }
        }
        if (size <= 0L && path.isNotBlank()) {
            size = runCatching { File(path).takeIf { it.exists() }?.length() ?: 0L }.getOrDefault(0L)
        }
        val folderPath = when {
            path.isNotBlank() -> File(path).parent.orEmpty().ifBlank { "Internal Storage" }
            else -> "MediaStore Audio"
        }
        return ResolvedTrackInfo(
            fileSizeBytes = size,
            mimeType = mime,
            displayName = displayName.ifBlank { File(path).name },
            folderPath = folderPath
        )
    }

    suspend fun renameTrack(
        track: AudioTrack,
        rawNewBaseName: String
    ): FileOperationResult = withContext(Dispatchers.IO) {
        val sanitizedBase = sanitizeFileName(rawNewBaseName)
        if (sanitizedBase.isEmpty()) {
            return@withContext FileOperationResult.Error("Please enter a valid file name.")
        }

        val split = splitFileName(track)
        val newDisplayName = "$sanitizedBase${split.extensionWithDot}"
        val currentDisplayName = track.displayName.ifBlank { File(track.filePath).name }

        if (sanitizedBase == track.title && newDisplayName == currentDisplayName) {
            return@withContext FileOperationResult.Success(
                message = "No changes made",
                updatedTrack = track
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return@withContext renameTrackScoped(track, sanitizedBase, newDisplayName)
        } else {
            return@withContext renameTrackLegacy(track, sanitizedBase, newDisplayName)
        }
    }

    private fun renameTrackScoped(
        track: AudioTrack,
        sanitizedBase: String,
        newDisplayName: String
    ): FileOperationResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return FileOperationResult.Error("Unsupported Android version for scoped rename.")
        }
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, newDisplayName)
            put(MediaStore.Audio.Media.TITLE, sanitizedBase)
        }
        return try {
            val rows = contentResolver.update(track.contentUri, values, null, null)
            if (rows <= 0) {
                // On Android 11+, request explicit user write consent via MediaStore.createWriteRequest.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val pi = MediaStore.createWriteRequest(contentResolver, listOf(track.contentUri))
                    return FileOperationResult.NeedsIntentSender(pi.intentSender)
                }
                return FileOperationResult.Error("Couldn't rename file on this device.")
            }
            val newPath = if (track.filePath.isNotBlank()) {
                val parent = File(track.filePath).parent
                if (!parent.isNullOrBlank()) File(parent, newDisplayName).absolutePath else track.filePath
            } else {
                track.filePath
            }
            val updated = track.copy(
                title = sanitizedBase,
                displayName = newDisplayName,
                filePath = newPath
            )
            FileOperationResult.Success(
                message = "Renamed to \"$sanitizedBase\"",
                updatedTrack = updated
            )
        } catch (rse: RecoverableSecurityException) {
            val sender = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                MediaStore.createWriteRequest(contentResolver, listOf(track.contentUri)).intentSender
            } else {
                rse.userAction.actionIntent.intentSender
            }
            FileOperationResult.NeedsIntentSender(sender)
        } catch (se: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val pi = MediaStore.createWriteRequest(contentResolver, listOf(track.contentUri))
                FileOperationResult.NeedsIntentSender(pi.intentSender)
            } else {
                FileOperationResult.Error(se.localizedMessage ?: "Permission denied while renaming file.")
            }
        } catch (e: IllegalArgumentException) {
            FileOperationResult.Error("A file named \"$newDisplayName\" may already exist in this folder.")
        } catch (e: Exception) {
            FileOperationResult.Error(e.localizedMessage ?: "Failed to rename audio file.")
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun renameTrackLegacy(
        track: AudioTrack,
        sanitizedBase: String,
        newDisplayName: String
    ): FileOperationResult {
        if (!hasLegacyWriteStoragePermission(appContext)) {
            return FileOperationResult.NeedsLegacyWritePermission
        }
        return try {
            var resolvedPath = track.filePath
            if (track.filePath.isNotBlank()) {
                val oldFile = File(track.filePath)
                val parent = oldFile.parentFile
                if (oldFile.exists() && parent != null) {
                    val targetFile = File(parent, newDisplayName)
                    if (targetFile.exists() && !targetFile.absolutePath.equals(oldFile.absolutePath, ignoreCase = true)) {
                        return FileOperationResult.Error("A file named \"$newDisplayName\" already exists.")
                    }
                    if (!oldFile.absolutePath.equals(targetFile.absolutePath, ignoreCase = false)) {
                        if (!oldFile.renameTo(targetFile)) {
                            return FileOperationResult.Error("Couldn't rename the audio file on storage.")
                        }
                    }
                    resolvedPath = targetFile.absolutePath
                }
            }

            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.TITLE, sanitizedBase)
                put(MediaStore.Audio.Media.DISPLAY_NAME, newDisplayName)
                if (resolvedPath.isNotBlank()) {
                    put(MediaStore.Audio.Media.DATA, resolvedPath)
                }
            }
            contentResolver.update(track.contentUri, values, null, null)

            if (resolvedPath.isNotBlank() && resolvedPath != track.filePath) {
                scanFileAsync(resolvedPath, track.mimeType.ifBlank { null })
            }

            val updated = track.copy(
                title = sanitizedBase,
                displayName = newDisplayName,
                filePath = resolvedPath
            )
            FileOperationResult.Success(
                message = "Renamed to \"$sanitizedBase\"",
                updatedTrack = updated
            )
        } catch (e: Exception) {
            FileOperationResult.Error(e.localizedMessage ?: "Failed to rename audio file.")
        }
    }

    suspend fun deleteTracks(
        tracks: List<AudioTrack>,
        skipCreateRequest: Boolean = false
    ): FileOperationResult = withContext(Dispatchers.IO) {
        if (tracks.isEmpty()) {
            return@withContext FileOperationResult.Error("No tracks selected to delete.")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!skipCreateRequest) {
                return@withContext try {
                    val pi = MediaStore.createDeleteRequest(
                        contentResolver,
                        tracks.map { it.contentUri }
                    )
                    FileOperationResult.NeedsIntentSender(pi.intentSender)
                } catch (e: Exception) {
                    FileOperationResult.Error(e.localizedMessage ?: "Unable to request delete confirmation.")
                }
            }
            val label = if (tracks.size == 1) "Deleted \"${tracks.first().title}\"" else "Deleted ${tracks.size} songs"
            return@withContext FileOperationResult.Success(
                message = label,
                deletedTrackIds = tracks.map { it.id }
            )
        }

        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            val deletedIds = mutableListOf<Long>()
            for (track in tracks) {
                try {
                    val count = contentResolver.delete(track.contentUri, null, null)
                    if (count > 0) {
                        deletedIds.add(track.id)
                    } else {
                        return@withContext FileOperationResult.Error(
                            "Couldn't delete \"${track.title}\"."
                        )
                    }
                } catch (rse: RecoverableSecurityException) {
                    return@withContext FileOperationResult.NeedsIntentSender(
                        intentSender = rse.userAction.actionIntent.intentSender,
                        alreadyDeletedIds = deletedIds
                    )
                } catch (e: Exception) {
                    return@withContext FileOperationResult.Error(
                        e.localizedMessage ?: "Failed to delete \"${track.title}\"."
                    )
                }
            }
            val label = if (deletedIds.size == 1) {
                "Deleted \"${tracks.first().title}\""
            } else {
                "Deleted ${deletedIds.size} songs"
            }
            return@withContext FileOperationResult.Success(
                message = label,
                deletedTrackIds = deletedIds
            )
        }

        // Legacy API 26–28 delete path.
        if (!hasLegacyWriteStoragePermission(appContext)) {
            return@withContext FileOperationResult.NeedsLegacyWritePermission
        }
        val deletedIds = mutableListOf<Long>()
        for (track in tracks) {
            try {
                val rows = contentResolver.delete(track.contentUri, null, null)
                if (track.filePath.isNotBlank()) {
                    val file = File(track.filePath)
                    if (file.exists()) {
                        file.delete()
                    }
                }
                if (rows > 0 || (track.filePath.isNotBlank() && !File(track.filePath).exists())) {
                    deletedIds.add(track.id)
                }
            } catch (e: Exception) {
                return@withContext FileOperationResult.Error(
                    e.localizedMessage ?: "Failed to delete \"${track.title}\"."
                )
            }
        }
        if (deletedIds.isEmpty()) {
            return@withContext FileOperationResult.Error("No files could be deleted.")
        }
        val label = if (deletedIds.size == 1) {
            "Deleted \"${tracks.first().title}\""
        } else {
            "Deleted ${deletedIds.size} songs"
        }
        return@withContext FileOperationResult.Success(
            message = label,
            deletedTrackIds = deletedIds
        )
    }

    suspend fun setTrackAsToneTargets(
        track: AudioTrack,
        targets: Set<ToneTarget>
    ): FileOperationResult = withContext(Dispatchers.IO) {
        if (targets.isEmpty()) {
            return@withContext FileOperationResult.Error("Select at least one tone target.")
        }
        if (!Settings.System.canWrite(appContext)) {
            return@withContext FileOperationResult.NeedsWriteSettings
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !hasLegacyWriteStoragePermission(appContext)) {
            return@withContext FileOperationResult.NeedsLegacyWritePermission
        }

        try {
            val split = splitFileName(track)
            val safeBase = sanitizeFileName(track.title.ifBlank { split.baseName })
                .ifBlank { "PointerPlay_Tone" }
            val ext = split.extensionWithDot.ifBlank { ".mp3" }
            val targetDisplayName = "$safeBase$ext"
            val targetMime = track.mimeType.ifBlank { inferMimeFromExtension(ext) }

            val needsRingtoneCopy = ToneTarget.SIM1_RINGTONE in targets ||
                ToneTarget.SIM2_RINGTONE in targets ||
                ToneTarget.WHATSAPP_NOTIFICATION in targets
            val needsAlarmCopy = ToneTarget.ALARM in targets
            val needsNotifCopy = ToneTarget.WHATSAPP_NOTIFICATION in targets

            val ringtoneUri = if (needsRingtoneCopy) {
                ensureMediaCopy(
                    sourceUri = track.contentUri,
                    parentDir = Environment.DIRECTORY_RINGTONES,
                    subfolder = RINGTONE_SUBFOLDER,
                    displayName = targetDisplayName,
                    title = safeBase,
                    artist = track.artist,
                    albumLabel = "PointerPlay Ringtones",
                    durationMs = track.duration,
                    mimeType = targetMime,
                    isRingtone = true,
                    isAlarm = false,
                    isNotification = false
                )
            } else {
                null
            }

            val alarmUri = if (needsAlarmCopy) {
                ensureMediaCopy(
                    sourceUri = track.contentUri,
                    parentDir = Environment.DIRECTORY_ALARMS,
                    subfolder = ALARM_SUBFOLDER,
                    displayName = targetDisplayName,
                    title = safeBase,
                    artist = track.artist,
                    albumLabel = "PointerPlay Alarms",
                    durationMs = track.duration,
                    mimeType = targetMime,
                    isRingtone = false,
                    isAlarm = true,
                    isNotification = false
                )
            } else {
                null
            }

            val notifUri = if (needsNotifCopy) {
                ensureMediaCopy(
                    sourceUri = track.contentUri,
                    parentDir = Environment.DIRECTORY_NOTIFICATIONS,
                    subfolder = NOTIFICATION_SUBFOLDER,
                    displayName = targetDisplayName,
                    title = safeBase,
                    artist = track.artist,
                    albumLabel = "PointerPlay Notifications",
                    durationMs = track.duration,
                    mimeType = targetMime,
                    isRingtone = false,
                    isAlarm = false,
                    isNotification = true
                )
            } else {
                null
            }

            val report = applyPreparedToneUris(
                targets = targets,
                ringtoneUri = ringtoneUri,
                alarmUri = alarmUri,
                notificationUri = notifUri
            )
            FileOperationResult.ToneReport(report)
        } catch (se: SecurityException) {
            FileOperationResult.Error(se.localizedMessage ?: "Permission denied updating device tones.")
        } catch (e: Exception) {
            FileOperationResult.Error(e.localizedMessage ?: "Failed to apply selected tones.")
        }
    }

    /**
     * Applies pre-registered MediaStore URIs to the requested device tone targets safely
     * across Android 8–15 OEM builds without crashing on restricted dual-SIM keys.
     */
    fun applyPreparedToneUris(
        targets: Set<ToneTarget>,
        ringtoneUri: Uri?,
        alarmUri: Uri?,
        notificationUri: Uri?
    ): ToneApplyReport {
        val applied = mutableListOf<ToneTarget>()
        val errors = mutableListOf<String>()
        var sim2NeedsManual = false
        val wantsWhatsApp = ToneTarget.WHATSAPP_NOTIFICATION in targets

        // 1. SIM 1 Ringtone
        if (ToneTarget.SIM1_RINGTONE in targets) {
            if (ringtoneUri == null) {
                errors.add("Could not prepare SIM 1 ringtone file.")
            } else {
                val ok = runCatching {
                    RingtoneManager.setActualDefaultRingtoneUri(
                        appContext,
                        RingtoneManager.TYPE_RINGTONE,
                        ringtoneUri
                    )
                    runCatching {
                        Settings.System.putString(
                            contentResolver,
                            Settings.System.RINGTONE,
                            ringtoneUri.toString()
                        )
                    }
                    true
                }.getOrElse { e ->
                    errors.add("SIM 1: ${e.localizedMessage ?: "permission error"}")
                    false
                }
                if (ok) applied.add(ToneTarget.SIM1_RINGTONE)
            }
        }

        // 2. SIM 2 Ringtone (best-effort across OEM keys + reflective RingtoneManager type 64)
        if (ToneTarget.SIM2_RINGTONE in targets) {
            if (ringtoneUri == null) {
                errors.add("Could not prepare SIM 2 ringtone file.")
            } else {
                val sim2Verified = tryApplySim2Ringtone(ringtoneUri)
                if (sim2Verified) {
                    applied.add(ToneTarget.SIM2_RINGTONE)
                } else {
                    sim2NeedsManual = true
                }
            }
        }

        // 3. Alarm Tone
        if (ToneTarget.ALARM in targets) {
            if (alarmUri == null) {
                errors.add("Could not prepare alarm tone file.")
            } else {
                val ok = runCatching {
                    RingtoneManager.setActualDefaultRingtoneUri(
                        appContext,
                        RingtoneManager.TYPE_ALARM,
                        alarmUri
                    )
                    true
                }.getOrElse { e ->
                    errors.add("Alarm: ${e.localizedMessage ?: "permission error"}")
                    false
                }
                if (ok) applied.add(ToneTarget.ALARM)
            }
        }

        // 4. WhatsApp / Notification Tone
        if (wantsWhatsApp) {
            if (notificationUri == null) {
                errors.add("Could not prepare notification tone file.")
            } else {
                val ok = runCatching {
                    RingtoneManager.setActualDefaultRingtoneUri(
                        appContext,
                        RingtoneManager.TYPE_NOTIFICATION,
                        notificationUri
                    )
                    true
                }.getOrElse { e ->
                    errors.add("Notification: ${e.localizedMessage ?: "permission error"}")
                    false
                }
                if (ok) applied.add(ToneTarget.WHATSAPP_NOTIFICATION)
            }
        }

        val actions = mutableListOf<ToneActionItem>()
        if (sim2NeedsManual) {
            actions.add(
                ToneActionItem(
                    label = "Open Sound Settings",
                    action = ToneFollowUpAction.OPEN_SOUND_SETTINGS
                )
            )
        }
        if (wantsWhatsApp && notificationUri != null) {
            actions.add(
                ToneActionItem(
                    label = "Open WhatsApp Tone Settings",
                    action = ToneFollowUpAction.OPEN_WHATSAPP_SETTINGS
                )
            )
        }

        val message = buildString {
            when {
                applied.isNotEmpty() -> {
                    val names = applied.joinToString(", ") { it.shortLabel }
                    append("Set $names")
                }
                sim2NeedsManual -> {
                    append("Saved to Ringtones/PointerPlay")
                }
                errors.isNotEmpty() -> {
                    append(errors.first())
                }
                else -> {
                    append("Tone operation complete")
                }
            }
            if (sim2NeedsManual) {
                if (applied.isNotEmpty()) append(" • ")
                append("SIM 2 saved to Ringtones/PointerPlay (select manually in Sound Settings)")
            }
            if (wantsWhatsApp && notificationUri != null && applied.contains(ToneTarget.WHATSAPP_NOTIFICATION)) {
                append(" • Ready for WhatsApp calls & messages")
            }
            if (applied.isNotEmpty() && errors.isNotEmpty()) {
                append(" • ${errors.first()}")
            }
        }

        return ToneApplyReport(
            appliedTargets = applied,
            sim2SavedNeedsManual = sim2NeedsManual,
            whatsappSaved = wantsWhatsApp && notificationUri != null,
            message = message,
            actions = actions,
            errors = errors
        )
    }

    private fun tryApplySim2Ringtone(ringtoneUri: Uri): Boolean {
        val uriString = ringtoneUri.toString()
        var verified = false

        for (key in SIM2_SYSTEM_KEYS) {
            val wroteAndMatched = runCatching {
                val wrote = Settings.System.putString(contentResolver, key, uriString)
                val readBack = Settings.System.getString(contentResolver, key)
                wrote && readBack == uriString
            }.getOrDefault(false)
            if (wroteAndMatched) {
                verified = true
            }
        }

        // Reflective fallback for dual-SIM OEM ROMs supporting RingtoneManager type 64 (TYPE_RINGTONE_2).
        val reflectiveMatched = runCatching {
            val setMethod = RingtoneManager::class.java.getMethod(
                "setActualDefaultRingtoneUri",
                Context::class.java,
                Int::class.javaPrimitiveType,
                Uri::class.java
            )
            setMethod.invoke(null, appContext, SIM2_RINGTONE_TYPE_REFLECTIVE, ringtoneUri)

            val getMethod = RingtoneManager::class.java.getMethod(
                "getActualDefaultRingtoneUri",
                Context::class.java,
                Int::class.javaPrimitiveType
            )
            val current = getMethod.invoke(null, appContext, SIM2_RINGTONE_TYPE_REFLECTIVE) as? Uri
            current == ringtoneUri
        }.getOrDefault(false)

        return verified || reflectiveMatched
    }

    private suspend fun ensureMediaCopy(
        sourceUri: Uri,
        parentDir: String,
        subfolder: String,
        displayName: String,
        title: String,
        artist: String,
        albumLabel: String,
        durationMs: Long,
        mimeType: String,
        isRingtone: Boolean,
        isAlarm: Boolean,
        isNotification: Boolean
    ): Uri? {
        return findExistingMediaUri(
            parentDir = parentDir,
            subfolder = subfolder,
            displayName = displayName,
            isRingtone = isRingtone,
            isAlarm = isAlarm,
            isNotification = isNotification
        ) ?: copyAudioIntoFolder(
            sourceUri = sourceUri,
            parentDir = parentDir,
            subfolder = subfolder,
            displayName = displayName,
            title = title,
            artist = artist,
            albumLabel = albumLabel,
            durationMs = durationMs,
            mimeType = mimeType,
            isRingtone = isRingtone,
            isAlarm = isAlarm,
            isNotification = isNotification
        )
    }

    suspend fun setTrackAsRingtone(track: AudioTrack): FileOperationResult =
        setTrackAsToneTargets(track, setOf(ToneTarget.SIM1_RINGTONE))

    fun applyRingtoneUri(ringtoneUri: Uri): FileOperationResult {
        if (!Settings.System.canWrite(appContext)) {
            return FileOperationResult.NeedsWriteSettings
        }
        val report = applyPreparedToneUris(
            targets = setOf(ToneTarget.SIM1_RINGTONE),
            ringtoneUri = ringtoneUri,
            alarmUri = null,
            notificationUri = null
        )
        return FileOperationResult.ToneReport(report)
    }

    fun buildShareIntent(track: AudioTrack): Intent {
        val resolvedMime = track.mimeType.ifBlank {
            inferMimeFromExtension(splitFileName(track).extensionWithDot)
        }.ifBlank { "audio/*" }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = resolvedMime
            putExtra(Intent.EXTRA_STREAM, track.contentUri)
            putExtra(Intent.EXTRA_TITLE, track.title)
            clipData = ClipData.newRawUri(track.title, track.contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Share \"${track.title}\"")
    }

    private fun findExistingMediaUri(
        parentDir: String,
        subfolder: String,
        displayName: String,
        isRingtone: Boolean,
        isAlarm: Boolean,
        isNotification: Boolean
    ): Uri? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val relativePath = "$parentDir/$subfolder/"
                val projection = arrayOf(MediaStore.Audio.Media._ID)
                val selection = "${MediaStore.Audio.Media.RELATIVE_PATH} = ? AND ${MediaStore.Audio.Media.DISPLAY_NAME} = ?"
                val args = arrayOf(relativePath, displayName)
                contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    args,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID))
                        val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                        if (isReadableUri(uri)) {
                            runCatching {
                                val fix = ContentValues().apply {
                                    if (isRingtone) put(MediaStore.Audio.Media.IS_RINGTONE, 1)
                                    if (isAlarm) put(MediaStore.Audio.Media.IS_ALARM, 1)
                                    if (isNotification) put(MediaStore.Audio.Media.IS_NOTIFICATION, 1)
                                }
                                contentResolver.update(uri, fix, null, null)
                            }
                            return uri
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(parentDir),
                    subfolder
                )
                val file = File(dir, displayName)
                if (file.exists() && file.length() > 0L) {
                    @Suppress("DEPRECATION")
                    contentResolver.query(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        arrayOf(MediaStore.Audio.Media._ID),
                        "${MediaStore.Audio.Media.DATA} = ?",
                        arrayOf(file.absolutePath),
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID))
                            val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                            runCatching {
                                val fix = ContentValues().apply {
                                    if (isRingtone) put(MediaStore.Audio.Media.IS_RINGTONE, 1)
                                    if (isAlarm) put(MediaStore.Audio.Media.IS_ALARM, 1)
                                    if (isNotification) put(MediaStore.Audio.Media.IS_NOTIFICATION, 1)
                                }
                                contentResolver.update(uri, fix, null, null)
                            }
                            return uri
                        }
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun copyAudioIntoFolder(
        sourceUri: Uri,
        parentDir: String,
        subfolder: String,
        displayName: String,
        title: String,
        artist: String,
        albumLabel: String,
        durationMs: Long,
        mimeType: String,
        isRingtone: Boolean,
        isAlarm: Boolean,
        isNotification: Boolean
    ): Uri? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Audio.Media.TITLE, title)
                put(MediaStore.Audio.Media.ARTIST, artist)
                put(MediaStore.Audio.Media.ALBUM, albumLabel)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                if (durationMs > 0L) {
                    put(MediaStore.Audio.Media.DURATION, durationMs)
                }
                put(MediaStore.Audio.Media.RELATIVE_PATH, "$parentDir/$subfolder")
                put(MediaStore.Audio.Media.IS_RINGTONE, if (isRingtone) 1 else 0)
                put(MediaStore.Audio.Media.IS_ALARM, if (isAlarm) 1 else 0)
                put(MediaStore.Audio.Media.IS_NOTIFICATION, if (isNotification) 1 else 0)
                put(MediaStore.Audio.Media.IS_MUSIC, 0)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val inserted = contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: return null
            return try {
                contentResolver.openInputStream(sourceUri)?.use { input ->
                    contentResolver.openOutputStream(inserted)?.use { output ->
                        input.copyTo(output, bufferSize = 32 * 1024)
                    } ?: error("Cannot open output stream for tone")
                } ?: error("Cannot open source audio stream")

                val done = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_PENDING, 0)
                }
                contentResolver.update(inserted, done, null, null)
                inserted
            } catch (e: Exception) {
                runCatching { contentResolver.delete(inserted, null, null) }
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val targetDir = File(
                Environment.getExternalStoragePublicDirectory(parentDir),
                subfolder
            ).apply {
                if (!exists()) mkdirs()
            }
            val targetFile = File(targetDir, displayName)
            contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                    output.flush()
                }
            } ?: error("Cannot open source audio stream")

            val scannedUri = scanFileAsync(targetFile.absolutePath, mimeType)
            val resolvedUri = scannedUri ?: run {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Audio.Media.TITLE, title)
                    put(MediaStore.Audio.Media.ARTIST, artist)
                    put(MediaStore.Audio.Media.ALBUM, albumLabel)
                    put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                    @Suppress("DEPRECATION")
                    put(MediaStore.Audio.Media.DATA, targetFile.absolutePath)
                    put(MediaStore.Audio.Media.IS_RINGTONE, if (isRingtone) 1 else 0)
                    put(MediaStore.Audio.Media.IS_ALARM, if (isAlarm) 1 else 0)
                    put(MediaStore.Audio.Media.IS_NOTIFICATION, if (isNotification) 1 else 0)
                    put(MediaStore.Audio.Media.IS_MUSIC, 0)
                    if (durationMs > 0L) {
                        put(MediaStore.Audio.Media.DURATION, durationMs)
                    }
                }
                contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            }
            if (resolvedUri != null) {
                runCatching {
                    val flags = ContentValues().apply {
                        put(MediaStore.Audio.Media.IS_RINGTONE, if (isRingtone) 1 else 0)
                        put(MediaStore.Audio.Media.IS_ALARM, if (isAlarm) 1 else 0)
                        put(MediaStore.Audio.Media.IS_NOTIFICATION, if (isNotification) 1 else 0)
                        put(MediaStore.Audio.Media.TITLE, title)
                    }
                    contentResolver.update(resolvedUri, flags, null, null)
                }
            }
            return resolvedUri
        }
    }

    fun isMp4ReplaceableTrack(track: AudioTrack): Boolean {
        val ext = splitFileName(track).extensionWithDot.lowercase(Locale.US)
        return ext == ".m4a" || ext == ".mp4"
    }

    /**
     * Overwrites an existing .m4a / .mp4 track in place using a verified temp cache file,
     * preserving the original MediaStore ID and updating DURATION / SIZE / DATE_MODIFIED.
     */
    suspend fun overwriteOriginalAudio(
        track: AudioTrack,
        editedTempFile: File,
        newDurationMs: Long
    ): FileOperationResult = withContext(Dispatchers.IO) {
        if (!editedTempFile.exists() || editedTempFile.length() < 256L) {
            return@withContext FileOperationResult.Error("Edited audio file is invalid or empty.")
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !hasLegacyWriteStoragePermission(appContext)) {
            return@withContext FileOperationResult.NeedsLegacyWritePermission
        }

        try {
            val bytesWritten: Long
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentResolver.openOutputStream(track.contentUri, "wt")?.use { out ->
                    FileInputStream(editedTempFile).use { input ->
                        input.copyTo(out, bufferSize = 32 * 1024)
                    }
                    out.flush()
                } ?: error("Cannot open original file for writing.")
                bytesWritten = editedTempFile.length()

                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DURATION, newDurationMs.coerceAtLeast(0L))
                    put(MediaStore.Audio.Media.SIZE, bytesWritten)
                    put(MediaStore.Audio.Media.DATE_MODIFIED, System.currentTimeMillis() / 1000L)
                }
                runCatching { contentResolver.update(track.contentUri, values, null, null) }
            } else {
                val targetFile = if (track.filePath.isNotBlank()) File(track.filePath) else null
                if (targetFile != null && targetFile.exists() && targetFile.canWrite()) {
                    FileInputStream(editedTempFile).use { input ->
                        FileOutputStream(targetFile, false).use { out ->
                            input.copyTo(out, bufferSize = 32 * 1024)
                            out.flush()
                        }
                    }
                } else {
                    contentResolver.openOutputStream(track.contentUri, "wt")?.use { out ->
                        FileInputStream(editedTempFile).use { input ->
                            input.copyTo(out, bufferSize = 32 * 1024)
                        }
                        out.flush()
                    } ?: error("Cannot open original file for writing.")
                }
                bytesWritten = editedTempFile.length()

                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DURATION, newDurationMs.coerceAtLeast(0L))
                    put(MediaStore.Audio.Media.SIZE, bytesWritten)
                    put(MediaStore.Audio.Media.DATE_MODIFIED, System.currentTimeMillis() / 1000L)
                }
                runCatching { contentResolver.update(track.contentUri, values, null, null) }
            }

            if (track.filePath.isNotBlank()) {
                runCatching {
                    scanFileAsync(track.filePath, track.mimeType.ifBlank { "audio/mp4" })
                }
            }

            val updated = track.copy(
                duration = newDurationMs.coerceAtLeast(0L),
                fileSizeBytes = bytesWritten
            )
            FileOperationResult.Success(
                message = "Updated \"${track.title}\"",
                updatedTrack = updated
            )
        } catch (rse: RecoverableSecurityException) {
            val sender = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                MediaStore.createWriteRequest(contentResolver, listOf(track.contentUri)).intentSender
            } else {
                rse.userAction.actionIntent.intentSender
            }
            FileOperationResult.NeedsIntentSender(sender)
        } catch (se: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val pi = MediaStore.createWriteRequest(contentResolver, listOf(track.contentUri))
                FileOperationResult.NeedsIntentSender(pi.intentSender)
            } else {
                FileOperationResult.Error(se.localizedMessage ?: "Permission denied updating file.")
            }
        } catch (e: Exception) {
            FileOperationResult.Error(e.localizedMessage ?: "Failed to update original audio file.")
        }
    }

    /**
     * Inserts a new .m4a replacement for a non-MP4 original track (e.g., MP3/WAV/FLAC/OGG)
     * in the same relative folder (falling back to Music/PointerPlay if restricted).
     */
    suspend fun insertReplacementM4a(
        originalTrack: AudioTrack,
        editedTempFile: File,
        newDurationMs: Long
    ): FileOperationResult = withContext(Dispatchers.IO) {
        if (!editedTempFile.exists() || editedTempFile.length() < 256L) {
            return@withContext FileOperationResult.Error("Edited audio file is invalid or empty.")
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !hasLegacyWriteStoragePermission(appContext)) {
            return@withContext FileOperationResult.NeedsLegacyWritePermission
        }

        val split = splitFileName(originalTrack)
        val baseName = sanitizeFileName(split.baseName.ifBlank { originalTrack.title })
            .ifBlank { "PointerPlay_edited" }

        return@withContext try {
            val newTrack = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val preferredRelPath = queryRelativePath(originalTrack.contentUri)
                    ?.trimEnd('/')
                    ?.takeIf { it.isNotBlank() }
                    ?: "${Environment.DIRECTORY_MUSIC}/$MUSIC_SUBFOLDER"
                insertM4aScoped(
                    originalTrack = originalTrack,
                    tempFile = editedTempFile,
                    baseName = baseName,
                    newDurationMs = newDurationMs,
                    relativePath = preferredRelPath
                ) ?: insertM4aScoped(
                    originalTrack = originalTrack,
                    tempFile = editedTempFile,
                    baseName = baseName,
                    newDurationMs = newDurationMs,
                    relativePath = "${Environment.DIRECTORY_MUSIC}/$MUSIC_SUBFOLDER"
                )
            } else {
                insertM4aLegacy(
                    originalTrack = originalTrack,
                    tempFile = editedTempFile,
                    baseName = baseName,
                    newDurationMs = newDurationMs
                )
            }

            if (newTrack == null) {
                FileOperationResult.Error("Couldn't save updated .m4a replacement.")
            } else {
                FileOperationResult.Success(
                    message = "Updated \"${newTrack.title}\"",
                    updatedTrack = newTrack,
                    createdUri = newTrack.contentUri
                )
            }
        } catch (e: Exception) {
            FileOperationResult.Error(e.localizedMessage ?: "Failed to save edited audio replacement.")
        }
    }

    private fun queryRelativePath(uri: Uri): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            contentResolver.query(
                uri,
                arrayOf(MediaStore.Audio.Media.RELATIVE_PATH),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun insertM4aScoped(
        originalTrack: AudioTrack,
        tempFile: File,
        baseName: String,
        newDurationMs: Long,
        relativePath: String
    ): AudioTrack? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val displayName = resolveUniqueM4aDisplayName(baseName, relativePath)
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Audio.Media.TITLE, originalTrack.title)
            put(MediaStore.Audio.Media.ARTIST, originalTrack.artist)
            put(MediaStore.Audio.Media.ALBUM, originalTrack.album)
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
            put(MediaStore.Audio.Media.DURATION, newDurationMs.coerceAtLeast(0L))
            put(MediaStore.Audio.Media.RELATIVE_PATH, relativePath)
            put(MediaStore.Audio.Media.IS_MUSIC, 1)
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val insertedUri = runCatching {
            contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
        }.getOrNull() ?: return null

        return try {
            FileInputStream(tempFile).use { input ->
                contentResolver.openOutputStream(insertedUri)?.use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                    output.flush()
                } ?: error("Cannot open output stream for replacement file.")
            }
            val done = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
            contentResolver.update(insertedUri, done, null, null)

            val newId = ContentUris.parseId(insertedUri)
            val resolvedPath = runCatching {
                @Suppress("DEPRECATION")
                contentResolver.query(
                    insertedUri,
                    arrayOf(MediaStore.Audio.Media.DATA),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else ""
                }.orEmpty()
            }.getOrDefault("")

            originalTrack.copy(
                id = newId,
                contentUri = insertedUri,
                displayName = displayName,
                filePath = resolvedPath,
                duration = newDurationMs.coerceAtLeast(0L),
                fileSizeBytes = tempFile.length(),
                mimeType = "audio/mp4",
                dateAdded = System.currentTimeMillis() / 1000L
            )
        } catch (_: Exception) {
            runCatching { contentResolver.delete(insertedUri, null, null) }
            null
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun insertM4aLegacy(
        originalTrack: AudioTrack,
        tempFile: File,
        baseName: String,
        newDurationMs: Long
    ): AudioTrack? {
        val preferredDir = originalTrack.filePath
            .takeIf { it.isNotBlank() }
            ?.let { File(it).parentFile }
            ?.takeIf { it.exists() && it.canWrite() }
            ?: File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                MUSIC_SUBFOLDER
            ).apply { if (!exists()) mkdirs() }

        var candidateName = "$baseName.m4a"
        var targetFile = File(preferredDir, candidateName)
        var counter = 1
        while (targetFile.exists() && counter <= 99) {
            candidateName = "${baseName}_edited_$counter.m4a"
            targetFile = File(preferredDir, candidateName)
            counter++
        }

        FileInputStream(tempFile).use { input ->
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output, bufferSize = 32 * 1024)
                output.flush()
            }
        }

        val scannedUri = scanFileAsync(targetFile.absolutePath, "audio/mp4") ?: run {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, candidateName)
                put(MediaStore.Audio.Media.TITLE, originalTrack.title)
                put(MediaStore.Audio.Media.ARTIST, originalTrack.artist)
                put(MediaStore.Audio.Media.ALBUM, originalTrack.album)
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                put(MediaStore.Audio.Media.DURATION, newDurationMs.coerceAtLeast(0L))
                put(MediaStore.Audio.Media.DATA, targetFile.absolutePath)
                put(MediaStore.Audio.Media.IS_MUSIC, 1)
            }
            contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
        } ?: return null

        runCatching {
            val meta = ContentValues().apply {
                put(MediaStore.Audio.Media.TITLE, originalTrack.title)
                put(MediaStore.Audio.Media.ARTIST, originalTrack.artist)
                put(MediaStore.Audio.Media.ALBUM, originalTrack.album)
                put(MediaStore.Audio.Media.DURATION, newDurationMs.coerceAtLeast(0L))
                put(MediaStore.Audio.Media.IS_MUSIC, 1)
            }
            contentResolver.update(scannedUri, meta, null, null)
        }

        val newId = ContentUris.parseId(scannedUri)
        return originalTrack.copy(
            id = newId,
            contentUri = scannedUri,
            displayName = candidateName,
            filePath = targetFile.absolutePath,
            duration = newDurationMs.coerceAtLeast(0L),
            fileSizeBytes = tempFile.length(),
            mimeType = "audio/mp4",
            dateAdded = System.currentTimeMillis() / 1000L
        )
    }

    private fun resolveUniqueM4aDisplayName(baseName: String, relativePath: String): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return "$baseName.m4a"
        val normalizedRel = "${relativePath.trimEnd('/')}/"
        var candidate = "$baseName.m4a"
        var counter = 1
        while (counter <= 99) {
            val exists = runCatching {
                contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Audio.Media._ID),
                    "${MediaStore.Audio.Media.RELATIVE_PATH} = ? AND ${MediaStore.Audio.Media.DISPLAY_NAME} = ?",
                    arrayOf(normalizedRel, candidate),
                    null
                )?.use { it.moveToFirst() } ?: false
            }.getOrDefault(false)
            if (!exists) return candidate
            candidate = "${baseName}_edited_$counter.m4a"
            counter++
        }
        return "${baseName}_${System.currentTimeMillis()}.m4a"
    }

    private fun isReadableUri(uri: Uri): Boolean {
        return runCatching {
            contentResolver.openAssetFileDescriptor(uri, "r")?.use { fd ->
                fd.length != 0L
            } ?: false
        }.getOrDefault(false)
    }

    private suspend fun scanFileAsync(path: String, mimeType: String?): Uri? =
        suspendCancellableCoroutine { cont ->
            MediaScannerConnection.scanFile(
                appContext,
                arrayOf(path),
                if (mimeType != null) arrayOf(mimeType) else null
            ) { _, uri ->
                if (cont.isActive) {
                    cont.resume(uri)
                }
            }
        }

    companion object {
        const val RINGTONE_SUBFOLDER = "PointerPlay"
        const val ALARM_SUBFOLDER = "PointerPlay"
        const val NOTIFICATION_SUBFOLDER = "PointerPlay"
        const val MUSIC_SUBFOLDER = "PointerPlay"
        private const val SIM2_RINGTONE_TYPE_REFLECTIVE = 64
        private val SIM2_SYSTEM_KEYS = listOf(
            "ringtone_2",
            "ringtone2",
            "ringtone_sim2",
            "oplus_customize_sim2_ringtone",
            "sim2_ringtone"
        )
        private const val MAX_BASE_NAME_LENGTH = 120
        private val ILLEGAL_FILENAME_CHARS = Regex("[/\\\\:*?\"<>|]")
        private val CONTROL_CHARS = Regex("[\\p{Cntrl}]")
        private val MULTI_SPACE_REGEX = Regex("\\s+")

        fun inferExtensionFromMime(mimeType: String): String = when (mimeType.lowercase(Locale.US)) {
            "audio/mpeg", "audio/mp3" -> ".mp3"
            "audio/mp4", "audio/m4a", "audio/aac", "audio/x-m4a", "audio/mp4a-latm" -> ".m4a"
            "audio/wav", "audio/x-wav", "audio/wave" -> ".wav"
            "audio/flac", "audio/x-flac" -> ".flac"
            "audio/ogg", "application/ogg", "audio/vorbis" -> ".ogg"
            "audio/opus" -> ".opus"
            "audio/amr" -> ".amr"
            "audio/3gpp" -> ".3gp"
            else -> ""
        }

        fun inferMimeFromExtension(extWithDot: String): String = when (extWithDot.lowercase(Locale.US)) {
            ".mp3" -> "audio/mpeg"
            ".m4a", ".mp4" -> "audio/mp4"
            ".aac" -> "audio/aac"
            ".wav" -> "audio/wav"
            ".flac" -> "audio/flac"
            ".ogg" -> "audio/ogg"
            ".opus" -> "audio/opus"
            ".amr" -> "audio/amr"
            ".3gp" -> "audio/3gpp"
            else -> "audio/*"
        }
    }
}
