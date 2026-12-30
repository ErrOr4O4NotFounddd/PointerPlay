package com.pointerplay.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.pointerplay.music.R
import com.pointerplay.music.data.model.LibraryTab
import com.pointerplay.music.data.model.SortOrder
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.ui.theme.SlateMuted

@Composable
fun InlineActionBar(
    activeTab: LibraryTab,
    activeCount: Int,
    searchQuery: String,
    hideShortAudio: Boolean,
    hiddenShortCount: Int,
    hideRecordings: Boolean,
    hiddenRecordingsCount: Int,
    sortOrder: SortOrder,
    isLoading: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onRescanClick: () -> Unit,
    onToggleHideShortAudio: () -> Unit,
    onToggleHideRecordings: () -> Unit,
    onShuffleClick: () -> Unit,
    onSortOrderSelected: (SortOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    var showFilterMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    val popupOffsetY = with(density) { 48.dp.roundToPx() }

    val placeholder = when (activeTab) {
        LibraryTab.SONGS -> "Search songs ($activeCount)"
        LibraryTab.ALBUMS -> "Search albums ($activeCount)"
        LibraryTab.ARTISTS -> "Search artists ($activeCount)"
        LibraryTab.PLAYLIST -> "Search playlists ($activeCount)"
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CrystalGlassSurface(
            modifier = Modifier
                .weight(1f)
                .height(40.dp),
            shape = RoundedCornerShape(50),
            isSelected = searchQuery.isNotEmpty(),
            elevationLevel = 0.10f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = true,
            maxBlurRadiusDp = 16.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(start = 11.dp, end = if (searchQuery.isNotEmpty()) 4.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = if (searchQuery.isNotEmpty()) ElectricCyanGlow else SlateLight.copy(alpha = 0.78f),
                    modifier = Modifier.size(16.dp)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = SlateLight.copy(alpha = 0.68f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = CrispWhite,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(ElectricCyanGlow),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (searchQuery.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .crystalGlassInteractive(
                                shape = CircleShape,
                                pressedScale = 1.12f,
                                onClick = { onSearchQueryChange("") }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_clear_search),
                            tint = CrispWhite,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GlassActionIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.action_rescan),
                enabled = !isLoading,
                isLoading = isLoading,
                tint = CrispWhite,
                onClick = onRescanClick
            )

            Box {
                val hasActiveFilter = hideShortAudio || hideRecordings
                GlassActionIconButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.action_filter),
                    isSelected = showFilterMenu,
                    tint = if (hasActiveFilter || showFilterMenu) ElectricCyanGlow else CrispWhite,
                    showActiveDot = hasActiveFilter,
                    onClick = {
                        showSortMenu = false
                        showFilterMenu = true
                    }
                )

                if (showFilterMenu) {
                    Popup(
                        alignment = Alignment.TopEnd,
                        offset = IntOffset(0, popupOffsetY),
                        onDismissRequest = { showFilterMenu = false },
                        properties = PopupProperties(focusable = true)
                    ) {
                        CrystalGlassSurface(
                            modifier = Modifier.width(296.dp),
                            shape = RoundedCornerShape(22.dp),
                            isSelected = true,
                            elevationLevel = 0.56f,
                            enableFrost = true,
                            enableHardwareBlur = true,
                            useRootAlignment = false,
                            maxBlurRadiusDp = 24.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "LIBRARY FILTERS",
                                    color = ElectricCyanGlow,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )

                                FilterToggleCard(
                                    title = stringResource(R.string.filter_hide_under_30s),
                                    subtitle = when {
                                        hiddenShortCount == 0 -> "No short clips detected"
                                        hideShortAudio -> "$hiddenShortCount short clips hidden"
                                        else -> "Showing $hiddenShortCount short clips"
                                    },
                                    checked = hideShortAudio,
                                    onToggle = onToggleHideShortAudio
                                )

                                FilterToggleCard(
                                    title = stringResource(R.string.filter_hide_recordings),
                                    subtitle = when {
                                        hiddenRecordingsCount == 0 -> "No call/voice recordings found"
                                        hideRecordings -> "$hiddenRecordingsCount recordings hidden"
                                        else -> "Showing $hiddenRecordingsCount recordings"
                                    },
                                    checked = hideRecordings,
                                    onToggle = onToggleHideRecordings
                                )
                            }
                        }
                    }
                }
            }

            GlassActionIconButton(
                icon = Icons.Rounded.Shuffle,
                contentDescription = stringResource(R.string.action_shuffle),
                tint = CrispWhite,
                onClick = onShuffleClick
            )

            Box {
                GlassActionIconButton(
                    icon = Icons.AutoMirrored.Rounded.Sort,
                    contentDescription = stringResource(R.string.action_sort),
                    isSelected = showSortMenu,
                    tint = if (sortOrder != SortOrder.TITLE_ASC || showSortMenu) {
                        ElectricCyanGlow
                    } else {
                        CrispWhite
                    },
                    showActiveDot = sortOrder != SortOrder.TITLE_ASC,
                    onClick = {
                        showFilterMenu = false
                        showSortMenu = true
                    }
                )

                if (showSortMenu) {
                    Popup(
                        alignment = Alignment.TopEnd,
                        offset = IntOffset(0, popupOffsetY),
                        onDismissRequest = { showSortMenu = false },
                        properties = PopupProperties(focusable = true)
                    ) {
                        CrystalGlassSurface(
                            modifier = Modifier.width(268.dp),
                            shape = RoundedCornerShape(22.dp),
                            isSelected = true,
                            elevationLevel = 0.56f,
                            enableFrost = true,
                            enableHardwareBlur = true,
                            useRootAlignment = false,
                            maxBlurRadiusDp = 24.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "SORT BY",
                                    color = ElectricCyanGlow,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                SortOrder.entries.forEach { order ->
                                    val selected = order == sortOrder
                                    CrystalGlassSurface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(13.dp),
                                        isSelected = selected,
                                        elevationLevel = if (selected) 0.14f else 0.0f,
                                        enableFrost = false,
                                        onClick = {
                                            onSortOrderSelected(order)
                                            showSortMenu = false
                                        },
                                        pressedScale = 1.035f,
                                        selectedScale = 1.025f
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = order.label,
                                                color = if (selected) CrispWhite else SlateLight,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (selected) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = ElectricCyanGlow,
                                                    modifier = Modifier.size(15.dp)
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
    }
}

@Composable
private fun GlassActionIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    isLoading: Boolean = false,
    showActiveDot: Boolean = false
) {
    Box(
        modifier = Modifier.size(40.dp),
        contentAlignment = Alignment.Center
    ) {
        CrystalGlassSurface(
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            isSelected = isSelected,
            elevationLevel = 0.14f,
            enableFrost = true,
            enableHardwareBlur = false,
            useRootAlignment = true,
            contentAlignment = Alignment.Center,
            enabled = enabled,
            onClick = onClick,
            pressedScale = 1.08f,
            selectedScale = 1.07f
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = ElectricCyanGlow,
                        trackColor = SlateMuted.copy(alpha = 0.25f),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (showActiveDot && !isLoading) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-1).dp, y = 1.dp)
                    .zIndex(20f)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(MidnightDeepest.copy(alpha = 0.92f))
                    .border(1.dp, MidnightDeepest, CircleShape)
                    .padding(1.75.dp)
                    .clip(CircleShape)
                    .background(ElectricCyanGlow)
            )
        }
    }
}

@Composable
private fun FilterToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    CrystalGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        isSelected = checked,
        elevationLevel = 0.10f,
        enableFrost = false,
        onClick = onToggle,
        pressedScale = 1.03f,
        selectedScale = 1.0f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = CrispWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = SlateLight.copy(alpha = 0.78f),
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MidnightDeepest,
                    checkedTrackColor = ElectricCyan,
                    checkedBorderColor = ElectricCyanGlow,
                    uncheckedThumbColor = SlateLight,
                    uncheckedTrackColor = Color.White.copy(alpha = 0.12f),
                    uncheckedBorderColor = Color.White.copy(alpha = 0.30f)
                )
            )
        }
    }
}
