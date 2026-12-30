package com.pointerplay.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pointerplay.music.R
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.IceBlue
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.SlateLight

@Composable
fun PermissionScreen(
    hasRequestedOnce: Boolean,
    isPermanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        CrystalGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            isSelected = true,
            elevationLevel = 0.16f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = true,
            maxBlurRadiusDp = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    ElectricCyanGlow.copy(alpha = 0.34f),
                                    Color.White.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .border(
                            width = 1.35.dp,
                            brush = SelectedGlassBorderBrush,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = ElectricCyanGlow,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = stringResource(R.string.permission_title),
                    color = CrispWhite,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                val descriptionRes = when {
                    isPermanentlyDenied -> R.string.permission_permanently_denied
                    hasRequestedOnce -> R.string.permission_rationale_denied
                    else -> R.string.permission_description
                }

                Text(
                    text = stringResource(descriptionRes),
                    color = SlateLight.copy(alpha = 0.88f),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(26.dp))

                if (isPermanentlyDenied) {
                    CrystalPrimaryButton(
                        label = stringResource(R.string.action_open_settings),
                        leadingIcon = Icons.Rounded.Settings,
                        onClick = onOpenSettings
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    CrystalSecondaryButton(
                        label = stringResource(R.string.action_try_again),
                        onClick = onRequestPermission
                    )
                } else {
                    CrystalPrimaryButton(
                        label = stringResource(
                            if (hasRequestedOnce) {
                                R.string.action_try_again
                            } else {
                                R.string.action_grant_permission
                            }
                        ),
                        onClick = onRequestPermission
                    )

                    if (hasRequestedOnce) {
                        Spacer(modifier = Modifier.height(10.dp))
                        CrystalSecondaryButton(
                            label = stringResource(R.string.action_open_settings),
                            onClick = onOpenSettings
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CrystalPrimaryButton(
    label: String,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .crystalGlassInteractive(
                shape = RoundedCornerShape(16.dp),
                pressedScale = 1.045f,
                onClick = onClick
            )
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(listOf(ElectricCyanGlow, ElectricCyan, IceBlue)))
            .border(
                width = 1.1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.78f),
                        Color.White.copy(alpha = 0.25f)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MidnightDeepest,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = label,
                color = MidnightDeepest,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CrystalSecondaryButton(
    label: String,
    onClick: () -> Unit
) {
    CrystalGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp),
        shape = RoundedCornerShape(16.dp),
        elevationLevel = 0.12f,
        enableFrost = false,
        contentAlignment = Alignment.Center,
        onClick = onClick,
        pressedScale = 1.04f
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = CrispWhite,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
