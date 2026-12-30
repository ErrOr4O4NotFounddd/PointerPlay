package com.pointerplay.music.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.GlassBorderTopLeft
import com.pointerplay.music.ui.theme.MidnightSpotlightBlue
import com.pointerplay.music.ui.theme.MidnightSpotlightIndigo

@Composable
fun AlbumArtThumbnail(
    albumArtUri: Uri?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp? = 46.dp,
    cornerRadius: Dp = 11.dp,
    shape: Shape = RoundedCornerShape(cornerRadius)
) {
    val sizedModifier = if (size != null) modifier.size(size) else modifier

    Box(
        modifier = sizedModifier
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        MidnightSpotlightBlue.copy(alpha = 0.55f),
                        MidnightSpotlightIndigo.copy(alpha = 0.72f),
                        Color(0xFF0A1634).copy(alpha = 0.85f)
                    )
                )
            )
            .border(
                width = 0.75.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        GlassBorderTopLeft,
                        Color.White.copy(alpha = 0.06f)
                    )
                ),
                shape = shape
            ),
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
                modifier = Modifier.fillMaxSize(),
                loading = { AlbumArtFallbackIcon(size = size) },
                error = { AlbumArtFallbackIcon(size = size) }
            )
        }
    }
}

@Composable
private fun AlbumArtFallbackIcon(size: Dp?) {
    val iconSize = if (size != null) (size * 0.46f).coerceIn(18.dp, 44.dp) else 34.dp
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.10f),
                        Color.Transparent
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = ElectricCyan.copy(alpha = 0.90f),
            modifier = Modifier.size(iconSize)
        )
    }
}
