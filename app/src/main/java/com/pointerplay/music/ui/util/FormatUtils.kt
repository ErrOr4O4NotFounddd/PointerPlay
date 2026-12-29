package com.pointerplay.music.ui.util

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

fun formatSongCount(visibleCount: Int, totalCount: Int, isFiltering: Boolean): String {
    val label = if (visibleCount == 1) "song" else "songs"
    return if (isFiltering && visibleCount != totalCount) {
        "$visibleCount of $totalCount songs"
    } else {
        "$visibleCount $label"
    }
}
