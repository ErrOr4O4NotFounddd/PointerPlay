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
