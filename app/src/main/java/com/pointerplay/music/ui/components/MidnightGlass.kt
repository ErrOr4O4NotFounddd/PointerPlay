package com.pointerplay.music.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import android.util.LruCache
import androidx.annotation.RequiresApi
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pointerplay.music.data.model.SettingsState
import com.pointerplay.music.ui.theme.ElectricCyanGlow
import com.pointerplay.music.ui.theme.GlassBorderBottomRight
import com.pointerplay.music.ui.theme.GlassBorderMidCyan
import com.pointerplay.music.ui.theme.GlassBorderTopLeft
import com.pointerplay.music.ui.theme.GlassMidnightTint
import com.pointerplay.music.ui.theme.MidnightDeepest
import com.pointerplay.music.ui.theme.SelectedBorderBottomRight
import com.pointerplay.music.ui.theme.SelectedBorderMidCyan
import com.pointerplay.music.ui.theme.SelectedBorderTopLeft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

@Immutable
data class AmbientBackdropData(
    val cacheKey: String,
    val wallpaperBitmap: ImageBitmap,
    val lightFrostBitmap: ImageBitmap,
    val heavyFrostBitmap: ImageBitmap,
    val rootWidthPx: Int,
    val rootHeightPx: Int,
    val isCustomImage: Boolean = false
)

val LocalAmbientBackdrop = compositionLocalOf<AmbientBackdropData?> { null }
val LocalGlassSettings = compositionLocalOf { SettingsState() }

private const val MAX_BACKDROP_CACHE_BYTES = 24 * 1024 * 1024

private object BackdropMemoryCache {
    private val cache = object : LruCache<String, AmbientBackdropData>(MAX_BACKDROP_CACHE_BYTES) {
        override fun sizeOf(key: String, value: AmbientBackdropData): Int {
            val wallBytes = value.wallpaperBitmap.width * value.wallpaperBitmap.height * 4
            val lightBytes = value.lightFrostBitmap.width * value.lightFrostBitmap.height * 4
            val heavyBytes = value.heavyFrostBitmap.width * value.heavyFrostBitmap.height * 4
            return (wallBytes + lightBytes + heavyBytes).coerceAtLeast(1)
        }
    }

    fun get(key: String): AmbientBackdropData? = synchronized(this) { cache.get(key) }

    fun put(key: String, value: AmbientBackdropData) {
        synchronized(this) {
            cache.put(key, value)
        }
    }
}

val DefaultGlassBorderBrush: Brush = Brush.linearGradient(
    colors = listOf(
        GlassBorderTopLeft,
        GlassBorderMidCyan,
        GlassBorderBottomRight
    )
)

val SelectedGlassBorderBrush: Brush = Brush.linearGradient(
    colors = listOf(
        SelectedBorderTopLeft,
        SelectedBorderMidCyan,
        SelectedBorderBottomRight
    )
)

val ActiveGlassBorderBrush: Brush = SelectedGlassBorderBrush

// Shared immutable brushes, shapes, and shadows reused across scrolling rows with zero per-frame allocation.
val TransparentRowBorderBrush: Brush = Brush.linearGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.34f),
        Color.White.copy(alpha = 0.16f)
    )
)

val SelectedRowSheenBrush: Brush = Brush.linearGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.18f),
        ElectricCyanGlow.copy(alpha = 0.14f),
        Color.White.copy(alpha = 0.08f)
    )
)

val TransparentArtBorderBrush: Brush = Brush.linearGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.42f),
        Color.White.copy(alpha = 0.16f)
    )
)

val PressLiftBrush: Brush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.11f),
        ElectricCyanGlow.copy(alpha = 0.05f),
        Color.White.copy(alpha = 0.03f)
    )
)

val RowCornerShape16: Shape = RoundedCornerShape(16.dp)
val RowCornerShape18: Shape = RoundedCornerShape(18.dp)

val PureWhiteTextShadow: Shadow = Shadow(
    color = Color.Black.copy(alpha = 0.85f),
    offset = Offset(0f, 1.5f),
    blurRadius = 5f
)

val RailTextShadow: Shadow = Shadow(
    color = Color.Black.copy(alpha = 0.85f),
    offset = Offset(0f, 1.5f),
    blurRadius = 4f
)

/**
 * Draws the active wallpaper (custom photo or default Midnight mesh) with live dimming scrim
 * and readability vignette so full-screen overlays slide cleanly without underlying text bleed.
 */
