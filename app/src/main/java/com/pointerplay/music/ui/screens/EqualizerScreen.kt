package com.pointerplay.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pointerplay.music.R
import com.pointerplay.music.data.model.EqualizerBandState
import com.pointerplay.music.data.model.EqualizerUiState
import com.pointerplay.music.service.AudioEffectsBus
import com.pointerplay.music.ui.components.CrystalGlassSurface
import com.pointerplay.music.ui.components.DefaultGlassBorderBrush
import com.pointerplay.music.ui.components.PureWhiteTextShadow
import com.pointerplay.music.ui.theme.CrispWhite
import com.pointerplay.music.ui.theme.ElectricCyan
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.SlateLight
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val eqState by AudioEffectsBus.state.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val controlsAlpha = if (eqState.isEnabled) 1f else 0.46f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MidnightDeepest.copy(alpha = 0.20f),
                        MidnightDeepest.copy(alpha = 0.34f),
                        MidnightDeepest.copy(alpha = 0.56f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top bar: Back circle | EQUALIZER title | Reset pill | Master ON/OFF switch.
            CrystalGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RectangleShape,
                elevationLevel = 0.14f,
                borderWidth = 0.dp,
                enableFrost = true,
                enableHardwareBlur = true,
                useRootAlignment = true,
                maxBlurRadiusDp = 24.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CrystalGlassSurface(
                            modifier = Modifier.size(40.dp),
                            shape = CircleShape,
                            elevationLevel = 0.18f,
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

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "EQUALIZER",
                                style = TextStyle(
                                    color = Color.White,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.0.sp,
                                    shadow = PureWhiteTextShadow
                                )
                            )
                            Text(
                                text = eqState.compactStatusBadge,
                                style = TextStyle(
                                    color = if (eqState.isEnabled) {
                                        ElectricCyanGlow
                                    } else {
                                        SlateLight.copy(alpha = 0.78f)
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    shadow = PureWhiteTextShadow
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        CrystalGlassSurface(
                            shape = RoundedCornerShape(50),
                            elevationLevel = 0.10f,
                            enableFrost = false,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                AudioEffectsBus.reset()
                            },
                            pressedScale = 1.06f
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = "Reset equalizer",
                                    tint = CrispWhite,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Reset",
                                    color = CrispWhite,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Switch(
                            checked = eqState.isEnabled,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                AudioEffectsBus.setEnabled(enabled)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ElectricCyan.copy(alpha = 0.75f),
                                checkedBorderColor = ElectricCyanGlow,
                                uncheckedThumbColor = SlateLight,
                                uncheckedTrackColor = Color.White.copy(alpha = 0.10f),
                                uncheckedBorderColor = Color.White.copy(alpha = 0.30f)
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.75.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.08f),
                                        Color.White.copy(alpha = 0.34f),
                                        ElectricCyanGlow.copy(alpha = 0.32f),
                                        Color.White.copy(alpha = 0.08f)
                                    )
                                )
                            )
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 14.dp, bottom = navBarBottom + 26.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Status hint if effects aren't attached to an active playback session yet.
                if (!eqState.isAvailable) {
                    Text(
                        text = "Hardware equalizer is unavailable on this device.",
                        color = SlateLight.copy(alpha = 0.80f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                } else if (!eqState.isSessionAttached) {
                    Text(
                        text = "Saved changes apply automatically when playback starts.",
                        style = TextStyle(
                            color = SlateLight.copy(alpha = 0.78f),
                            fontSize = 11.5.sp,
                            shadow = PureWhiteTextShadow
                        ),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }

                // Preset Chips LazyRow.
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(controlsAlpha),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = EqualizerUiState.ALL_PRESET_NAMES,
                        key = { it }
                    ) { presetName ->
                        val isSelected = eqState.selectedPresetName == presetName
                        CrystalGlassSurface(
                            shape = RoundedCornerShape(50),
                            isSelected = isSelected && eqState.isEnabled,
                            elevationLevel = if (isSelected) 0.22f else 0.06f,
                            enableFrost = false,
                            enabled = eqState.isEnabled,
                            onClick = {
                                if (presetName != EqualizerUiState.PRESET_CUSTOM) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    AudioEffectsBus.selectPreset(presetName)
                                }
                            },
                            pressedScale = 1.07f,
                            selectedScale = 1.04f
                        ) {
                            Text(
                                text = presetName,
                                style = TextStyle(
                                    color = if (isSelected) Color.White else SlateLight.copy(alpha = 0.86f),
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    shadow = PureWhiteTextShadow
                                ),
                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Multi-Band Vertical Glass Sliders Card.
                CrystalGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .alpha(controlsAlpha),
                    shape = RoundedCornerShape(24.dp),
                    isSelected = eqState.isEnabled,
                    elevationLevel = 0.12f,
                    tintColor = Color(0xFF060E22),
                    minTintAlpha = 0.24f,
                    enableFrost = true,
                    enableHardwareBlur = true,
                    useRootAlignment = true,
                    maxBlurRadiusDp = 22.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Equalizer,
                                    contentDescription = null,
                                    tint = ElectricCyanGlow,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${eqState.bands.size}-BAND FREQUENCY EQ",
                                    style = TextStyle(
                                        color = ElectricCyanGlow,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.0.sp,
                                        shadow = PureWhiteTextShadow
                                    )
                                )
                            }
                            Text(
                                text = "${EqualizerUiState.formatDecibels(eqState.minLevelMb)} / ${EqualizerUiState.formatDecibels(eqState.maxLevelMb)}",
                                style = TextStyle(
                                    color = SlateLight.copy(alpha = 0.72f),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    shadow = PureWhiteTextShadow
                                )
                            )
                        }

                        // Vertical bands row with subtle shared 0 dB horizontal reference line behind tracks.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(256.dp)
                        ) {
                            // Subtle horizontal 0 dB reference line aligned with slider tracks center.
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 28.dp, bottom = 30.dp)
                                    .fillMaxHeight()
                            ) {
                                val midY = size.height / 2f
                                drawLine(
                                    color = Color.White.copy(alpha = 0.24f),
                                    start = Offset(4.dp.toPx(), midY),
                                    end = Offset(size.width - 4.dp.toPx(), midY),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                eqState.bands.forEach { band ->
                                    VerticalEqBandSlider(
                                        band = band,
                                        enabled = eqState.isEnabled,
                                        onLevelChanged = { nextLevelMb ->
                                            AudioEffectsBus.setBandLevel(band.index, nextLevelMb)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                            }
                        }
                    }
                }

                // Bass Boost & 3D Surround (Virtualizer) Card.
                CrystalGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .alpha(controlsAlpha),
                    shape = RoundedCornerShape(24.dp),
                    elevationLevel = 0.10f,
                    tintColor = Color(0xFF060E22),
                    minTintAlpha = 0.20f,
                    enableFrost = true,
                    enableHardwareBlur = true,
                    useRootAlignment = true,
                    maxBlurRadiusDp = 20.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "ENHANCEMENTS",
                            style = TextStyle(
                                color = ElectricCyanGlow,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.0.sp,
                                shadow = PureWhiteTextShadow
                            )
                        )

                        SlimEffectSliderRow(
                            icon = Icons.Rounded.GraphicEq,
                            title = "Bass Boost",
                            supported = eqState.isBassBoostSupported,
                            enabled = eqState.isEnabled && eqState.isBassBoostSupported,
                            strength = eqState.bassBoostStrength,
                            onStrengthChanged = { AudioEffectsBus.setBassBoostStrength(it) }
                        )

                        SlimEffectSliderRow(
                            icon = Icons.Rounded.SurroundSound,
                            title = "3D Surround / Virtualizer",
                            supported = eqState.isVirtualizerSupported,
                            enabled = eqState.isEnabled && eqState.isVirtualizerSupported,
                            strength = eqState.virtualizerStrength,
                            onStrengthChanged = { AudioEffectsBus.setVirtualizerStrength(it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalEqBandSlider(
    band: EqualizerBandState,
    enabled: Boolean,
    onLevelChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val enabledState by rememberUpdatedState(enabled)
    val minState by rememberUpdatedState(band.minLevelMb)
    val maxState by rememberUpdatedState(band.maxLevelMb)
    val onLevelState by rememberUpdatedState(onLevelChanged)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = EqualizerUiState.formatDecibels(band.levelMb),
            style = TextStyle(
                color = if (band.levelMb != 0 && enabled) ElectricCyanGlow else Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                shadow = PureWhiteTextShadow
            ),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.height(20.dp)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                // NEVER key pointerInput on band.levelMb so active drags stay 1:1 smooth.
                .pointerInput(band.index, band.minLevelMb, band.maxLevelMb) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!enabledState) return@awaitEachGesture

                        val padPx = 10.dp.toPx()
                        val usableH = (size.height - padPx * 2f).coerceAtLeast(1f)

                        fun mapYToMb(y: Float): Int {
                            val frac = 1f - ((y - padPx) / usableH).coerceIn(0f, 1f)
                            val span = (maxState - minState).coerceAtLeast(1)
                            return (minState + frac * span).roundToInt().coerceIn(minState, maxState)
                        }

                        onLevelState(mapYToMb(down.position.y))
                        drag(down.id) { change ->
                            change.consume()
                            onLevelState(mapYToMb(change.position.y))
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val padY = 10.dp.toPx()
                val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                val trackW = 4.dp.toPx()
                val zeroY = padY + usableH * 0.5f

                val frac = band.normalizedFraction
                val thumbY = padY + (1f - frac) * usableH

                // Slim recessed glass track.
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.16f),
                    topLeft = Offset(centerX - trackW / 2f, padY),
                    size = Size(trackW, usableH),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )

                // Glowing cyan fill expanding from the 0 dB center line.
                val fillTop = minOf(zeroY, thumbY)
                val fillBottom = maxOf(zeroY, thumbY)
                if (fillBottom - fillTop > 1f) {
                    drawLine(
                        color = ElectricCyanGlow.copy(alpha = 0.34f),
                        start = Offset(centerX, fillTop),
                        end = Offset(centerX, fillBottom),
                        strokeWidth = 9.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        brush = Brush.verticalGradient(listOf(ElectricCyanGlow, ElectricCyan, ElectricCyanGlow)),
                        start = Offset(centerX, fillTop),
                        end = Offset(centerX, fillBottom),
                        strokeWidth = trackW,
                        cap = StrokeCap.Round
                    )
                }

                // Subtle 0 dB center tick.
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f),
                    radius = 2.5.dp.toPx(),
                    center = Offset(centerX, zeroY)
                )

                // Compact 16dp glowing circular thumb.
                val thumbR = 8.dp.toPx()
                drawCircle(
                    color = ElectricCyanGlow.copy(alpha = 0.34f),
                    radius = thumbR + 3.dp.toPx(),
                    center = Offset(centerX, thumbY)
                )
                drawCircle(
                    color = ElectricCyanGlow,
                    radius = thumbR,
                    center = Offset(centerX, thumbY)
                )
                drawCircle(
                    color = Color.White,
                    radius = thumbR - 3.dp.toPx(),
                    center = Offset(centerX, thumbY)
                )
            }
        }

        Text(
            text = band.freqLabel,
            style = TextStyle(
                color = SlateLight.copy(alpha = 0.90f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                shadow = PureWhiteTextShadow
            ),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.height(20.dp)
        )
    }
}

