package com.pointerplay.music.data.model

import android.net.Uri

/**
 * Represents a local audio file discovered via MediaStore.
 */
data class AudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val albumArtUri: Uri?,
    val filePath: String,
    val dateAdded: Long,
    val contentUri: Uri
)
