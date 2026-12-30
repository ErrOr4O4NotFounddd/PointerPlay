package com.pointerplay.music.data.repository

import android.net.Uri
import com.pointerplay.music.data.local.BackgroundImageManager
import com.pointerplay.music.data.local.TrackBackgroundDao
import com.pointerplay.music.data.local.TrackBackgroundEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

class TrackBackgroundRepository(
    private val dao: TrackBackgroundDao,
    private val imageManager: BackgroundImageManager
) {
    fun observeTrackBackgrounds(): Flow<Map<Long, TrackBackgroundEntity>> =
        dao.observeAllTrackBackgrounds().map { rows ->
            rows.filter { row ->
                row.imagePath.isNotBlank() && File(row.imagePath).exists()
            }.associateBy { it.trackId }
        }

    suspend fun setTrackBackground(trackId: Long, sourceUri: Uri): Boolean {
        val saved = imageManager.saveTrackBackground(trackId = trackId, sourceUri = sourceUri)
            ?: return false
        dao.upsertTrackBackground(
            TrackBackgroundEntity(
                trackId = trackId,
                imagePath = saved.path,
                updatedAt = saved.updatedAt
            )
        )
        return true
    }

    suspend fun removeTrackBackground(trackId: Long) {
        val existing = dao.getTrackBackground(trackId)
        dao.deleteTrackBackground(trackId)
        imageManager.deleteTrackBackground(trackId = trackId, storedPath = existing?.imagePath)
    }

    suspend fun removeTrackBackgrounds(trackIds: List<Long>) {
        val uniqueIds = trackIds.distinct()
        if (uniqueIds.isEmpty()) return
        val existingById = dao.getTrackBackgroundsForIds(uniqueIds).associateBy { it.trackId }
        dao.deleteTrackBackgroundsForIds(uniqueIds)
        uniqueIds.forEach { trackId ->
            imageManager.deleteTrackBackground(
                trackId = trackId,
                storedPath = existingById[trackId]?.imagePath
            )
        }
    }

    suspend fun migrateTrackBackground(oldTrackId: Long, newTrackId: Long) {
        if (oldTrackId == newTrackId) return
        val existing = dao.getTrackBackground(oldTrackId) ?: return
        val migratedPath = imageManager.migrateTrackBackgroundFile(
            oldTrackId = oldTrackId,
            newTrackId = newTrackId,
            storedPath = existing.imagePath
        ) ?: return
        dao.upsertTrackBackground(
            TrackBackgroundEntity(
                trackId = newTrackId,
                imagePath = migratedPath,
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.deleteTrackBackground(oldTrackId)
    }

    suspend fun clearAllTrackBackgrounds() {
        val existingPaths = dao.getAllTrackBackgrounds().map { it.imagePath }
        dao.clearAllTrackBackgrounds()
        imageManager.clearAllTrackBackgrounds(existingPaths)
    }

    suspend fun setGlobalBackground(sourceUri: Uri) =
        imageManager.saveGlobalBackground(sourceUri)

    suspend fun resetGlobalBackground(currentPath: String?) =
        imageManager.deleteGlobalBackground(currentPath)
}