@Composable
private fun SlimEffectSliderRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    supported: Boolean,
    enabled: Boolean,
    strength: Int,
    onStrengthChanged: (Int) -> Unit
) {
    val pct = ((strength.coerceIn(0, EqualizerUiState.MAX_EFFECT_STRENGTH) / 10f)).roundToInt()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (supported && enabled) ElectricCyanGlow else SlateLight.copy(alpha = 0.60f),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        shadow = PureWhiteTextShadow
                    )
                )
            }

            if (supported) {
                Text(
                    text = "$pct%",
                    style = TextStyle(
                        color = if (strength > 0 && enabled) ElectricCyanGlow else SlateLight.copy(alpha = 0.85f),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = PureWhiteTextShadow
                    )
                )
            }
        }

        if (!supported) {
            Text(
                text = "Not supported on this device",
                style = TextStyle(
                    color = SlateLight.copy(alpha = 0.72f),
                    fontSize = 11.5.sp,
                    shadow = PureWhiteTextShadow
                ),
                modifier = Modifier.padding(start = 26.dp)
            )
        } else {
            SlimCyanHorizontalSlider(
                fraction = (strength.toFloat() / EqualizerUiState.MAX_EFFECT_STRENGTH.toFloat()).coerceIn(0f, 1f),
                enabled = enabled,
                sliderKey = title,
                onFractionChanged = { frac ->
                    onStrengthChanged((frac * EqualizerUiState.MAX_EFFECT_STRENGTH).roundToInt())
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
            )
        }
    }
}

