package com.pointerplay.music.data.repository

import com.pointerplay.music.data.model.AudioTrack

interface AudioRepository {
    suspend fun scanAudioFiles(): List<AudioTrack>
}
