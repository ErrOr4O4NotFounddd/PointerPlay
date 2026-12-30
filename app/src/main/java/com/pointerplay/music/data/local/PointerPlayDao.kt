package com.pointerplay.music.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PointerPlayDao {

    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC, createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_tracks ORDER BY playlistId ASC, position ASC, addedAt ASC")
    fun observeAllPlaylistTracks(): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT * FROM custom_track_order ORDER BY position ASC")
    fun observeCustomTrackOrder(): Flow<List<CustomTrackOrderEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, name: String, updatedAt: Long)

    @Query("UPDATE playlists SET sortMode = :sortMode, updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun updatePlaylistSortMode(playlistId: Long, sortMode: String, updatedAt: Long)

    @Query("UPDATE playlists SET updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun touchPlaylist(playlistId: Long, updatedAt: Long)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getMaxTrackPosition(playlistId: Long): Int

    @Query("SELECT trackId FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC, addedAt ASC")
    suspend fun getPlaylistTrackIds(playlistId: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistTracks(entries: List<PlaylistTrackEntity>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId IN (:trackIds)")
    suspend fun deletePlaylistTracks(playlistId: Long, trackIds: List<Long>)

    @Query("SELECT DISTINCT playlistId FROM playlist_tracks WHERE trackId IN (:trackIds)")
    suspend fun getPlaylistIdsContainingTracks(trackIds: List<Long>): List<Long>

    @Query("SELECT * FROM playlist_tracks WHERE trackId = :trackId")
    suspend fun getPlaylistTrackEntriesForTrack(trackId: Long): List<PlaylistTrackEntity>

    @Query("DELETE FROM playlist_tracks WHERE trackId IN (:trackIds)")
    suspend fun deleteTrackIdsFromAllPlaylists(trackIds: List<Long>)

    @Transaction
    suspend fun migrateTrackIdInPlaylists(oldTrackId: Long, newTrackId: Long) {
        if (oldTrackId == newTrackId) return
        val oldEntries = getPlaylistTrackEntriesForTrack(oldTrackId)
        if (oldEntries.isEmpty()) return
        for (entry in oldEntries) {
            insertPlaylistTracks(
                listOf(
                    entry.copy(trackId = newTrackId)
                )
            )
        }
        deleteTrackIdsFromAllPlaylists(listOf(oldTrackId))
    }

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: Long)

    @Query("UPDATE playlist_tracks SET position = :position WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun updatePlaylistTrackPosition(playlistId: Long, trackId: Long, position: Int)

    @Transaction
    suspend fun replacePlaylistOrder(playlistId: Long, orderedTrackIds: List<Long>, updatedAt: Long) {
        orderedTrackIds.forEachIndexed { index, trackId ->
            updatePlaylistTrackPosition(playlistId = playlistId, trackId = trackId, position = index)
        }
        touchPlaylist(playlistId = playlistId, updatedAt = updatedAt)
    }

    @Transaction
    suspend fun replaceCustomTrackOrder(entries: List<CustomTrackOrderEntity>) {
        clearCustomTrackOrder()
        if (entries.isNotEmpty()) {
            insertCustomTrackOrder(entries)
        }
    }

    @Query("DELETE FROM custom_track_order")
    suspend fun clearCustomTrackOrder()

    @Query("SELECT position FROM custom_track_order WHERE trackId = :trackId LIMIT 1")
    suspend fun getCustomTrackPosition(trackId: Long): Int?

    @Query("DELETE FROM custom_track_order WHERE trackId IN (:trackIds)")
    suspend fun deleteCustomTrackOrderForIds(trackIds: List<Long>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomTrackOrder(entries: List<CustomTrackOrderEntity>)

    @Transaction
    suspend fun migrateCustomTrackOrderId(oldTrackId: Long, newTrackId: Long) {
        if (oldTrackId == newTrackId) return
        val oldPos = getCustomTrackPosition(oldTrackId) ?: return
        insertCustomTrackOrder(listOf(CustomTrackOrderEntity(trackId = newTrackId, position = oldPos)))
        deleteCustomTrackOrderForIds(listOf(oldTrackId))
    }
}

@Dao
interface TrackBackgroundDao {

    @Query("SELECT * FROM track_backgrounds")
    fun observeAllTrackBackgrounds(): Flow<List<TrackBackgroundEntity>>

    @Query("SELECT * FROM track_backgrounds")
    suspend fun getAllTrackBackgrounds(): List<TrackBackgroundEntity>

    @Query("SELECT * FROM track_backgrounds WHERE trackId = :trackId LIMIT 1")
    suspend fun getTrackBackground(trackId: Long): TrackBackgroundEntity?

    @Query("SELECT * FROM track_backgrounds WHERE trackId IN (:trackIds)")
    suspend fun getTrackBackgroundsForIds(trackIds: List<Long>): List<TrackBackgroundEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackBackground(entry: TrackBackgroundEntity)

    @Query("DELETE FROM track_backgrounds WHERE trackId = :trackId")
    suspend fun deleteTrackBackground(trackId: Long)

    @Query("DELETE FROM track_backgrounds WHERE trackId IN (:trackIds)")
    suspend fun deleteTrackBackgroundsForIds(trackIds: List<Long>)

    @Query("DELETE FROM track_backgrounds")
    suspend fun clearAllTrackBackgrounds()
}