@Composable
fun AmbientBackdropLayer(
    backdrop: AmbientBackdropData? = LocalAmbientBackdrop.current,
    dimIntensity: Float = LocalGlassSettings.current.backgroundDimIntensity,
    crossfade: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (backdrop == null) return
    if (crossfade) {
        Crossfade(
            targetState = backdrop,
            animationSpec = tween(durationMillis = 420),
            label = "ambientBackdropCrossfade",
            modifier = modifier
        ) { target ->
            AmbientBackdropFrame(
                backdrop = target,
                dimIntensity = dimIntensity
            )
        }
    } else {
        AmbientBackdropFrame(
            backdrop = backdrop,
            dimIntensity = dimIntensity,
            modifier = modifier
        )
    }
}

@Composable
private fun AmbientBackdropFrame(
    backdrop: AmbientBackdropData,
    dimIntensity: Float,
    modifier: Modifier = Modifier
) {
    val clampedDim = dimIntensity.coerceIn(
        SettingsState.MIN_BACKGROUND_DIM_INTENSITY,
        SettingsState.MAX_BACKGROUND_DIM_INTENSITY
    )
    Box(modifier = modifier.fillMaxSize()) {
        // Isolate static wallpaper Image onto its own GPU layer so scrolling rows never invalidate it.
        Image(
            bitmap = backdrop.wallpaperBitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { }
        )
        if (backdrop.isCustomImage) {
            // Deep Midnight Blue dim scrim so white typography & glass edges stay crisp on bright photos.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightDeepest.copy(alpha = clampedDim))
            )
            // Subtle top/bottom anchor gradient + soft vignette for tabs, A–Z rail, and Mini-Player.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to MidnightDeepest.copy(alpha = 0.24f),
                                0.22f to Color.Transparent,
                                0.72f to Color.Transparent,
                                1.0f to MidnightDeepest.copy(alpha = 0.34f)
                            )
                        )
                    )
            )
        }
    }
}

/**
 * Full-bleed atmospheric Midnight Dark Blue canvas provider with optional custom photo wallpaper,
 * bounded LruCache, smooth crossfade transitions, and live Midnight dimming scrim.
 */
