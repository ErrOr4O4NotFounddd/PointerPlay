package com.pointerplay.music.data.model

import java.util.Locale

private val RECORDING_FOLDER_KEYWORDS = listOf(
    "callrecordings",
    "call recordings",
    "call record",
    "call_rec",
    "callrec",
    "recordings",
    "whatsapp audio",
    "whatsapp voice notes",
    "voice notes",
    "voicenotes",
    "voice recorder",
    "voicerecorder",
    "sound_recorder",
    "soundrecorder"
)

/**
 * Returns true if the audio track resides inside a common call or voice recording folder
 * (such as Call, CallRecordings, Recordings, WhatsApp Audio, or WhatsApp Voice Notes).
 * Checks directory path segments only so songs with words like "Call" in their title remain visible.
 */
fun isCallOrVoiceRecording(track: AudioTrack): Boolean {
    val rawPath = track.filePath.replace('\\', '/').trim()
    if (rawPath.isNotEmpty()) {
        val dirPath = rawPath.substringBeforeLast('/', "").lowercase(Locale.ROOT)
        if (dirPath.isNotEmpty()) {
            if (RECORDING_FOLDER_KEYWORDS.any { keyword -> dirPath.contains(keyword) }) {
                return true
            }
            val segments = dirPath.split('/')
            for (segment in segments) {
                if (segment == "call" || segment == "calls" ||
                    segment.startsWith("call_") || segment.startsWith("call-") ||
                    segment.startsWith("call ")
                ) {
                    return true
                }
            }
        }
    }

    // Fallback when scoped storage omits DATA: check common recording album bucket names.
    val albumLower = track.album.lowercase(Locale.ROOT)
    return albumLower == "call" ||
        albumLower == "callrecordings" ||
        albumLower == "recordings" ||
        albumLower == "whatsapp audio" ||
        albumLower == "whatsapp voice notes" ||
        albumLower == "voice recorder" ||
        albumLower == "soundrecorder"
}
