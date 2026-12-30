package com.pointerplay.music.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex

val FastScrollSymbols: List<String> = listOf("△") + ('A'..'Z').map { it.toString() }

private val RailLetterStyle = TextStyle(
    color = Color.White,
    fontSize = 8.5.sp,
    fontWeight = FontWeight.SemiBold,
    lineHeight = 9.5.sp,
    textAlign = TextAlign.Center,
    shadow = RailTextShadow
)

private val RailLetterActiveStyle = TextStyle(
    color = Color.White,
    fontSize = 11.sp,
    fontWeight = FontWeight.Bold,
    lineHeight = 11.sp,
    textAlign = TextAlign.Center,
    shadow = RailTextShadow
)

private val RailTopTriangleStyle = TextStyle(
    color = Color.White,
    fontSize = 9.sp,
    fontWeight = FontWeight.Bold,
    lineHeight = 10.sp,
    textAlign = TextAlign.Center,
    shadow = RailTextShadow
)

/**
 * 100% transparent right-side A–Z fast-scroll rail with pure white letters and crisp dark drop shadow.
 * No frosted background, border, blur, or root-coordinate tracking during scroll.
 */
@Composable
fun FastScrollRail(
    onSymbolSelected: (String) -> Unit,
    onActiveSymbolChanged: (String?, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = LocalGlassSettings.current
    val haptic = LocalHapticFeedback.current
    var railHeightPx by remember { mutableIntStateOf(1) }
    var activeSymbol by remember { mutableStateOf<String?>(null) }
    var activeY by remember { mutableFloatStateOf(0f) }

    fun symbolForY(y: Float): Pair<String, Float> {
        val clampedY = y.coerceIn(0f, railHeightPx.toFloat())
        val ratio = (clampedY / railHeightPx.toFloat()).coerceIn(0f, 0.9999f)
        val index = (ratio * FastScrollSymbols.size).toInt().coerceIn(0, FastScrollSymbols.lastIndex)
        return FastScrollSymbols[index] to ratio
    }

    Box(
        modifier = modifier
            .width(24.dp)
            .fillMaxHeight()
            .zIndex(if (activeSymbol != null) 14f else 4f)
            .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
            .pointerInput(settings.crystalTouchFeedback) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val (firstSymbol, firstRatio) = symbolForY(down.position.y)
                    var lastSymbol = firstSymbol
                    activeSymbol = firstSymbol
                    activeY = firstRatio
                    if (settings.crystalTouchFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onActiveSymbolChanged(firstSymbol, firstRatio)
                    onSymbolSelected(firstSymbol)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        change.consume()
                        val (nextSymbol, nextRatio) = symbolForY(change.position.y)
                        activeY = nextRatio
                        if (nextSymbol != lastSymbol) {
                            lastSymbol = nextSymbol
                            activeSymbol = nextSymbol
                            if (settings.crystalTouchFeedback) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSymbolSelected(nextSymbol)
                        }
                        onActiveSymbolChanged(activeSymbol, activeY)
                    }

                    activeSymbol = null
                    onActiveSymbolChanged(null, activeY)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            FastScrollSymbols.forEach { symbol ->
                val isActive = symbol == activeSymbol
                Text(
                    text = symbol,
                    style = when {
                        isActive -> RailLetterActiveStyle
                        symbol == "△" -> RailTopTriangleStyle
                        else -> RailLetterStyle
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun FastScrollLetterBubble(
    symbol: String?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = symbol != null,
        enter = fadeIn() + scaleIn(
            initialScale = 0.72f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ),
        exit = fadeOut() + scaleOut(targetScale = 0.76f),
        modifier = modifier
    ) {
        CrystalGlassSurface(
            modifier = Modifier.size(66.dp),
            shape = CircleShape,
            isSelected = true,
            elevationLevel = 0.36f,
            enableFrost = true,
            enableHardwareBlur = true,
            useRootAlignment = true,
            maxBlurRadiusDp = 22.dp,
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = symbol.orEmpty(),
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        shadow = PureWhiteTextShadow
                    )
                )
            }
        }
    }
}
