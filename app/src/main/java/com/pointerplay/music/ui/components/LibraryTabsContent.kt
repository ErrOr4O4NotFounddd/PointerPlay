package com.pointerplay.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pointerplay.music.R
import com.pointerplay.music.data.model.AlbumGroup
import com.pointerplay.music.data.model.ArtistGroup
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.ui.util.formatAlbumCountLabel
import com.pointerplay.music.ui.util.formatSongCountLabel

private val CardTitleStyle = TextStyle(
    color = Color.White,
    fontSize = 13.5.sp,
    fontWeight = FontWeight.SemiBold,
    shadow = PureWhiteTextShadow
)

private val CardSubtitleStyle = TextStyle(
    color = Color.White,
    fontSize = 11.5.sp,
    fontWeight = FontWeight.Normal,
    shadow = PureWhiteTextShadow
)

private val CardMetaStyle = TextStyle(
    color = Color.White,
    fontSize = 11.sp,
    fontWeight = FontWeight.Medium,
    shadow = PureWhiteTextShadow
)

private val ArtistTitleStyle = TextStyle(
    color = Color.White,
    fontSize = 14.sp,
    fontWeight = FontWeight.SemiBold,
    shadow = PureWhiteTextShadow
)

@Composable
fun AlbumsGrid(
    albums: List<AlbumGroup>,
    selectedAlbumKey: String?,
    bottomPadding: Dp,
    onAlbumClick: (AlbumGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    val rowOpacity = LocalGlassSettings.current.songRowOpacity.coerceIn(0f, 1f)

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 6.dp,
            bottom = bottomPadding
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = albums,
            key = { it.key },
            contentType = { "album" }
        ) { album ->
            val isSelected = album.key == selectedAlbumKey
            val fillModifier = when {
                isSelected -> Modifier.background(SelectedRowSheenBrush, RowCornerShape18)
                rowOpacity > 0.001f -> Modifier.background(
                    MidnightDeepest.copy(alpha = rowOpacity * 0.56f),
                    RowCornerShape18
                )
                else -> Modifier
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .crystalGlassInteractive(
                        isSelected = isSelected,
                        shape = RowCornerShape18,
                        pressedScale = 1.035f,
                        selectedScale = 1.028f,
                        onClick = { onAlbumClick(album) }
                    )
                    .clip(RowCornerShape18)
                    .then(fillModifier)
                    .border(
                        width = if (isSelected) 1.5.dp else 0.85.dp,
                        brush = if (isSelected) SelectedGlassBorderBrush else TransparentRowBorderBrush,
                        shape = RowCornerShape18
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    AlbumArtThumbnail(
                        albumArtUri = album.albumArtUri,
                        contentDescription = album.name,
                        size = null,
                        cornerRadius = 13.dp,
                        decodeSizePx = 320,
                        enableCrossfade = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                    )

                    Spacer(modifier = Modifier.height(9.dp))

                    Text(
                        text = album.name,
                        style = CardTitleStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = album.artist,
                        style = CardSubtitleStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatSongCountLabel(album.songs.size),
                        style = CardMetaStyle,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ArtistsList(
    artists: List<ArtistGroup>,
    selectedArtistName: String?,
    bottomPadding: Dp,
    onArtistClick: (ArtistGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    val rowOpacity = LocalGlassSettings.current.songRowOpacity.coerceIn(0f, 1f)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 6.dp,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        items(
            items = artists,
            key = { it.name.lowercase() },
            contentType = { "artist" }
        ) { artist ->
            val isSelected = selectedArtistName != null &&
                artist.name.equals(selectedArtistName, ignoreCase = true)
            val fillModifier = when {
                isSelected -> Modifier.background(SelectedRowSheenBrush, RowCornerShape16)
                rowOpacity > 0.001f -> Modifier.background(
                    MidnightDeepest.copy(alpha = rowOpacity * 0.62f),
                    RowCornerShape16
                )
                else -> Modifier
            }

            // 100% transparent border-only artist row matching SongListItem.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .crystalGlassInteractive(
                        isSelected = isSelected,
                        shape = RowCornerShape16,
                        pressedScale = 1.025f,
                        selectedScale = 1.028f,
                        onClick = { onArtistClick(artist) }
                    )
                    .clip(RowCornerShape16)
                    .then(fillModifier)
                    .border(
                        width = if (isSelected) 1.5.dp else 0.85.dp,
                        brush = if (isSelected) SelectedGlassBorderBrush else TransparentRowBorderBrush,
                        shape = RowCornerShape16
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (artist.albumArtUri != null) {
                        AlbumArtThumbnail(
                            albumArtUri = artist.albumArtUri,
                            contentDescription = artist.name,
                            size = 44.dp,
                            shape = CircleShape,
                            decodeSizePx = 96,
                            enableCrossfade = false
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.04f))
                                .border(0.85.dp, TransparentArtBorderBrush, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .size(22.dp)
                                    .offset(y = 1.dp)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = ElectricCyanGlow,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = artist.name,
                            style = ArtistTitleStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatSongCountLabel(artist.songs.size)}  •  ${formatAlbumCountLabel(artist.albumCount)}",
                            style = CardSubtitleStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .size(20.dp)
                                .offset(y = 1.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistEmptyState(
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, bottom = bottomPadding),
        contentAlignment = Alignment.Center
    ) {
        CrystalGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            elevationLevel = 0.14f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = true,
            maxBlurRadiusDp = 22.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp, vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    ElectricCyanGlow.copy(alpha = 0.30f),
                                    Color.White.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .border(1.2.dp, SelectedGlassBorderBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = ElectricCyanGlow,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = stringResource(R.string.empty_playlists_title),
                    color = CrispWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.empty_playlists_subtitle),
                    color = SlateLight.copy(alpha = 0.80f),
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
