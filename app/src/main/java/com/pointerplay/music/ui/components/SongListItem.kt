package com.pointerplay.music.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.pointerplay.music.R
import com.pointerplay.music.data.model.AudioTrack
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.ui.util.formatDuration

@Composable
fun SongListItem(
    track: AudioTrack,
    isSelected: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    enableFrost: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    isMultiSelectMode: Boolean = false,
    isChecked: Boolean = false,
    showDragHandle: Boolean = false,
    isDragging: Boolean = false,
    dragHandleModifier: Modifier = Modifier,
    subtitleOverride: String? = null
) {
    val dragScale by animateFloatAsState(
        targetValue = if (isDragging) 1.032f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "songDragScale"
    )
    val highlightSelected = isSelected || isChecked || isDragging

    CrystalGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 24f else if (isChecked) 3f else 0f)
            .graphicsLayer {
                scaleX = dragScale
                scaleY = dragScale
                clip = false
            },
        shape = RoundedCornerShape(16.dp),
        isSelected = highlightSelected,
        elevationLevel = when {
            isDragging -> 0.42f
            highlightSelected -> 0.14f
            else -> 0.0f
        },
        tintColor = if (isDragging) Color(0xFF0A1D42) else Color(0xFF07122B),
        enableFrost = enableFrost,
        enableHardwareBlur = false,
        useRootAlignment = true,
        onClick = onClick,
        onLongClick = onLongClick,
        pressedScale = if (isDragging) 1.0f else 1.025f,
        selectedScale = if (isDragging) 1.0f else if (isMultiSelectMode) 1.015f else 1.03f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = isMultiSelectMode,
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

            AlbumArtThumbnail(
                albumArtUri = track.albumArtUri,
                contentDescription = track.album,
                size = 46.dp,
                cornerRadius = 11.dp
            )

            Spacer(modifier = Modifier.width(11.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = track.title,
                    color = if (highlightSelected) ElectricCyanGlow else CrispWhite,
                    fontSize = 14.sp,
                    fontWeight = if (highlightSelected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleOverride ?: "${formatDuration(track.duration)}  •  ${track.artist}",
                    color = if (highlightSelected) SlateLight else SlateLight.copy(alpha = 0.68f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Normal,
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
                        contentDescription = stringResource(R.string.action_drag_reorder),
                        tint = if (isDragging) ElectricCyanGlow else SlateLight.copy(alpha = 0.80f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (!isMultiSelectMode) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .crystalGlassInteractive(
                            shape = CircleShape,
                            pressedScale = 1.12f,
                            onClick = onMoreClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.action_more_options),
                        tint = if (highlightSelected) CrispWhite else SlateLight.copy(alpha = 0.72f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
