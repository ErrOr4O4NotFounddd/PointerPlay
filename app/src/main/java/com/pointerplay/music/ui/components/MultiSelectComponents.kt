package com.pointerplay.music.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pointerplay.music.R
import com.pointerplay.music.data.local.ToneFollowUpAction
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.ErrorCoral
import com.pointerplay.music.ui.theme.IceBlue
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.viewmodel.ToastEvent
import kotlinx.coroutines.delay

@Composable
fun GlassSelectionCheckbox(
    checked: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    enabled: Boolean = true
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            checked && enabled -> ElectricCyan
            checked && !enabled -> ElectricCyan.copy(alpha = 0.45f)
            else -> Color.White.copy(alpha = 0.08f)
        },
        animationSpec = tween(durationMillis = 160),
        label = "checkboxFill"
    )
    val borderBrush = if (checked) {
        SelectedGlassBorderBrush
    } else {
        DefaultGlassBorderBrush
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(
                width = if (checked) 1.4.dp else 1.dp,
                brush = borderBrush,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = checked,
            enter = fadeIn(tween(120)) + scaleIn(
                initialScale = 0.55f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ),
            exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.6f)
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = if (enabled) MidnightDeepest else CrispWhite.copy(alpha = 0.85f),
                modifier = Modifier.size(size * 0.64f)
            )
        }
    }
}

@Composable
fun SelectAllCrystalPill(
    allSelected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false
) {
    val label = stringResource(
        if (allSelected) R.string.action_deselect_all else R.string.action_select_all
    )
    CrystalGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        isSelected = allSelected,
        elevationLevel = if (allSelected) 0.24f else 0.14f,
        enableFrost = false,
        enabled = enabled,
        onClick = onToggle,
        pressedScale = 1.07f,
        selectedScale = 1.04f
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 11.dp else 14.dp,
                vertical = if (compact) 7.dp else 8.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (allSelected) Icons.Rounded.RemoveDone else Icons.Rounded.DoneAll,
                contentDescription = null,
                tint = when {
                    !enabled -> SlateLight.copy(alpha = 0.40f)
                    allSelected -> ElectricCyanGlow
                    else -> CrispWhite
                },
                modifier = Modifier.size(if (compact) 15.dp else 16.dp)
            )
            Text(
                text = label,
                color = when {
                    !enabled -> SlateLight.copy(alpha = 0.40f)
                    allSelected -> CrispWhite
                    else -> CrispWhite.copy(alpha = 0.94f)
                },
                fontSize = if (compact) 11.5.sp else 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun FloatingSelectionBar(
    selectedCount: Int,
    allVisibleSelected: Boolean,
    hasVisibleItems: Boolean,
    primaryActionLabel: String,
    primaryActionIcon: ImageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
    isDestructiveAction: Boolean = false,
    onToggleSelectAll: () -> Unit,
    onPrimaryAction: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryActionLabel: String? = null,
    secondaryActionIcon: ImageVector = Icons.Rounded.DeleteOutline,
    isSecondaryDestructive: Boolean = true,
    onSecondaryAction: (() -> Unit)? = null
) {
    CrystalGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        isSelected = true,
        elevationLevel = 0.42f,
        tintColor = Color(0xFF060E22),
        minTintAlpha = 0.56f,
        enableFrost = true,
        enableHardwareBlur = true,
        useRootAlignment = true,
        maxBlurRadiusDp = 24.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1-click Select All / Deselect All toggle pill.
                SelectAllCrystalPill(
                    allSelected = allVisibleSelected,
                    enabled = hasVisibleItems,
                    compact = true,
                    onToggle = onToggleSelectAll
                )

                // Selected count readout.
                Text(
                    text = "$selectedCount selected",
                    color = CrispWhite,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Close / Done button.
                CrystalGlassSurface(
                    modifier = Modifier.size(34.dp),
                    shape = CircleShape,
                    elevationLevel = 0.16f,
                    enableFrost = false,
                    contentAlignment = Alignment.Center,
                    onClick = onClose,
                    pressedScale = 1.10f
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = CrispWhite,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Action bar row (full-width primary action, or primary + compact secondary Delete button).
            val actionEnabled = selectedCount > 0
            val resolvedIcon = if (isDestructiveAction && primaryActionIcon == Icons.AutoMirrored.Rounded.PlaylistAdd) {
                Icons.Rounded.DeleteOutline
            } else {
                primaryActionIcon
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrimaryCrystalButton(
                        label = primaryActionLabel,
                        icon = resolvedIcon,
                        enabled = actionEnabled,
                        isDestructive = isDestructiveAction,
                        onClick = onPrimaryAction,
                        horizontalPadding = 14.dp,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryCrystalButton(
                        label = secondaryActionLabel,
                        icon = secondaryActionIcon,
                        enabled = actionEnabled,
                        isDestructive = isSecondaryDestructive,
                        horizontalPadding = 14.dp,
                        onClick = onSecondaryAction
                    )
                }
            } else {
                PrimaryCrystalButton(
                    label = primaryActionLabel,
                    icon = resolvedIcon,
                    enabled = actionEnabled,
                    isDestructive = isDestructiveAction,
                    onClick = onPrimaryAction,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlassToastOverlay(
    toast: ToastEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onActionClick: (ToneFollowUpAction) -> Unit = {}
) {
    LaunchedEffect(toast?.id) {
        if (toast != null) {
            delay(toast.durationMs)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = toast != null,
        enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { -it / 2 }),
        exit = fadeOut(tween(220)) + slideOutVertically(targetOffsetY = { -it / 2 }),
        modifier = modifier
    ) {
        toast?.let { event ->
            val hasActions = event.actions.isNotEmpty()
            CrystalGlassSurface(
                shape = RoundedCornerShape(if (hasActions) 22.dp else 50.dp),
                isSelected = true,
                elevationLevel = 0.54f,
                tintColor = Color(0xFF060E22),
                minTintAlpha = 0.72f,
                enableFrost = true,
                enableHardwareBlur = true,
                useRootAlignment = true,
                maxBlurRadiusDp = 24.dp,
                onClick = if (hasActions) null else onDismiss,
                pressedScale = if (hasActions) 1.0f else 1.03f
            ) {
                if (!hasActions) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = ElectricCyanGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = event.message,
                            color = CrispWhite,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = ElectricCyanGlow,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(17.dp)
                            )
                            Text(
                                text = event.message,
                                color = CrispWhite,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 17.sp,
                                modifier = Modifier.weight(1f)
                            )
                            CrystalGlassSurface(
                                modifier = Modifier.size(26.dp),
                                shape = CircleShape,
                                elevationLevel = 0.12f,
                                enableFrost = false,
                                contentAlignment = Alignment.Center,
                                onClick = onDismiss,
                                pressedScale = 1.10f
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.action_close),
                                        tint = CrispWhite,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            event.actions.forEach { item ->
                                CrystalGlassSurface(
                                    shape = RoundedCornerShape(50),
                                    isSelected = true,
                                    elevationLevel = 0.18f,
                                    enableFrost = false,
                                    onClick = {
                                        onActionClick(item.action)
                                        onDismiss()
                                    },
                                    pressedScale = 1.05f
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null,
                                            tint = ElectricCyanGlow,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = item.label,
                                            color = CrispWhite,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
