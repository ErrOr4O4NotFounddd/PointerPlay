package com.pointerplay.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pointerplay.music.R
import com.pointerplay.music.ui.components.SongListItem
import com.pointerplay.music.ui.components.SongSearchBar
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.ElectricCyanContainer
import com.pointerplay.music.ui.theme.ErrorCoral
import com.pointerplay.music.ui.theme.MidnightBackground
import com.pointerplay.music.ui.theme.MidnightSurface
import com.pointerplay.music.ui.theme.MidnightSurfaceBorder
import com.pointerplay.music.ui.theme.MidnightSurfaceElevated
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.ui.theme.SlateMuted
import com.pointerplay.music.ui.util.formatSongCount
import com.pointerplay.music.viewmodel.SongListUiState

@Composable
fun SongListScreen(
    uiState: SongListUiState,
    onSearchQueryChange: (String) -> Unit,
    onToggleHideShortAudio: () -> Unit,
    onRescanClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightBackground)
            .statusBarsPadding()
    ) {
        LibraryHeader(
            visibleCount = uiState.visibleCount,
            totalCount = uiState.totalLibraryCount,
            isFiltering = uiState.isFilteringActive,
            isLoading = uiState.isLoading,
            hasScannedOnce = uiState.hasScannedOnce,
            onRescanClick = onRescanClick
        )

        SongSearchBar(
            query = uiState.searchQuery,
            onQueryChange = onSearchQueryChange,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        FilterRow(
            hideShortAudio = uiState.hideShortAudio,
            hiddenShortCount = uiState.hiddenShortCount,
            onToggleHideShortAudio = onToggleHideShortAudio
        )

        Spacer(modifier = Modifier.height(8.dp))

        when {
            uiState.isLoading && !uiState.hasScannedOnce -> {
                LoadingState(modifier = Modifier.weight(1f))
            }

            uiState.errorMessage != null && uiState.allSongs.isEmpty() -> {
                ErrorState(
                    message = uiState.errorMessage,
                    onRetry = onRescanClick,
                    modifier = Modifier.weight(1f)
                )
            }

            uiState.filteredSongs.isEmpty() -> {
                EmptyLibraryState(
                    uiState = uiState,
                    onClearSearch = { onSearchQueryChange("") },
                    onShowShortAudio = onToggleHideShortAudio,
                    onRescan = onRescanClick,
                    modifier = Modifier.weight(1f)
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = navBarBottomPadding + 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = uiState.filteredSongs,
                        key = { it.id }
                    ) { track ->
                        SongListItem(track = track)
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryHeader(
    visibleCount: Int,
    totalCount: Int,
    isFiltering: Boolean,
    isLoading: Boolean,
    hasScannedOnce: Boolean,
    onRescanClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ElectricCyanContainer)
                .border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = CrispWhite
            )
            val subtitleText = if (!hasScannedOnce && isLoading) {
                "Scanning library…"
            } else {
                formatSongCount(
                    visibleCount = visibleCount,
                    totalCount = totalCount,
                    isFiltering = isFiltering
                )
            }
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted
            )
        }

        IconButton(
            onClick = onRescanClick,
            enabled = !isLoading
        ) {
            if (isLoading && hasScannedOnce) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = ElectricCyan,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.action_rescan),
                    tint = SlateLight
                )
            }
        }
    }
}

@Composable
private fun FilterRow(
    hideShortAudio: Boolean,
    hiddenShortCount: Int,
    onToggleHideShortAudio: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        FilterChip(
            selected = hideShortAudio,
            onClick = onToggleHideShortAudio,
            label = {
                Text(
                    text = stringResource(R.string.filter_hide_under_30s),
                    style = MaterialTheme.typography.labelMedium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = if (hideShortAudio) Icons.Rounded.Check else Icons.Rounded.FilterAlt,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            shape = RoundedCornerShape(12.dp),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = hideShortAudio,
                borderColor = MidnightSurfaceBorder,
                selectedBorderColor = ElectricCyan.copy(alpha = 0.6f),
                borderWidth = 1.dp,
                selectedBorderWidth = 1.dp
            ),
            colors = FilterChipDefaults.filterChipColors(
                containerColor = MidnightSurface,
                labelColor = SlateLight,
                iconColor = SlateMuted,
                selectedContainerColor = ElectricCyanContainer,
                selectedLabelColor = ElectricCyan,
                selectedLeadingIconColor = ElectricCyan
            )
        )

        if (hideShortAudio && hiddenShortCount > 0) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MidnightSurfaceElevated,
                border = BorderStroke(1.dp, MidnightSurfaceBorder)
            ) {
                Text(
                    text = "$hiddenShortCount hidden",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = ElectricCyan,
            trackColor = MidnightSurfaceElevated,
            strokeWidth = 3.dp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Scanning your local audio files…",
            style = MaterialTheme.typography.bodyLarge,
            color = SlateLight
        )
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    StateMessageCard(
        icon = Icons.Rounded.ErrorOutline,
        iconTint = ErrorCoral,
        title = stringResource(R.string.error_scan_title),
        subtitle = message,
        actionLabel = stringResource(R.string.action_try_again),
        onAction = onRetry,
        modifier = modifier
    )
}

@Composable
private fun EmptyLibraryState(
    uiState: SongListUiState,
    onClearSearch: () -> Unit,
    onShowShortAudio: () -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        uiState.searchQuery.isNotBlank() -> {
            StateMessageCard(
                icon = Icons.Rounded.SearchOff,
                iconTint = ElectricCyan,
                title = stringResource(R.string.empty_search_title),
                subtitle = stringResource(R.string.empty_search_subtitle),
                actionLabel = stringResource(R.string.action_clear_search),
                onAction = onClearSearch,
                modifier = modifier
            )
        }

        uiState.hideShortAudio && uiState.allSongs.isNotEmpty() -> {
            StateMessageCard(
                icon = Icons.Rounded.FilterAlt,
                iconTint = ElectricCyan,
                title = stringResource(R.string.empty_filtered_title),
                subtitle = stringResource(R.string.empty_filtered_subtitle),
                actionLabel = "Show all audio",
                onAction = onShowShortAudio,
                modifier = modifier
            )
        }

        else -> {
            StateMessageCard(
                icon = Icons.Rounded.LibraryMusic,
                iconTint = ElectricCyan,
                title = stringResource(R.string.empty_no_songs_title),
                subtitle = stringResource(R.string.empty_no_songs_subtitle),
                actionLabel = stringResource(R.string.action_rescan),
                onAction = onRescan,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun StateMessageCard(
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(MidnightSurface)
                    .border(1.dp, MidnightSurfaceBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = CrispWhite,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = MidnightBackground
                )
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MidnightBackground
                )
            }
        }
    }
}
