package com.pointerplay.music.data.repository

import com.pointerplay.music.data.local.CustomTrackOrderEntity
import com.pointerplay.music.data.local.PlaylistEntity
import com.pointerplay.music.data.local.PlaylistTrackEntity
import com.pointerplay.music.data.local.PointerPlayDao
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.data.model.PlaylistRecord
import com.pointerplay.music.data.model.SortOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.Locale

data class RawPlaylistSnapshot(
    val playlists: List<PlaylistEntity>,
    val entries: List<PlaylistTrackEntity>
)

class PlaylistRepository(
    private val dao: PointerPlayDao
) {
    fun observeRawPlaylists(): Flow<RawPlaylistSnapshot> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistTracks()
    ) { playlists, entries ->
        RawPlaylistSnapshot(playlists = playlists, entries = entries)
    }

    fun observeCustomTrackOrder(): Flow<Map<Long, Int>> =
        dao.observeCustomTrackOrder().map { rows ->
            rows.associate { it.trackId to it.position }
        }

    fun resolvePlaylists(
        snapshot: RawPlaylistSnapshot,
        allSongs: List<AudioTrack>
    ): List<PlaylistRecord> {
        val tracksById = allSongs.associateBy { it.id }
        val entriesByPlaylist = snapshot.entries.groupBy { it.playlistId }
        val locale = Locale.getDefault()

        return snapshot.playlists.map { entity ->
            val sortMode = SortOrder.entries.firstOrNull { it.name == entity.sortMode }
                ?: SortOrder.CUSTOM_ORDER
            val orderedEntries = entriesByPlaylist[entity.id]
                .orEmpty()
                .sortedWith(compareBy<PlaylistTrackEntity> { it.position }.thenBy { it.addedAt })
            val resolvedTracks = orderedEntries.mapNotNull { entry -> tracksById[entry.trackId] }
            val sortedTracks = sortTracksForMode(
                tracks = resolvedTracks,
                order = sortMode,
                customOrderMap = emptyMap(),
                locale = locale
            )
            PlaylistRecord(
                id = entity.id,
                name = entity.name,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt,
                sortMode = sortMode,
                orderedTrackIds = orderedEntries.map { it.trackId },
                tracks = sortedTracks
            )
        }
    }

    suspend fun createPlaylist(name: String): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Playlist name cannot be empty." }
        val now = System.currentTimeMillis()
        return dao.insertPlaylist(
            PlaylistEntity(
                name = trimmed,
                createdAt = now,
                updatedAt = now,
                sortMode = SortOrder.CUSTOM_ORDER.name
            )
        )
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        dao.renamePlaylist(playlistId, trimmed, System.currentTimeMillis())
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylist(playlistId)
    }

    suspend fun updatePlaylistSortMode(playlistId: Long, sortMode: SortOrder) {
        dao.updatePlaylistSortMode(playlistId, sortMode.name, System.currentTimeMillis())
    }

    suspend fun addTracksToPlaylist(playlistId: Long, trackIds: List<Long>) {
        if (trackIds.isEmpty()) return
        val existingIds = dao.getPlaylistTrackIds(playlistId).toSet()
        val uniqueNewIds = trackIds.distinct().filter { it !in existingIds }
        if (uniqueNewIds.isEmpty()) return

        var nextPos = dao.getMaxTrackPosition(playlistId) + 1
        val now = System.currentTimeMillis()
        val entities = uniqueNewIds.map { trackId ->
            PlaylistTrackEntity(
                playlistId = playlistId,
                trackId = trackId,
                position = nextPos++,
                addedAt = now
            )
        }
        dao.insertPlaylistTracks(entities)
        dao.touchPlaylist(playlistId, now)
    }

    suspend fun removeTracksFromPlaylist(playlistId: Long, trackIds: List<Long>) {
        if (trackIds.isEmpty()) return
        dao.deletePlaylistTracks(playlistId, trackIds)
        val remaining = dao.getPlaylistTrackIds(playlistId)
        dao.replacePlaylistOrder(playlistId, remaining, System.currentTimeMillis())
    }

    suspend fun reorderPlaylistTracks(playlistId: Long, orderedTrackIds: List<Long>) {
        if (orderedTrackIds.isEmpty()) return
        val distinctNew = orderedTrackIds.distinct()
        val newSet = distinctNew.toSet()
        // Preserve any tracks whose MediaStore file is temporarily missing/unshown at the end.
        val unshown = dao.getPlaylistTrackIds(playlistId).filter { it !in newSet }
        dao.replacePlaylistOrder(playlistId, distinctNew + unshown, System.currentTimeMillis())
    }

    suspend fun movePlaylistTrackToTop(playlistId: Long, trackId: Long) {
        val current = dao.getPlaylistTrackIds(playlistId).toMutableList()
        if (!current.remove(trackId)) return
        current.add(0, trackId)
        val now = System.currentTimeMillis()
        dao.replacePlaylistOrder(playlistId, current, now)
        dao.updatePlaylistSortMode(playlistId, SortOrder.CUSTOM_ORDER.name, now)
    }

    suspend fun movePlaylistTrackToBottom(playlistId: Long, trackId: Long) {
        val current = dao.getPlaylistTrackIds(playlistId).toMutableList()
        if (!current.remove(trackId)) return
        current.add(trackId)
        val now = System.currentTimeMillis()
        dao.replacePlaylistOrder(playlistId, current, now)
        dao.updatePlaylistSortMode(playlistId, SortOrder.CUSTOM_ORDER.name, now)
    }

    suspend fun saveCustomTrackOrder(orderedTrackIds: List<Long>) {
        val entities = orderedTrackIds.distinct().mapIndexed { index, trackId ->
            CustomTrackOrderEntity(trackId = trackId, position = index)
        }
        dao.replaceCustomTrackOrder(entities)
    }

    suspend fun removeDeletedTracks(trackIds: List<Long>) {
        val uniqueIds = trackIds.distinct()
        if (uniqueIds.isEmpty()) return
        val affectedPlaylists = dao.getPlaylistIdsContainingTracks(uniqueIds)
        dao.deleteTrackIdsFromAllPlaylists(uniqueIds)
        dao.deleteCustomTrackOrderForIds(uniqueIds)
        val now = System.currentTimeMillis()
        affectedPlaylists.forEach { playlistId ->
            val remaining = dao.getPlaylistTrackIds(playlistId)
            dao.replacePlaylistOrder(playlistId, remaining, now)
        }
    }

    suspend fun migrateTrackId(oldTrackId: Long, newTrackId: Long) {
        if (oldTrackId == newTrackId) return
        dao.migrateTrackIdInPlaylists(oldTrackId, newTrackId)
        dao.migrateCustomTrackOrderId(oldTrackId, newTrackId)
    }

    companion object {
        fun sortTracksForMode(
            tracks: List<AudioTrack>,
            order: SortOrder,
            customOrderMap: Map<Long, Int>,
            locale: Locale
        ): List<AudioTrack> = when (order) {
            SortOrder.TITLE_ASC -> tracks.sortedBy { it.title.lowercase(locale) }
            SortOrder.TITLE_DESC -> tracks.sortedByDescending { it.title.lowercase(locale) }
            SortOrder.DATE_ADDED_DESC -> tracks.sortedWith(
                compareByDescending<AudioTrack> { it.dateAdded }
                    .thenBy { it.title.lowercase(locale) }
            )
            SortOrder.DATE_ADDED_ASC -> tracks.sortedWith(
                compareBy<AudioTrack> { it.dateAdded }
                    .thenBy { it.title.lowercase(locale) }
            )
            SortOrder.DURATION_DESC -> tracks.sortedWith(
                compareByDescending<AudioTrack> { it.duration }
                    .thenBy { it.title.lowercase(locale) }
            )
            SortOrder.DURATION_ASC -> tracks.sortedWith(
                compareBy<AudioTrack> { it.duration }
                    .thenBy { it.title.lowercase(locale) }
            )
            SortOrder.ARTIST_ASC -> tracks.sortedWith(
                compareBy<AudioTrack> { it.artist.lowercase(locale) }
                    .thenBy { it.title.lowercase(locale) }
            )
            SortOrder.CUSTOM_ORDER -> if (customOrderMap.isEmpty()) {
                tracks
            } else {
                tracks.sortedWith(
                    compareBy<AudioTrack> { customOrderMap[it.id] ?: Int.MAX_VALUE }
                        .thenBy { it.title.lowercase(locale) }
                )
            }
        }
    }
}