@Composable
fun MidnightBackdropContainer(
    settings: SettingsState = SettingsState(),
    modifier: Modifier = Modifier,
    backdropImagePath: String? = null,
    backdropImageVersion: Long = 0L,
    customBackdropBitmap: Bitmap? = null,
    content: @Composable BoxScope.() -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightDeepest)
    ) {
        val density = LocalDensity.current
        val rootWidthPx = with(density) { maxWidth.roundToPx() }.coerceAtLeast(1)
        val rootHeightPx = with(density) { maxHeight.roundToPx() }.coerceAtLeast(1)

        val defaultCacheKey = "default|$rootWidthPx|$rootHeightPx"
        val defaultInstantFallback = remember(rootWidthPx, rootHeightPx) {
            BackdropMemoryCache.get(defaultCacheKey) ?: generateBackdropSet(
                cacheKey = defaultCacheKey,
                targetWidth = 360,
                rootWidthPx = rootWidthPx,
                rootHeightPx = rootHeightPx,
                customBitmap = null,
                isCustomImage = false
            )
        }

        val resolvedRequestKey = remember(backdropImagePath, backdropImageVersion, rootWidthPx, rootHeightPx, customBackdropBitmap) {
            when {
                customBackdropBitmap != null -> "bmp|${customBackdropBitmap.hashCode()}|$rootWidthPx|$rootHeightPx"
                !backdropImagePath.isNullOrBlank() -> {
                    val file = File(backdropImagePath)
                    if (file.exists()) {
                        "file|$backdropImagePath|$backdropImageVersion|${file.lastModified()}|$rootWidthPx|$rootHeightPx"
                    } else {
                        defaultCacheKey
                    }
                }
                else -> defaultCacheKey
            }
        }

        // Seed state from LruCache immediately so revisiting tracks switches at 60fps with zero flash.
        val initialBackdrop = remember(resolvedRequestKey) {
            BackdropMemoryCache.get(resolvedRequestKey)
        }
        var currentBackdrop by remember {
            mutableStateOf(initialBackdrop ?: defaultInstantFallback)
        }

        LaunchedEffect(resolvedRequestKey, backdropImagePath, customBackdropBitmap, rootWidthPx, rootHeightPx) {
            val cached = BackdropMemoryCache.get(resolvedRequestKey)
            if (cached != null) {
                currentBackdrop = cached
                return@LaunchedEffect
            }

            val generated = withContext(Dispatchers.IO) {
                val loadedBitmap: Bitmap? = when {
                    customBackdropBitmap != null -> customBackdropBitmap
                    !backdropImagePath.isNullOrBlank() -> decodeBackdropFile(backdropImagePath, maxWidthPx = 640)
                    else -> null
                }
                val isCustom = loadedBitmap != null
                val targetW = if (isCustom) 600 else 540
                val set = generateBackdropSet(
                    cacheKey = resolvedRequestKey,
                    targetWidth = targetW,
                    rootWidthPx = rootWidthPx,
                    rootHeightPx = rootHeightPx,
                    customBitmap = loadedBitmap,
                    isCustomImage = isCustom
                )
                if (loadedBitmap != null && loadedBitmap !== customBackdropBitmap && !loadedBitmap.isRecycled) {
                    loadedBitmap.recycle()
                }
                set
            }
            BackdropMemoryCache.put(resolvedRequestKey, generated)
            currentBackdrop = generated
        }

        // Smooth crossfade whenever active background switches between songs, global image, or default mesh.
        Crossfade(
            targetState = currentBackdrop,
            animationSpec = tween(durationMillis = 420),
            label = "ambientBackdropCrossfade"
        ) { target ->
            AmbientBackdropLayer(
                backdrop = target,
                dimIntensity = settings.backgroundDimIntensity
            )
        }

        CompositionLocalProvider(
            LocalAmbientBackdrop provides currentBackdrop,
            LocalGlassSettings provides settings
        ) {
            Box(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}

/**
 * Reusable Apple-style interactive modifier for Liquid Glass controls:
 * - Disables dull default gray Material ripple
 * - Spring magnification on press and selected states (elevated zIndex, unclipped scale)
 * - Radial luminous crystal refraction flash emanating from exact tap coordinates (~320ms)
 * - Crisp glass edge flare on tap
 * - Optional subtle haptic tick via LocalHapticFeedback
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.crystalGlassInteractive(
    enabled: Boolean = true,
    isSelected: Boolean = false,
    shape: Shape = RoundedCornerShape(16.dp),
    pressedScale: Float = 1.065f,
    selectedScale: Float = 1.0f,
    interactionSource: MutableInteractionSource? = null,
    onClickLabel: String? = null,
    role: Role? = null,
    hapticEnabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier {
    val settings = LocalGlassSettings.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()

    val targetScale = when {
        !settings.pressMagnification -> 1f
        isPressed && isSelected -> maxOf(pressedScale, selectedScale + 0.018f)
        isPressed -> pressedScale
        isSelected -> selectedScale
        else -> 1f
    }

    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "crystalGlassScale"
    )

    val flashProgress = remember { Animatable(0f) }
    var tapOffset by remember { mutableStateOf(Offset.Unspecified) }
    var clipPath by remember { mutableStateOf<Path?>(null) }

    val zElevation = when {
        isPressed -> 12f
        isSelected -> 5f
        else -> 0f
    }

    return this
        .then(if (zElevation != 0f) Modifier.zIndex(zElevation) else Modifier)
        .graphicsLayer {
            if (scale != 1f) {
                scaleX = scale
                scaleY = scale
                clip = false
            }
        }
        .pointerInput(enabled, settings.crystalTouchFeedback) {
            if (!enabled || !settings.crystalTouchFeedback) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                tapOffset = down.position
            }
        }
        .then(
            if (onLongClick != null) {
                Modifier.combinedClickable(
                    interactionSource = source,
                    indication = null,
                    enabled = enabled,
                    onClickLabel = onClickLabel,
                    role = role,
                    onLongClick = {
                        if (settings.crystalTouchFeedback && hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onLongClick()
                    },
                    onClick = {
                        if (settings.crystalTouchFeedback) {
                            if (hapticEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            scope.launch {
                                flashProgress.snapTo(0f)
                                flashProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        durationMillis = 320,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                                flashProgress.snapTo(0f)
                            }
                        }
                        onClick()
                    }
                )
            } else {
                Modifier.clickable(
                    interactionSource = source,
                    indication = null,
                    enabled = enabled,
                    onClickLabel = onClickLabel,
                    role = role,
                    onClick = {
                        if (settings.crystalTouchFeedback) {
                            if (hapticEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            scope.launch {
                                flashProgress.snapTo(0f)
                                flashProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        durationMillis = 320,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                                flashProgress.snapTo(0f)
                            }
                        }
                        onClick()
                    }
                )
            }
        )
        .drawWithContent {
            drawContent()

            val showPressLift = isPressed && settings.crystalTouchFeedback
            val progress = flashProgress.value
            val showFlash = progress > 0f && settings.crystalTouchFeedback

            if (showPressLift || showFlash) {
                val outline = shape.createOutline(size, layoutDirection, this)
                val reusablePath = clipPath ?: Path().also { clipPath = it }
                reusablePath.reset()
                when (outline) {
                    is Outline.Rectangle -> reusablePath.addRect(outline.rect)
                    is Outline.Rounded -> reusablePath.addRoundRect(outline.roundRect)
                    is Outline.Generic -> reusablePath.addPath(outline.path)
                }

                clipPath(reusablePath) {
                    if (showPressLift) {
                        drawRect(brush = PressLiftBrush)
                    }

                    if (showFlash) {
                        val inv = 1f - progress
                        val fade = inv * inv
                        val center = if (tapOffset == Offset.Unspecified) {
                            Offset(size.width * 0.5f, size.height * 0.5f)
                        } else {
                            Offset(
                                x = tapOffset.x.coerceIn(0f, size.width),
                                y = tapOffset.y.coerceIn(0f, size.height)
                            )
                        }
                        val maxRadius = hypot(size.width, size.height).coerceAtLeast(1f) * 0.96f
                        val currentRadius = maxRadius * (0.18f + 0.92f * progress)

                        drawCircle(
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.White.copy(alpha = 0.52f * fade),
                                    0.32f to ElectricCyanGlow.copy(alpha = 0.34f * fade),
                                    0.68f to Color.White.copy(alpha = 0.12f * fade),
                                    1.0f to Color.Transparent
                                ),
                                center = center,
                                radius = currentRadius
                            ),
                            radius = currentRadius,
                            center = center
                        )

                        // Delicate expanding refraction ring.
                        drawCircle(
                            color = Color.White.copy(alpha = 0.32f * fade),
                            radius = currentRadius * 0.72f,
                            center = center,
                            style = Stroke(width = 1.5.dp.toPx() * (0.6f + 0.6f * inv))
                        )
                    }
                }

                if (showFlash) {
                    val inv = 1f - progress
                    val edgeAlpha = inv * inv
                    drawOutline(
                        outline = outline,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.85f * edgeAlpha),
                                ElectricCyanGlow.copy(alpha = 0.65f * edgeAlpha),
                                Color.White.copy(alpha = 0.30f * edgeAlpha)
                            )
                        ),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }
        }
}

/**
 * Reusable Apple-style Ultra-Transparent Liquid Glass (Crystal Glassmorphism) container.
 * Dynamically reacts to [LocalGlassSettings] for live Glass Transparency and Blur Intensity.
 *
 * Compatible with API 26–35: combines a downscaled dual-level frosted backdrop interpolation
 * with hardware RenderEffect blur on API 31+ (when [enableHardwareBlur] is true).
 */
@Composable
fun CrystalGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    isSelected: Boolean = false,
    elevationLevel: Float = 0f,
    tintColor: Color = GlassMidnightTint,
    minTintAlpha: Float = 0f,
    customBorderBrush: Brush? = null,
    borderWidth: Dp? = null,
    enableFrost: Boolean = true,
    enableHardwareBlur: Boolean = true,
    useRootAlignment: Boolean = true,
    maxBlurRadiusDp: Dp = 18.dp,
    contentAlignment: Alignment = Alignment.Center,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    pressedScale: Float = 1.06f,
    selectedScale: Float = 1.0f,
    role: Role? = null,
    onClickLabel: String? = null,
    hapticEnabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val backdrop = LocalAmbientBackdrop.current
    val settings = LocalGlassSettings.current
    val density = LocalDensity.current
    val rootOffsetState = remember { mutableStateOf(Offset.Zero) }

    val transparency = settings.glassTransparency.coerceIn(0f, 1f)
    val opacityFactor = 1f - transparency
    val blurAmount = settings.blurIntensity.coerceIn(0f, 1f)
    val clampedElevation = elevationLevel.coerceIn(0f, 1f)

    // Ultra-sheer crystalline fill with reduced milky white haze so custom wallpapers shine crisply.
    // Surfaces needing stronger readability (e.g., Mini-Player) pass minTintAlpha.
    val rawMidnightAlpha = 0.05f + opacityFactor * 0.22f + clampedElevation * 0.16f
    val minAlphaFloor = if (minTintAlpha > 0f) {
        (minTintAlpha + opacityFactor * 0.12f).coerceAtMost(0.86f)
    } else {
        0.03f
    }
    val targetMidnightAlpha = rawMidnightAlpha.coerceIn(minAlphaFloor, 0.86f)
    val targetWhiteVeilAlpha = (0.02f + opacityFactor * 0.045f + if (isSelected) 0.04f else 0f)
        .coerceIn(0.015f, 0.13f)
    val targetSheenAlpha = (0.07f + if (isSelected) 0.05f else 0f + clampedElevation * 0.025f)
        .coerceIn(0.06f, 0.18f)

    val animatedMidnightTint by animateColorAsState(
        targetValue = tintColor.copy(alpha = targetMidnightAlpha),
        animationSpec = tween(durationMillis = 200),
        label = "glassMidnightTint"
    )
    val animatedWhiteVeil by animateColorAsState(
        targetValue = (if (isSelected) ElectricCyanGlow else Color.White)
            .copy(alpha = targetWhiteVeilAlpha),
        animationSpec = tween(durationMillis = 200),
        label = "glassWhiteVeil"
    )
    val animatedSheenAlpha by animateFloatAsState(
        targetValue = targetSheenAlpha,
        animationSpec = tween(durationMillis = 200),
        label = "glassSheen"
    )
    val animatedBorderWidth by animateDpAsState(
        targetValue = borderWidth ?: if (isSelected) 1.45.dp else 0.85.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glassBorderWidth"
    )

    val resolvedBorderBrush = customBorderBrush
        ?: if (isSelected) SelectedGlassBorderBrush else DefaultGlassBorderBrush

    // Snap blur radius gently to whole pixels to avoid needless RenderEffect thrashing on drags.
    val effectiveBlurRadiusPx = if (enableHardwareBlur) {
        with(density) { (maxBlurRadiusDp * blurAmount).toPx() }.roundToInt().toFloat()
    } else {
        0f
    }

    val interactiveModifier = if (onClick != null) {
        modifier.crystalGlassInteractive(
            enabled = enabled,
            isSelected = isSelected,
            shape = shape,
            pressedScale = pressedScale,
            selectedScale = selectedScale,
            onClickLabel = onClickLabel,
            role = role,
            hapticEnabled = hapticEnabled,
            onLongClick = onLongClick,
            onClick = onClick
        )
    } else if (selectedScale != 1f) {
        val targetScale = if (settings.pressMagnification && isSelected) selectedScale else 1f
        val scale by animateFloatAsState(
            targetValue = targetScale,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "glassSelectedScale"
        )
        modifier
            .zIndex(if (isSelected) 5f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                clip = false
            }
    } else {
        modifier
    }

    val positionedModifier = if (enableFrost && useRootAlignment && backdrop != null) {
        interactiveModifier.onGloballyPositioned { coords ->
            val pos = coords.positionInRoot()
            if (rootOffsetState.value != pos) {
                rootOffsetState.value = pos
            }
        }
    } else {
        interactiveModifier
    }

    Box(
        modifier = positionedModifier.clip(shape),
        propagateMinConstraints = true
    ) {
        // 1. Live refraction / frosted backdrop backing (API 26–35 compatible).
        if (enableFrost && backdrop != null) {
            val frostModifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    clip = true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && effectiveBlurRadiusPx >= 1f) {
                        renderEffect = createBlurRenderEffect(effectiveBlurRadiusPx)
                    }
                }
                .drawBehind {
                    val rootW = backdrop.rootWidthPx
                    val rootH = backdrop.rootHeightPx
                    val selfW = size.width.roundToInt().coerceAtLeast(1)
                    val selfH = size.height.roundToInt().coerceAtLeast(1)

                    fun drawAligned(bitmap: ImageBitmap, alpha: Float) {
                        if (alpha <= 0.01f) return
                        if (useRootAlignment) {
                            val offset = rootOffsetState.value
                            val dstSize = computeCropSize(
                                srcWidth = bitmap.width,
                                srcHeight = bitmap.height,
                                dstWidth = rootW,
                                dstHeight = rootH
                            )
                            val cropOriginX = (rootW - dstSize.width) / 2
                            val cropOriginY = (rootH - dstSize.height) / 2
                            drawImage(
                                image = bitmap,
                                dstOffset = IntOffset(
                                    x = cropOriginX - offset.x.roundToInt(),
                                    y = cropOriginY - offset.y.roundToInt()
                                ),
                                dstSize = dstSize,
                                alpha = alpha
                            )
                        } else {
                            val dstSize = computeCropSize(
                                srcWidth = bitmap.width,
                                srcHeight = bitmap.height,
                                dstWidth = selfW,
                                dstHeight = selfH
                            )
                            val cropOriginX = (selfW - dstSize.width) / 2
                            val cropOriginY = (selfH - dstSize.height) / 2
                            drawImage(
                                image = bitmap,
                                dstOffset = IntOffset(cropOriginX, cropOriginY),
                                dstSize = dstSize,
                                alpha = alpha
                            )
                        }
                    }

                    // Smoothly crossfade sharp wallpaper -> light frost -> heavy frost by Blur Intensity.
                    if (blurAmount <= 0.5f) {
                        val lightAlpha = (blurAmount * 2f).coerceIn(0f, 1f)
                        drawAligned(backdrop.wallpaperBitmap, 0.94f)
                        if (lightAlpha > 0.02f) {
                            drawAligned(backdrop.lightFrostBitmap, lightAlpha * 0.96f)
                        }
                    } else {
                        val heavyAlpha = ((blurAmount - 0.5f) * 2f).coerceIn(0f, 1f)
                        drawAligned(backdrop.lightFrostBitmap, 0.94f)
                        if (heavyAlpha > 0.02f) {
                            drawAligned(backdrop.heavyFrostBitmap, heavyAlpha * 0.98f)
                        }
                    }
                }
            Box(modifier = frostModifier)
        }

        // 2. Ultra-sheer tint + delicate top/diagonal crystal specular sheen.
        Box(
            modifier = Modifier
                .background(animatedMidnightTint)
                .background(animatedWhiteVeil)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = animatedSheenAlpha),
                            0.28f to Color.White.copy(alpha = animatedSheenAlpha * 0.28f),
                            0.62f to Color.Transparent,
                            1.0f to Color.White.copy(alpha = 0.025f)
                        )
                    )
                )
                .background(
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = if (isSelected) 0.14f else 0.08f),
                            0.35f to ElectricCyanGlow.copy(alpha = if (isSelected) 0.06f else 0.02f),
                            0.65f to Color.Transparent,
                            1.0f to ElectricCyanGlow.copy(alpha = if (isSelected) 0.07f else 0.025f)
                        )
                    )
                ),
            contentAlignment = contentAlignment,
            content = content
        )

        // 3. Soft inner-edge lens glow for selected items + crisp top specular rim border.
        if (animatedBorderWidth > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                width = 2.6.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.22f),
                                        ElectricCyanGlow.copy(alpha = 0.24f),
                                        Color.White.copy(alpha = 0.06f)
                                    )
                                ),
                                shape = shape
                            )
                        } else {
                            Modifier
                        }
                    )
                    .border(
                        width = animatedBorderWidth,
                        brush = resolvedBorderBrush,
                        shape = shape
                    )
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun createBlurRenderEffect(radiusPx: Float) =
    android.graphics.RenderEffect.createBlurEffect(
        radiusPx,
        radiusPx,
        Shader.TileMode.CLAMP
    ).asComposeRenderEffect()

