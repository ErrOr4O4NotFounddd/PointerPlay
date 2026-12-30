package com.pointerplay.music.ui.screens

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pointerplay.music.R
import com.pointerplay.music.data.model.SettingsState
import com.pointerplay.music.data.model.SortOrder
import com.pointerplay.music.service.AudioEffectsBus
import com.pointerplay.music.service.SleepTimerBus
import com.pointerplay.music.ui.components.CrystalGlassSurface
import com.pointerplay.music.ui.components.DefaultGlassBorderBrush
import com.pointerplay.music.ui.components.PrimaryCrystalButton
import com.pointerplay.music.ui.components.SelectedGlassBorderBrush
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.ErrorCoral
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.MidnightSpotlightBlue
import com.pointerplay.music.ui.theme.MidnightSpotlightIndigo
import com.pointerplay.music.ui.theme.SlateLight
import com.pointerplay.music.ui.theme.SlateMuted
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: SettingsState,
    totalLibraryCount: Int,
    totalPlaylistCount: Int,
    songBackgroundCount: Int,
    hiddenShortCount: Int,
    hiddenRecordingsCount: Int,
    isLoading: Boolean,
    onGlassTransparencyChange: (Float) -> Unit,
    onBlurIntensityChange: (Float) -> Unit,
    onSongRowOpacityChange: (Float) -> Unit,
    onBackgroundDimIntensityChange: (Float) -> Unit,
    onChooseAppBackgroundClick: () -> Unit,
    onResetAppBackgroundClick: () -> Unit,
    onClearAllSongBackgroundsClick: () -> Unit,
    onCrystalTouchFeedbackChange: (Boolean) -> Unit,
    onPressMagnificationChange: (Boolean) -> Unit,
    onHideShortAudioChange: (Boolean) -> Unit,
    onHideRecordingsChange: (Boolean) -> Unit,
    onDefaultSortOrderChange: (SortOrder) -> Unit,
    onRescanClick: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val appVersion = remember(context) { readAppVersionName(context.packageManager, context.packageName) }

    Column(modifier = modifier.fillMaxSize()) {
        // Frosted top header bar extending behind status bar.
        CrystalGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RectangleShape,
            elevationLevel = 0.16f,
            borderWidth = 0.dp,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = true,
            maxBlurRadiusDp = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CrystalGlassSurface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        elevationLevel = 0.20f,
                        enableFrost = false,
                        contentAlignment = Alignment.Center,
                        onClick = onBack,
                        pressedScale = 1.09f
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = CrispWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = stringResource(R.string.settings_title),
                            color = CrispWhite,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.settings_subtitle),
                            color = ElectricCyanGlow.copy(alpha = 0.85f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.75.dp)
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.08f),
                                    Color.White.copy(alpha = 0.34f),
                                    ElectricCyanGlow.copy(alpha = 0.28f),
                                    Color.White.copy(alpha = 0.08f)
                                )
                            )
                        )
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 14.dp,
                bottom = navBarBottom + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Glass Appearance
            item {
                SettingsSectionCard(
                    title = "GLASS APPEARANCE",
                    icon = Icons.Rounded.AutoAwesome
                ) {
                    // Live crystal preview lens showing slider changes immediately.
                    CrystalGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        isSelected = true,
                        elevationLevel = 0.05f,
                        enableFrost = true,
                        enableHardwareBlur = true,
                        useRootAlignment = true,
                        maxBlurRadiusDp = 24.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                ElectricCyanGlow.copy(alpha = 0.32f),
                                                Color.White.copy(alpha = 0.14f)
                                            )
                                        )
                                    )
                                    .border(1.dp, SelectedGlassBorderBrush, RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryMusic,
                                    contentDescription = null,
                                    tint = CrispWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Live Liquid Glass Preview",
                                    color = CrispWhite,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Transparency ${(settings.glassTransparency * 100).roundToInt()}%  •  Blur ${(settings.blurIntensity * 100).roundToInt()}%",
                                    color = SlateLight.copy(alpha = 0.85f),
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    GlassSliderRow(
                        icon = Icons.Rounded.Opacity,
                        title = "Glass Transparency",
                        valueLabel = "${(settings.glassTransparency * 100).roundToInt()}%",
                        subtitle = if (settings.glassTransparency >= 0.7f) {
                            "Ultra-clear crystalline panels"
                        } else if (settings.glassTransparency <= 0.3f) {
                            "Richer frost tint for extra contrast"
                        } else {
                            "Balanced Apple-style glass clarity"
                        },
                        value = settings.glassTransparency,
                        onValueChange = onGlassTransparencyChange
                    )

                    GlassSliderRow(
                        icon = Icons.Rounded.BlurOn,
                        title = "Blur Intensity",
                        valueLabel = if (settings.blurIntensity <= 0.12f) {
                            "Crystal"
                        } else if (settings.blurIntensity >= 0.85f) {
                            "Soft Frost"
                        } else {
                            "${(settings.blurIntensity * 100).roundToInt()}%"
                        },
                        subtitle = "Soft frost refraction across glass surfaces",
                        value = settings.blurIntensity,
                        onValueChange = onBlurIntensityChange
                    )
                }
            }

            // 1b. Background & Wallpaper (Step 4)
            item {
                val hasGlobalBackground = !settings.globalBackgroundPath.isNullOrBlank() &&
                    File(settings.globalBackgroundPath).exists()

                SettingsSectionCard(
                    title = "BACKGROUND & WALLPAPER",
                    icon = Icons.Rounded.Wallpaper
                ) {
                    // Live thumbnail preview of Global App Background (or Midnight Blue default).
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(
                                width = 0.9.dp,
                                brush = if (hasGlobalBackground) SelectedGlassBorderBrush else DefaultGlassBorderBrush,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 58.dp, height = 74.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MidnightSpotlightBlue.copy(alpha = 0.72f),
                                            MidnightSpotlightIndigo.copy(alpha = 0.88f),
                                            MidnightDeepest
                                        )
                                    )
                                )
                                .border(0.85.dp, DefaultGlassBorderBrush, RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (hasGlobalBackground) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(File(settings.globalBackgroundPath!!))
                                        .memoryCacheKey("${settings.globalBackgroundPath}|${settings.globalBackgroundUpdatedAt}")
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "Global background preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MidnightDeepest.copy(alpha = settings.backgroundDimIntensity))
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Wallpaper,
                                    contentDescription = null,
                                    tint = ElectricCyanGlow,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = if (hasGlobalBackground) "Custom App Background" else "Midnight Dark Blue",
                                color = CrispWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (hasGlobalBackground) {
                                    "Saved offline in private app storage"
                                } else {
                                    "Default ambient Midnight mesh"
                                },
                                color = SlateLight.copy(alpha = 0.78f),
                                fontSize = 11.5.sp
                            )
                            Text(
                                text = "Dim ${(settings.backgroundDimIntensity * 100).roundToInt()}%",
                                color = ElectricCyanGlow.copy(alpha = 0.90f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PrimaryCrystalButton(
                            label = stringResource(R.string.action_choose_app_background),
                            icon = Icons.Rounded.Wallpaper,
                            onClick = onChooseAppBackgroundClick,
                            modifier = Modifier.weight(1f)
                        )

                        if (hasGlobalBackground) {
                            CrystalGlassSurface(
                                shape = RoundedCornerShape(14.dp),
                                elevationLevel = 0.10f,
                                enableFrost = false,
                                onClick = onResetAppBackgroundClick,
                                pressedScale = 1.05f
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = stringResource(R.string.action_reset_background),
                                        tint = CrispWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Reset",
                                        color = CrispWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    GlassSliderRow(
                        icon = Icons.Rounded.BrightnessMedium,
                        title = "Background Dimming",
                        valueLabel = "${(settings.backgroundDimIntensity * 100).roundToInt()}%",
                        subtitle = "Midnight scrim keeping text & glass edges readable",
                        value = settings.backgroundDimIntensity,
                        valueRange = SettingsState.MIN_BACKGROUND_DIM_INTENSITY..SettingsState.MAX_BACKGROUND_DIM_INTENSITY,
                        onValueChange = onBackgroundDimIntensityChange
                    )

                    GlassSliderRow(
                        icon = Icons.Rounded.Opacity,
                        title = "Song Card Opacity",
                        valueLabel = if (settings.songRowOpacity <= 0.01f) {
                            "Clear"
                        } else {
                            "${(settings.songRowOpacity * 100).roundToInt()}%"
                        },
                        subtitle = if (settings.songRowOpacity <= 0.01f) {
                            "100% transparent border-only song & artist rows"
                        } else {
                            "Adds translucent Midnight tint behind song rows"
                        },
                        value = settings.songRowOpacity,
                        onValueChange = onSongRowOpacityChange
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(15.dp))
                            .background(Color.White.copy(alpha = 0.045f))
                            .border(0.75.dp, DefaultGlassBorderBrush, RoundedCornerShape(15.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wallpaper,
                            contentDescription = null,
                            tint = ElectricCyanGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Individual song images stay strictly on that song's spinning CD disc & Mini-Player and never override the main app background.",
                            color = SlateLight.copy(alpha = 0.84f),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }

                    // Compact summary of per-song custom backgrounds + Clear All button.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(15.dp))
                            .background(Color.White.copy(alpha = 0.045f))
                            .border(0.75.dp, DefaultGlassBorderBrush, RoundedCornerShape(15.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Per-Song Backgrounds",
                                color = CrispWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = when (songBackgroundCount) {
                                    0 -> "No custom song backgrounds set"
                                    1 -> "1 song has a custom background"
                                    else -> "$songBackgroundCount songs have custom backgrounds"
                                },
                                color = SlateLight.copy(alpha = 0.74f),
                                fontSize = 11.sp
                            )
                        }

                        if (songBackgroundCount > 0) {
                            CrystalGlassSurface(
                                shape = RoundedCornerShape(50),
                                elevationLevel = 0.12f,
                                enableFrost = false,
                                onClick = onClearAllSongBackgroundsClick,
                                pressedScale = 1.06f
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = ErrorCoral,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Clear All",
                                        color = ErrorCoral,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Interaction & Feedback
            item {
                SettingsSectionCard(
                    title = "INTERACTION & FEEDBACK",
                    icon = Icons.Rounded.TouchApp
                ) {
                    GlassToggleRow(
                        icon = Icons.Rounded.TouchApp,
                        title = "Crystal Touch Feedback",
                        subtitle = "Radial specular flash & subtle haptics on tap",
                        checked = settings.crystalTouchFeedback,
                        onCheckedChange = onCrystalTouchFeedbackChange
                    )

                    GlassToggleRow(
                        icon = Icons.Rounded.ZoomIn,
                        title = "Press & Selected Magnification",
                        subtitle = "Apple-style spring scale-up animation",
                        checked = settings.pressMagnification,
                        onCheckedChange = onPressMagnificationChange
                    )
                }
            }

            // 3. Music Library
            item {
                SettingsSectionCard(
                    title = "MUSIC LIBRARY",
                    icon = Icons.Rounded.LibraryMusic
                ) {
                    GlassToggleRow(
                        icon = Icons.Rounded.FilterAlt,
                        title = stringResource(R.string.filter_hide_under_30s),
                        subtitle = when {
                            hiddenShortCount == 0 -> "No short clips detected"
                            settings.hideShortAudio -> "$hiddenShortCount short clips hidden (synced)"
                            else -> "Showing $hiddenShortCount short clips (synced)"
                        },
                        checked = settings.hideShortAudio,
                        onCheckedChange = onHideShortAudioChange
                    )

                    GlassToggleRow(
                        icon = Icons.Rounded.MicOff,
                        title = stringResource(R.string.filter_hide_recordings),
                        subtitle = when {
                            hiddenRecordingsCount == 0 -> "No call/voice recordings found"
                            settings.hideRecordings -> "$hiddenRecordingsCount recordings hidden (synced)"
                            else -> "Showing $hiddenRecordingsCount recordings (synced)"
                        },
                        checked = settings.hideRecordings,
                        onCheckedChange = onHideRecordingsChange
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Default Sort Order",
                        color = CrispWhite,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        SortOrder.entries.forEach { order ->
                            val isSelected = order == settings.defaultSortOrder
                            CrystalGlassSurface(
                                shape = RoundedCornerShape(50),
                                isSelected = isSelected,
                                elevationLevel = if (isSelected) 0.16f else 0.0f,
                                enableFrost = false,
                                onClick = { onDefaultSortOrderChange(order) },
                                pressedScale = 1.08f,
                                selectedScale = 1.07f
                            ) {
                                Text(
                                    text = order.label,
                                    color = if (isSelected) CrispWhite else SlateLight.copy(alpha = 0.85f),
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    CrystalGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        isSelected = true,
                        elevationLevel = 0.18f,
                        enableFrost = false,
                        enabled = !isLoading,
                        onClick = onRescanClick,
                        pressedScale = 1.035f
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = ElectricCyanGlow,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = ElectricCyanGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isLoading) "Scanning device audio…" else stringResource(R.string.action_rescan_device),
                                color = CrispWhite,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 4. Playback Features & Roadmap
            item {
                SettingsSectionCard(
                    title = "PLAYBACK & UPCOMING",
                    icon = Icons.Rounded.AutoAwesome
                ) {
                    ComingSoonBadgeRow(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        title = "Offline Playlists (Room)",
                        subtitle = "Create, rename, reorder & 1-click Select All",
                        badgeLabel = "Active"
                    )
                    ComingSoonBadgeRow(
                        icon = Icons.Rounded.DragIndicator,
                        title = "Expanded Sorting & Drag-and-Drop",
                        subtitle = "8 sort modes including custom persistent song order",
                        badgeLabel = "Active"
                    )
                    ComingSoonBadgeRow(
                        icon = Icons.Rounded.Headphones,
                        title = "TWS Headset Controls",
                        subtitle = "Single/double/triple-tap playback & button fallback",
                        badgeLabel = "Active"
                    )
                    ComingSoonBadgeRow(
                        icon = Icons.Rounded.Speed,
                        title = "Speed Control",
                        subtitle = "0.25x–2.0x presets & slider (pitch preserved)",
                        badgeLabel = "Active"
                    )
                    ComingSoonBadgeRow(
                        icon = Icons.Rounded.ContentCut,
                        title = "Audio Trimmer / Rename / Delete / Ringtone",
                        subtitle = "Native cutter, Scoped Storage file ops, Share & Info",
                        badgeLabel = "Active"
                    )
                    SettingsEqualizerRow(onClick = onOpenEqualizer)
                    SettingsSleepTimerRow(onClick = onOpenSleepTimer)
                }
            }

            // 5. About
            item {
                SettingsSectionCard(
                    title = "ABOUT",
                    icon = Icons.Rounded.Info
                ) {
                    AboutInfoRow(label = "App Name", value = stringResource(R.string.app_name))
                    AboutInfoRow(label = "Version", value = appVersion)
                    AboutInfoRow(label = "Scanned Tracks", value = "$totalLibraryCount tracks")
                    AboutInfoRow(label = "Playlists", value = "$totalPlaylistCount saved")
                    AboutInfoRow(label = "Package", value = context.packageName)
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    CrystalGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevationLevel = 0.08f,
        enableFrost = true,
        enableHardwareBlur = true,
        useRootAlignment = true,
        maxBlurRadiusDp = 20.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ElectricCyanGlow,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title,
                    color = ElectricCyanGlow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )
            }
            content()
        }
    }
}

@Composable
private fun GlassSliderRow(
    icon: ImageVector,
    title: String,
    valueLabel: String,
    subtitle: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CrispWhite.copy(alpha = 0.88f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                color = CrispWhite,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(0.75.dp, DefaultGlassBorderBrush, RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 2.dp)
            ) {
                Text(
                    text = valueLabel,
                    color = ElectricCyanGlow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = subtitle,
            color = SlateLight.copy(alpha = 0.72f),
            fontSize = 11.5.sp,
            modifier = Modifier.padding(start = 26.dp)
        )
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = CrispWhite,
                activeTrackColor = ElectricCyanGlow,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun GlassToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    CrystalGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        isSelected = checked,
        elevationLevel = 0.04f,
        enableFrost = false,
        onClick = { onCheckedChange(!checked) },
        pressedScale = 1.025f,
        selectedScale = 1.0f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) ElectricCyanGlow else SlateLight.copy(alpha = 0.75f),
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = CrispWhite,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = SlateLight.copy(alpha = 0.74f),
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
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

@Composable
private fun SettingsEqualizerRow(onClick: () -> Unit) {
    val eqState by AudioEffectsBus.state.collectAsStateWithLifecycle()
    InteractiveAudioToolRow(
        icon = Icons.Rounded.Equalizer,
        title = "Equalizer & Bass Boost",
        subtitle = "${eqState.bands.size}-band EQ, presets & 3D surround",
        badgeLabel = eqState.compactStatusBadge,
        isActive = eqState.isEnabled,
        onClick = onClick
    )
}

@Composable
private fun SettingsSleepTimerRow(onClick: () -> Unit) {
    val sleepState by SleepTimerBus.state.collectAsStateWithLifecycle()
    InteractiveAudioToolRow(
        icon = Icons.Rounded.Bedtime,
        title = "Sleep Timer",
        subtitle = "Auto-pause with 5s fade-out or end of song",
        badgeLabel = sleepState.formatRemainingCompact(),
        isActive = sleepState.isActive,
        onClick = onClick
    )
}

@Composable
private fun InteractiveAudioToolRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeLabel: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    CrystalGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        isSelected = isActive,
        elevationLevel = if (isActive) 0.14f else 0.04f,
        enableFrost = false,
        onClick = onClick,
        pressedScale = 1.025f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isActive) ElectricCyanGlow else CrispWhite.copy(alpha = 0.86f),
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = CrispWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = SlateMuted,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isActive) ElectricCyan.copy(alpha = 0.20f)
                        else Color.White.copy(alpha = 0.08f)
                    )
                    .border(
                        width = 0.8.dp,
                        brush = if (isActive) SelectedGlassBorderBrush else DefaultGlassBorderBrush,
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeLabel,
                    color = if (isActive) ElectricCyanGlow else SlateLight.copy(alpha = 0.85f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ComingSoonBadgeRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeLabel: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(0.75.dp, DefaultGlassBorderBrush, RoundedCornerShape(15.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SlateLight.copy(alpha = 0.70f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = CrispWhite.copy(alpha = 0.88f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = SlateMuted,
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(ElectricCyanGlow.copy(alpha = 0.12f))
                .border(0.75.dp, ElectricCyanGlow.copy(alpha = 0.38f), RoundedCornerShape(50))
                .padding(horizontal = 9.dp, vertical = 3.dp)
        ) {
            Text(
                text = badgeLabel,
                color = ElectricCyanGlow,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AboutInfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = SlateLight.copy(alpha = 0.72f),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            color = CrispWhite,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Suppress("DEPRECATION")
private fun readAppVersionName(packageManager: PackageManager, packageName: String): String {
    return try {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            packageManager.getPackageInfo(packageName, 0)
        }
        info.versionName ?: "1.0.0"
    } catch (_: Exception) {
        "1.0.0"
    }
}
