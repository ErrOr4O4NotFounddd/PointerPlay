package com.pointerplay.music.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pointerplay.music.data.model.SortOrder

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val sortMode: String = SortOrder.CUSTOM_ORDER.name
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["playlistId"]),
        Index(value = ["trackId"])
    ]
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackId: Long,
    val position: Int,
    val addedAt: Long
)

@Entity(tableName = "custom_track_order")
data class CustomTrackOrderEntity(
    @PrimaryKey
    val trackId: Long,
    val position: Int
)

@Entity(tableName = "track_backgrounds")
data class TrackBackgroundEntity(
    @PrimaryKey
    val trackId: Long,
    val imagePath: String,
    val updatedAt: Long
)
