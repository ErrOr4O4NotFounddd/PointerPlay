package com.pointerplay.music.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.ElectricCyanContainer
import com.pointerplay.music.ui.theme.MidnightSurfaceBorder
import com.pointerplay.music.ui.theme.MidnightSurfaceElevated

@Composable
fun AlbumArtThumbnail(
    albumArtUri: Uri?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    cornerRadius: Dp = 12.dp
) {
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(ElectricCyanContainer, MidnightSurfaceElevated)
                )
            )
            .border(width = 1.dp, color = MidnightSurfaceBorder, shape = shape),
        contentAlignment = Alignment.Center
    ) {
        if (albumArtUri == null) {
            AlbumArtFallbackIcon(size = size)
        } else {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(albumArtUri)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size),
                loading = { AlbumArtFallbackIcon(size = size) },
                error = { AlbumArtFallbackIcon(size = size) }
            )
        }
    }
}

@Composable
private fun AlbumArtFallbackIcon(size: Dp) {
    Icon(
        imageVector = Icons.Rounded.MusicNote,
        contentDescription = null,
        tint = ElectricCyan.copy(alpha = 0.85f),
        modifier = Modifier.size(size * 0.48f)
    )
}
