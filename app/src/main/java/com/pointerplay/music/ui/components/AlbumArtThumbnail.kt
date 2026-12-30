package com.pointerplay.music.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import java.io.File
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

private val FallbackFillColor = Color.White.copy(alpha = 0.04f)
private val FallbackIconShadowTint = Color.Black.copy(alpha = 0.65f)
private val DefaultThumbnailShape = RoundedCornerShape(11.dp)

/**
 * Thread-safe in-memory negative cache for MediaStore albumArtUris that failed to decode,
 * eliminating repeated ContentResolver disk hits during fast flings.
 */
object AlbumArtNegativeCache {
    private val failedUris: MutableSet<String> = Collections.newSetFromMap(ConcurrentHashMap())

    fun isFailed(uriKey: String): Boolean = uriKey in failedUris

    fun markFailed(uriKey: String) {
        failedUris.add(uriKey)
    }
}

@Composable
fun AlbumArtThumbnail(
    albumArtUri: Uri?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp? = 46.dp,
    cornerRadius: Dp = 11.dp,
    shape: Shape = remember(cornerRadius) {
        if (cornerRadius == 11.dp) DefaultThumbnailShape else RoundedCornerShape(cornerRadius)
    },
    customImagePath: String? = null,
    customImageVersion: Long = 0L,
    decodeSizePx: Int? = 96,
    enableCrossfade: Boolean = false
) {
    val context = LocalContext.current
    val sizedModifier = if (size != null) modifier.size(size) else modifier

    val validCustomFile = remember(customImagePath, customImageVersion) {
        customImagePath?.takeIf { it.isNotBlank() }?.let { path ->
            File(path).takeIf { it.exists() }
        }
    }

    val mediaUriKey = albumArtUri?.toString()
    val useMediaUri = validCustomFile == null &&
        mediaUriKey != null &&
        !AlbumArtNegativeCache.isFailed(mediaUriKey)

    val imageRequest = remember(context, validCustomFile, mediaUriKey, useMediaUri, customImageVersion, decodeSizePx, enableCrossfade) {
        when {
            validCustomFile != null -> {
                val version = if (customImageVersion > 0L) customImageVersion else validCustomFile.lastModified()
                val cacheKey = "${validCustomFile.absolutePath}#$version"
                ImageRequest.Builder(context)
                    .data(validCustomFile)
                    .memoryCacheKey(cacheKey)
                    .diskCacheKey(cacheKey)
                    .apply {
                        if (decodeSizePx != null && decodeSizePx > 0) {
                            size(Size(decodeSizePx, decodeSizePx))
                        }
                    }
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .allowHardware(true)
                    .crossfade(enableCrossfade)
                    .build()
            }
            useMediaUri && albumArtUri != null -> {
                val key = mediaUriKey!!
                ImageRequest.Builder(context)
                    .data(albumArtUri)
                    .listener(
                        onError = { _, _ -> AlbumArtNegativeCache.markFailed(key) }
                    )
                    .apply {
                        if (decodeSizePx != null && decodeSizePx > 0) {
                            size(Size(decodeSizePx, decodeSizePx))
                        }
                    }
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .allowHardware(true)
                    .crossfade(enableCrossfade)
                    .build()
            }
            else -> null
        }
    }

    // Ultra-sheer transparent frame with crisp thin white glass border — never an opaque navy square.
    Box(
        modifier = sizedModifier
            .clip(shape)
            .background(FallbackFillColor)
            .border(
                width = 0.85.dp,
                brush = TransparentArtBorderBrush,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        AlbumArtFallbackIcon(size = size)

        if (imageRequest != null) {
            AsyncImage(
                model = imageRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun AlbumArtFallbackIcon(size: Dp?) {
    val iconSize = if (size != null) (size * 0.48f).coerceIn(18.dp, 44.dp) else 34.dp
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = FallbackIconShadowTint,
            modifier = Modifier
                .size(iconSize)
                .offset(y = 1.dp)
        )
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = ElectricCyanGlow,
            modifier = Modifier.size(iconSize)
        )
    }
}
