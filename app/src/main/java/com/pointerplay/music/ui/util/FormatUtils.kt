package com.pointerplay.music.ui.util

import java.text.DateFormat
import java.util.Date
import java.util.Locale

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L

    return if (hours > 0L) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
    }
}

fun formatDurationTenths(durationMs: Long): String {
    val clamped = durationMs.coerceAtLeast(0L)
    val totalTenths = clamped / 100L
    val tenths = totalTenths % 10L
    val totalSeconds = totalTenths / 10L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "Unknown"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.2f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}

fun formatAudioFormatLabel(mimeType: String, filePath: String, displayName: String): String {
    val extSource = displayName.ifBlank { filePath }
    val ext = extSource.substringAfterLast('.', "").uppercase(Locale.US).takeIf {
        it.isNotBlank() && !it.contains('/') && it.length <= 5
    }
    return when {
        !ext.isNullOrBlank() && mimeType.isNotBlank() -> "$ext ($mimeType)"
        !ext.isNullOrBlank() -> ext
        mimeType.isNotBlank() -> mimeType
        else -> "Unknown"
    }
}

fun formatTotalDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L

    return when {
        hours > 0L -> "${hours}h ${minutes}m"
        minutes > 0L -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}

fun formatSongCountLabel(count: Int): String {
    return if (count == 1) "1 song" else "$count songs"
}

fun formatAlbumCountLabel(count: Int): String {
    return if (count == 1) "1 album" else "$count albums"
}

fun formatDateAdded(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return "Unknown"
    return DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
        .format(Date(epochSeconds * 1000L))
}
