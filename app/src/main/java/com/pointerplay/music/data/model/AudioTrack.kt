package com.pointerplay.music.data.model

import android.net.Uri
import androidx.compose.runtime.Immutable

/**
 * Represents a local audio file discovered via MediaStore.
 */
@Immutable
data class AudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val albumArtUri: Uri?,
    val filePath: String,
    val dateAdded: Long,
    val contentUri: Uri,
    val displayName: String = "",
    val fileSizeBytes: Long = 0L,
    val mimeType: String = ""
)
