package com.pointerplay.music.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.pointerplay.music.R
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.util.formatDuration

private val IconShadowTint = Color.Black.copy(alpha = 0.65f)
private val PressOverlayColor = Color.White.copy(alpha = 0.11f)
private val SelectedBorderWidth = 1.5.dp
private val DefaultBorderWidth = 0.85.dp

private val SongTitleStyle = TextStyle(
    color = Color.White,
    fontSize = 14.sp,
    fontWeight = FontWeight.SemiBold,
    shadow = PureWhiteTextShadow
)

private val SongTitleSelectedStyle = TextStyle(
    color = Color.White,
    fontSize = 14.sp,
    fontWeight = FontWeight.Bold,
    shadow = PureWhiteTextShadow
)

private val SongSubtitleStyle = TextStyle(
    color = Color.White,
    fontSize = 11.5.sp,
    fontWeight = FontWeight.Normal,
    shadow = PureWhiteTextShadow
)

private val RowPaddingModifier = Modifier
    .fillMaxWidth()
    .padding(start = 8.dp, end = 4.dp, top = 7.dp, bottom = 7.dp)

/**
 * Zero-overhead, 100% transparent border-only song row optimized for 60/120fps fast flings:
 * - No per-row frost, blur, onGloballyPositioned, Animatable, CoroutineScope, or idle graphicsLayer.
 * - Pure white text and icons with crisp dark drop shadow over any wallpaper.
 * - Displays per-song custom cover image when available, else embedded art, else transparent note icon.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongListItem(
    track: AudioTrack,
    isSelected: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    enableFrost: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    isMultiSelectMode: Boolean = false,
    isChecked: Boolean = false,
    showDragHandle: Boolean = false,
    isDragging: Boolean = false,
    dragHandleModifier: Modifier = Modifier,
    subtitleOverride: String? = null,
    customImagePath: String? = null,
    customImageVersion: Long = 0L
) {
    val rowOpacity = LocalGlassSettings.current.songRowOpacity.coerceIn(0f, 1f)
    val pressMagnification = LocalGlassSettings.current.pressMagnification
    val highlightSelected = isSelected || isChecked || isDragging

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val moreInteractionSource = remember { MutableInteractionSource() }

    val subtitleText = subtitleOverride ?: remember(track.duration, track.artist) {
        "${formatDuration(track.duration)}  •  ${track.artist}"
    }

    val fillModifier = when {
        highlightSelected -> Modifier.background(SelectedRowSheenBrush, RowCornerShape16)
        isPressed -> Modifier.background(PressOverlayColor, RowCornerShape16)
        rowOpacity > 0.001f -> Modifier.background(
            MidnightDeepest.copy(alpha = rowOpacity * 0.62f),
            RowCornerShape16
        )
        else -> Modifier
    }

    val borderBrush = if (highlightSelected) SelectedGlassBorderBrush else TransparentRowBorderBrush
    val borderWidth = if (highlightSelected) SelectedBorderWidth else DefaultBorderWidth

    val activeScale = when {
        !pressMagnification -> 1f
        isDragging -> 1.032f
        isPressed -> 1.022f
        highlightSelected && !isMultiSelectMode -> 1.018f
        else -> 1f
    }

    // Apply graphicsLayer / zIndex strictly when pressed, selected, or actively dragged.
    val transformModifier = if (activeScale != 1f || isDragging || isChecked) {
        Modifier
            .zIndex(if (isDragging) 24f else if (isPressed) 12f else 3f)
            .graphicsLayer {
                scaleX = activeScale
                scaleY = activeScale
                clip = false
            }
    } else {
        Modifier
    }

    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onLongClick = onLongClick,
            onClick = onClick
        )
    } else {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(transformModifier)
            .then(clickModifier)
            .clip(RowCornerShape16)
            .then(fillModifier)
            .border(
                width = borderWidth,
                brush = borderBrush,
                shape = RowCornerShape16
            )
    ) {
        Row(
            modifier = RowPaddingModifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isMultiSelectMode) {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassSelectionCheckbox(
                            checked = isChecked,
                            size = 24.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                }
            }

            AlbumArtThumbnail(
                albumArtUri = track.albumArtUri,
                contentDescription = track.album,
                size = 46.dp,
                cornerRadius = 11.dp,
                customImagePath = customImagePath,
                customImageVersion = customImageVersion,
                decodeSizePx = 96,
                enableCrossfade = false
            )

            Spacer(modifier = Modifier.width(11.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = track.title,
                    style = if (highlightSelected) SongTitleSelectedStyle else SongTitleStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    style = SongSubtitleStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(2.dp))

            if (showDragHandle && !isMultiSelectMode) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .then(dragHandleModifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = null,
                        tint = IconShadowTint,
                        modifier = Modifier
                            .size(22.dp)
                            .offset(y = 1.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = stringResource(R.string.action_drag_reorder),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (!isMultiSelectMode) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clickable(
                            interactionSource = moreInteractionSource,
                            indication = null,
                            onClick = onMoreClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = null,
                        tint = IconShadowTint,
                        modifier = Modifier
                            .size(19.dp)
                            .offset(y = 1.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.action_more_options),
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