@Composable
fun SlimCyanHorizontalSlider(
    fraction: Float,
    enabled: Boolean,
    sliderKey: Any,
    onFractionChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val enabledState by rememberUpdatedState(enabled)
    val onFractionState by rememberUpdatedState(onFractionChanged)

    Box(
        modifier = modifier
            .pointerInput(sliderKey) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!enabledState) return@awaitEachGesture

                    val padX = 10.dp.toPx()
                    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                    fun mapX(x: Float): Float = ((x - padX) / usableW).coerceIn(0f, 1f)

                    onFractionState(mapX(down.position.x))
                    drag(down.id) { change ->
                        change.consume()
                        onFractionState(mapX(change.position.x))
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerY = size.height / 2f
            val padX = 10.dp.toPx()
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val trackH = 4.dp.toPx()
            val clamped = fraction.coerceIn(0f, 1f)
            val thumbX = padX + clamped * usableW

            drawRoundRect(
                color = Color.White.copy(alpha = 0.16f),
                topLeft = Offset(padX, centerY - trackH / 2f),
                size = Size(usableW, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )

            if (thumbX > padX + 1f) {
                drawLine(
                    color = ElectricCyanGlow.copy(alpha = 0.30f),
                    start = Offset(padX, centerY),
                    end = Offset(thumbX, centerY),
                    strokeWidth = 8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    brush = Brush.horizontalGradient(listOf(ElectricCyan, ElectricCyanGlow)),
                    start = Offset(padX, centerY),
                    end = Offset(thumbX, centerY),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round
                )
            }

            val thumbR = 7.5.dp.toPx()
            drawCircle(
                color = ElectricCyanGlow.copy(alpha = 0.32f),
                radius = thumbR + 2.5.dp.toPx(),
                center = Offset(thumbX, centerY)
            )
            drawCircle(
                color = if (enabled) ElectricCyanGlow else SlateLight,
                radius = thumbR,
                center = Offset(thumbX, centerY)
            )
            drawCircle(
                color = Color.White,
                radius = thumbR - 2.6.dp.toPx(),
                center = Offset(thumbX, centerY)
            )
        }
    }
}
