package com.pointerplay.music.data.repository

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.pointerplay.music.data.model.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStoreAudioRepository(
    private val contentResolver: ContentResolver
) : AudioRepository {

    override suspend fun scanAudioFiles(): List<AudioTrack> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<AudioTrack>()

        val collectionUri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildProjection()
        val selection = buildSelection()
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        contentResolver.query(
            collectionUri,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val displayNameColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val sizeColumn = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
            val mimeTypeColumn = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val rawTitle = cursor.getString(titleColumn)
                val displayName = cursor.getString(displayNameColumn).orEmpty()
                val rawArtist = cursor.getString(artistColumn)
                val rawAlbum = cursor.getString(albumColumn)
                val albumId = cursor.getLong(albumIdColumn)
                val duration = cursor.getLong(durationColumn)
                val filePath = if (dataColumn >= 0) cursor.getString(dataColumn).orEmpty() else ""
                val dateAdded = cursor.getLong(dateAddedColumn)
                val fileSizeBytes = if (sizeColumn >= 0) cursor.getLong(sizeColumn).coerceAtLeast(0L) else 0L
                val mimeType = if (mimeTypeColumn >= 0) cursor.getString(mimeTypeColumn).orEmpty() else ""

                val title = normalizeTitle(rawTitle, displayName)
                val artist = normalizeMetadata(rawArtist, UNKNOWN_ARTIST)
                val album = normalizeMetadata(rawAlbum, UNKNOWN_ALBUM)

                val contentUri = ContentUris.withAppendedId(collectionUri, id)
                val albumArtUri = if (albumId > 0L) {
                    ContentUris.withAppendedId(ALBUM_ART_BASE_URI, albumId)
                } else {
                    null
                }

                tracks.add(
                    AudioTrack(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        duration = duration.coerceAtLeast(0L),
                        albumArtUri = albumArtUri,
                        filePath = filePath,
                        dateAdded = dateAdded,
                        contentUri = contentUri,
                        displayName = displayName,
                        fileSizeBytes = fileSizeBytes,
                        mimeType = mimeType
                    )
                )
            }
        }

        tracks
    }

    @Suppress("DEPRECATION")
    private fun buildProjection(): Array<String> = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.DISPLAY_NAME,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.ALBUM_ID,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.DATA,
        MediaStore.Audio.Media.DATE_ADDED,
        MediaStore.Audio.Media.SIZE,
        MediaStore.Audio.Media.MIME_TYPE
    )

    private fun buildSelection(): String {
        val clauses = mutableListOf(
            "${MediaStore.Audio.Media.DURATION} > 0"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            clauses.add("${MediaStore.Audio.Media.IS_PENDING} = 0")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            clauses.add("${MediaStore.Audio.Media.IS_TRASHED} = 0")
        }
        return clauses.joinToString(separator = " AND ")
    }

    private fun normalizeTitle(rawTitle: String?, displayName: String?): String {
        if (!rawTitle.isNullOrBlank() && rawTitle != UNKNOWN_TAG) {
            return rawTitle.trim()
        }
        if (!displayName.isNullOrBlank()) {
            return displayName.substringBeforeLast('.').trim().ifBlank { UNKNOWN_TITLE }
        }
        return UNKNOWN_TITLE
    }

    private fun normalizeMetadata(raw: String?, fallback: String): String {
        return if (raw.isNullOrBlank() || raw == UNKNOWN_TAG) fallback else raw.trim()
    }

    private companion object {
        val ALBUM_ART_BASE_URI: Uri = Uri.parse("content://media/external/audio/albumart")
        const val UNKNOWN_TAG = "<unknown>"
        const val UNKNOWN_TITLE = "Unknown Title"
        const val UNKNOWN_ARTIST = "Unknown Artist"
        const val UNKNOWN_ALBUM = "Unknown Album"
    }
}
