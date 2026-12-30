package com.pointerplay.music.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.pointerplay.music.R
import com.pointerplay.music.data.model.LibraryTab
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.SlateLight

@Composable
fun LibraryTopBar(
    selectedTab: LibraryTab,
    isSettingsOpen: Boolean,
    onTabSelected: (LibraryTab) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = remember { LibraryTab.entries }
    val settings = LocalGlassSettings.current

    CrystalGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RectangleShape,
        elevationLevel = 0.14f,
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
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .background(
                            color = Color.White.copy(alpha = 0.055f),
                            shape = RoundedCornerShape(50)
                        )
                        .border(
                            width = 0.75.dp,
                            brush = DefaultGlassBorderBrush,
                            shape = RoundedCornerShape(50)
                        )
                        .padding(3.dp)
                ) {
                    val tabWidth = maxWidth / tabs.size
                    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
                    val pillOffset by animateDpAsState(
                        targetValue = tabWidth * selectedIndex,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "activeTabPillOffset"
                    )
                    val pillScale by animateFloatAsState(
                        targetValue = if (settings.pressMagnification) 1.07f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "activeTabPillScale"
                    )

                    // Raised floating crystal-glass lens pill behind the active tab.
                    Box(
                        modifier = Modifier
                            .offset(x = pillOffset)
                            .width(tabWidth)
                            .fillMaxHeight()
                            .zIndex(2f)
                            .graphicsLayer {
                                scaleX = pillScale
                                scaleY = pillScale
                                clip = false
                            }
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.24f),
                                        ElectricCyanGlow.copy(alpha = 0.14f),
                                        Color.White.copy(alpha = 0.08f)
                                    )
                                ),
                                shape = RoundedCornerShape(50)
                            )
                            .border(
                                width = 2.2.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.18f),
                                        ElectricCyanGlow.copy(alpha = 0.22f),
                                        Color.Transparent
                                    )
                                ),
                                shape = RoundedCornerShape(50)
                            )
                            .border(
                                width = 1.4.dp,
                                brush = SelectedGlassBorderBrush,
                                shape = RoundedCornerShape(50)
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .zIndex(4f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEach { tab ->
                            val isSelected = tab == selectedTab
                            val textColor by animateColorAsState(
                                targetValue = if (isSelected) {
                                    CrispWhite
                                } else {
                                    SlateLight.copy(alpha = 0.72f)
                                },
                                animationSpec = tween(durationMillis = 180),
                                label = "tabTextColor"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .crystalGlassInteractive(
                                        isSelected = isSelected,
                                        shape = RoundedCornerShape(50),
                                        pressedScale = 1.08f,
                                        selectedScale = 1.05f,
                                        onClick = { onTabSelected(tab) }
                                    )
                                    .padding(horizontal = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    color = textColor,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    letterSpacing = 0.2.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip
                                )
                            }
                        }
                    }
                }

                // Circular frosted crystal Settings gear button.
                CrystalGlassSurface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    isSelected = isSettingsOpen,
                    elevationLevel = 0.20f,
                    enableFrost = true,
                    enableHardwareBlur = false,
                    useRootAlignment = true,
                    contentAlignment = Alignment.Center,
                    onClick = onSettingsClick,
                    pressedScale = 1.08f,
                    selectedScale = 1.07f
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.action_settings),
                            tint = if (isSettingsOpen) ElectricCyanGlow else CrispWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(1.dp))

            // Delicate specular hairline bottom edge.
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
}