private fun computeCropSize(
    srcWidth: Int,
    srcHeight: Int,
    dstWidth: Int,
    dstHeight: Int
): IntSize {
    if (srcWidth <= 0 || srcHeight <= 0 || dstWidth <= 0 || dstHeight <= 0) {
        return IntSize(max(1, dstWidth), max(1, dstHeight))
    }
    val scale = max(
        dstWidth.toFloat() / srcWidth.toFloat(),
        dstHeight.toFloat() / srcHeight.toFloat()
    )
    return IntSize(
        width = (srcWidth * scale).roundToInt().coerceAtLeast(1),
        height = (srcHeight * scale).roundToInt().coerceAtLeast(1)
    )
}

private fun decodeBackdropFile(path: String, maxWidthPx: Int): Bitmap? {
    return runCatching {
        val file = File(path)
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxWidthPx && bounds.outHeight / (sample * 2) >= maxWidthPx) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeFile(path, opts)
    }.getOrNull()
}

private fun generateBackdropSet(
    cacheKey: String,
    targetWidth: Int,
    rootWidthPx: Int,
    rootHeightPx: Int,
    customBitmap: Bitmap?,
    isCustomImage: Boolean
): AmbientBackdropData {
    val aspect = (rootHeightPx.toFloat() / rootWidthPx.toFloat()).coerceIn(0.4f, 3.0f)
    val wallW = targetWidth.coerceAtLeast(240)
    val wallH = (wallW * aspect).roundToInt().coerceAtLeast(240)

    val wallBitmap = if (customBitmap != null) {
        cropAndScaleBitmap(customBitmap, wallW, wallH)
    } else {
        drawMidnightMeshWallpaper(wallW, wallH)
    }

    // Light frost (for lower Blur Intensity values and API 26–30 transitions).
    val lightW = 128
    val lightH = (lightW * aspect).roundToInt().coerceAtLeast(128)
    val lightDownscaled = Bitmap.createScaledBitmap(wallBitmap, lightW, lightH, true)
    val lightFrost = boxBlurBitmap(lightDownscaled, radius = 2, passes = 2)
    if (lightFrost !== lightDownscaled) {
        lightDownscaled.recycle()
    }

    // Soft heavy frost (for higher Blur Intensity values).
    val heavyW = 92
    val heavyH = (heavyW * aspect).roundToInt().coerceAtLeast(92)
    val heavyDownscaled = Bitmap.createScaledBitmap(wallBitmap, heavyW, heavyH, true)
    val heavyFrost = boxBlurBitmap(heavyDownscaled, radius = 6, passes = 3)
    if (heavyFrost !== heavyDownscaled) {
        heavyDownscaled.recycle()
    }

    return AmbientBackdropData(
        cacheKey = cacheKey,
        wallpaperBitmap = wallBitmap.asImageBitmap(),
        lightFrostBitmap = lightFrost.asImageBitmap(),
        heavyFrostBitmap = heavyFrost.asImageBitmap(),
        rootWidthPx = rootWidthPx,
        rootHeightPx = rootHeightPx,
        isCustomImage = isCustomImage
    )
}

private fun cropAndScaleBitmap(source: Bitmap, targetW: Int, targetH: Int): Bitmap {
    val srcRatio = source.width.toFloat() / source.height.toFloat()
    val dstRatio = targetW.toFloat() / targetH.toFloat()
    val cropW: Int
    val cropH: Int
    val x: Int
    val y: Int
    if (srcRatio > dstRatio) {
        cropH = source.height
        cropW = (cropH * dstRatio).roundToInt().coerceAtMost(source.width)
        x = (source.width - cropW) / 2
        y = 0
    } else {
        cropW = source.width
        cropH = (cropW / dstRatio).roundToInt().coerceAtMost(source.height)
        x = 0
        y = (source.height - cropH) / 2
    }
    val cropped = Bitmap.createBitmap(source, x, y, cropW.coerceAtLeast(1), cropH.coerceAtLeast(1))
    val scaled = Bitmap.createScaledBitmap(cropped, targetW, targetH, true)
    if (cropped !== source && cropped !== scaled) {
        cropped.recycle()
    }
    return scaled
}

private fun drawMidnightMeshWallpaper(width: Int, height: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val w = width.toFloat()
    val h = height.toFloat()

    // Base deep midnight vertical wash (#040814 anchored).
    val basePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, w * 0.3f, h,
            intArrayOf(
                0xFF040814.toInt(),
                0xFF07112B.toInt(),
                0xFF050C20.toInt(),
                0xFF040814.toInt()
            ),
            floatArrayOf(0f, 0.34f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w, h, basePaint)

    // Luminous royal-blue pool (#1D4ED8) upper-left behind top tabs & search pill.
    drawGlowSpot(
        canvas = canvas,
        cx = w * 0.14f,
        cy = h * 0.12f,
        radius = max(w, h) * 0.54f,
        centerColor = 0xCC1D4ED8.toInt(),
        midColor = 0x660F2A5E.toInt()
    )

    // Cerulean aurora pool (#0C4A6E) upper-right for crystal ice refraction.
    drawGlowSpot(
        canvas = canvas,
        cx = w * 0.90f,
        cy = h * 0.24f,
        radius = max(w, h) * 0.48f,
        centerColor = 0xB80C4A6E.toInt(),
        midColor = 0x480F2A5E.toInt()
    )

    // Subtle bright cobalt accent orb right behind upper-mid songs list.
    drawGlowSpot(
        canvas = canvas,
        cx = w * 0.68f,
        cy = h * 0.44f,
        radius = max(w, h) * 0.38f,
        centerColor = 0x7A1D4ED8.toInt(),
        midColor = 0x3A0F2A5E.toInt()
    )

    // Deep midnight indigo wash (#0F2A5E) mid-left.
    drawGlowSpot(
        canvas = canvas,
        cx = w * 0.08f,
        cy = h * 0.60f,
        radius = max(w, h) * 0.52f,
        centerColor = 0xBF0F2A5E.toInt(),
        midColor = 0x551D4ED8.toInt()
    )

    // Luminous cerulean pool (#0C4A6E) mid-right near the A–Z glass rail.
    drawGlowSpot(
        canvas = canvas,
        cx = w * 0.94f,
        cy = h * 0.72f,
        radius = max(w, h) * 0.44f,
        centerColor = 0xA80C4A6E.toInt(),
        midColor = 0x440F2A5E.toInt()
    )

    // Lower luminous royal-blue / cerulean glow right behind the floating mini-player lens.
    drawGlowSpot(
        canvas = canvas,
        cx = w * 0.44f,
        cy = h * 0.92f,
        radius = max(w, h) * 0.48f,
        centerColor = 0xB81D4ED8.toInt(),
        midColor = 0x620C4A6E.toInt()
    )

    // Soft depth vignette to anchor edges while leaving the center luminous.
    val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        shader = RadialGradient(
            w * 0.5f, h * 0.46f, max(w, h) * 0.78f,
            intArrayOf(
                0x00000000,
                0x1A020612,
                0x6602040A
            ),
            floatArrayOf(0.50f, 0.80f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w, h, vignettePaint)

    return bitmap
}

private fun drawGlowSpot(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    centerColor: Int,
    midColor: Int
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        shader = RadialGradient(
            cx, cy, radius,
            intArrayOf(centerColor, midColor, 0x00040814),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(cx, cy, radius, paint)
}

/**
 * Fast separable box blur over small downscaled bitmaps for smooth Gaussian-like frost
 * across Android API 26–35 with zero native or third-party dependencies.
 */
private fun boxBlurBitmap(source: Bitmap, radius: Int, passes: Int): Bitmap {
    val w = source.width
    val h = source.height
    val pixels = IntArray(w * h)
    val scratch = IntArray(w * h)
    source.getPixels(pixels, 0, w, 0, 0, w, h)

    repeat(passes) {
        horizontalBoxBlur(pixels, scratch, w, h, radius)
        verticalBoxBlur(scratch, pixels, w, h, radius)
    }

    val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    output.setPixels(pixels, 0, w, 0, 0, w, h)
    return output
}

private fun horizontalBoxBlur(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
    val window = radius * 2 + 1
    for (y in 0 until h) {
        val rowOffset = y * w
        var rSum = 0
        var gSum = 0
        var bSum = 0
        var aSum = 0

        for (i in -radius..radius) {
            val px = src[rowOffset + i.coerceIn(0, w - 1)]
            aSum += (px ushr 24) and 0xFF
            rSum += (px ushr 16) and 0xFF
            gSum += (px ushr 8) and 0xFF
            bSum += px and 0xFF
        }

        for (x in 0 until w) {
            dst[rowOffset + x] =
                ((aSum / window) shl 24) or
                    ((rSum / window) shl 16) or
                    ((gSum / window) shl 8) or
                    (bSum / window)

            val outX = (x - radius).coerceIn(0, w - 1)
            val inX = (x + radius + 1).coerceIn(0, w - 1)
            val outPx = src[rowOffset + outX]
            val inPx = src[rowOffset + inX]
            aSum += ((inPx ushr 24) and 0xFF) - ((outPx ushr 24) and 0xFF)
            rSum += ((inPx ushr 16) and 0xFF) - ((outPx ushr 16) and 0xFF)
            gSum += ((inPx ushr 8) and 0xFF) - ((outPx ushr 8) and 0xFF)
            bSum += (inPx and 0xFF) - (outPx and 0xFF)
        }
    }
}

private fun verticalBoxBlur(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
    val window = radius * 2 + 1
    for (x in 0 until w) {
        var rSum = 0
        var gSum = 0
        var bSum = 0
        var aSum = 0

        for (i in -radius..radius) {
            val px = src[i.coerceIn(0, h - 1) * w + x]
            aSum += (px ushr 24) and 0xFF
            rSum += (px ushr 16) and 0xFF
            gSum += (px ushr 8) and 0xFF
            bSum += px and 0xFF
        }

        for (y in 0 until h) {
            dst[y * w + x] =
                ((aSum / window) shl 24) or
                    ((rSum / window) shl 16) or
                    ((gSum / window) shl 8) or
                    (bSum / window)

            val outY = (y - radius).coerceIn(0, h - 1)
            val inY = (y + radius + 1).coerceIn(0, h - 1)
            val outPx = src[outY * w + x]
            val inPx = src[inY * w + x]
            aSum += ((inPx ushr 24) and 0xFF) - ((outPx ushr 24) and 0xFF)
            rSum += ((inPx ushr 16) and 0xFF) - ((outPx ushr 16) and 0xFF)
            gSum += ((inPx ushr 8) and 0xFF) - ((outPx ushr 8) and 0xFF)
            bSum += (inPx and 0xFF) - (outPx and 0xFF)
        }
    }
}
