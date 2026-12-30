package com.pointerplay.music.ui.components

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.pointerplay.music.data.model.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Coordinates smooth handle-only vertical drag-and-drop reordering over a [LazyListState]
 * without interfering with normal scrolling, taps, or long-press multi-select gestures.
 */
class TrackDragDropState(
    val lazyListState: LazyListState,
    private val haptic: HapticFeedback,
    private val coroutineScope: CoroutineScope,
    private val edgeThresholdPx: Float,
    private val bottomClearancePx: Float,
    private val maxScrollStepPx: Float,
    private val hapticsEnabledProvider: () -> Boolean,
    private val onOrderCommitted: (List<Long>) -> Unit
) {
    val displayTracks = mutableStateListOf<AudioTrack>()

    var draggingTrackId by mutableStateOf<Long?>(null)
        private set

    private var initialItemOffsetPx by mutableIntStateOf(0)
    private var accumulatedDragPx by mutableFloatStateOf(0f)
    private var orderChangedDuringDrag = false

    val isDragging: Boolean get() = draggingTrackId != null

    fun syncTracks(source: List<AudioTrack>) {
        if (isDragging) return
        val sameOrder = displayTracks.size == source.size &&
            displayTracks.indices.all { displayTracks[it].id == source[it].id && displayTracks[it] == source[it] }
        if (!sameOrder) {
            displayTracks.clear()
            displayTracks.addAll(source)
        }
    }

    fun startDrag(trackId: Long) {
        val info = lazyListState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == trackId } ?: return
        draggingTrackId = trackId
        initialItemOffsetPx = info.offset
        accumulatedDragPx = 0f
        orderChangedDuringDrag = false
        if (hapticsEnabledProvider()) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    fun dragBy(deltaY: Float) {
        if (!isDragging) return
        accumulatedDragPx += deltaY
        checkAndPerformSwap()
    }

    fun endDrag() {
        if (!isDragging) return
        val changed = orderChangedDuringDrag
        val committedIds = if (changed) displayTracks.map { it.id } else emptyList()
        draggingTrackId = null
        initialItemOffsetPx = 0
        accumulatedDragPx = 0f
        orderChangedDuringDrag = false
        if (changed && committedIds.isNotEmpty()) {
            onOrderCommitted(committedIds)
        }
    }

    /**
     * Viewport-invariant translation keeping the dragged row locked to the user's finger
     * across both item swaps and edge auto-scrolling.
     */
    fun translationYFor(trackId: Long): Float {
        if (draggingTrackId != trackId) return 0f
        val currentInfo = lazyListState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == trackId } ?: return 0f
        return accumulatedDragPx - (currentInfo.offset - initialItemOffsetPx)
    }

    internal suspend fun runAutoScrollTick(): Boolean {
        val activeId = draggingTrackId ?: return false
        val currentInfo = lazyListState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == activeId } ?: return true

        val visualTop = initialItemOffsetPx + accumulatedDragPx
        val visualBottom = visualTop + currentInfo.size
        val viewportStart = lazyListState.layoutInfo.viewportStartOffset.toFloat()
        val viewportEnd = (lazyListState.layoutInfo.viewportEndOffset.toFloat() - bottomClearancePx)
            .coerceAtLeast(viewportStart + currentInfo.size)

        val scrollDelta = when {
            visualTop < viewportStart + edgeThresholdPx -> {
                val depth = ((viewportStart + edgeThresholdPx) - visualTop) / edgeThresholdPx
                -(depth.coerceIn(0.15f, 1f) * maxScrollStepPx)
            }
            visualBottom > viewportEnd - edgeThresholdPx -> {
                val depth = (visualBottom - (viewportEnd - edgeThresholdPx)) / edgeThresholdPx
                depth.coerceIn(0.15f, 1f) * maxScrollStepPx
            }
            else -> 0f
        }

        if (scrollDelta != 0f) {
            val consumed = lazyListState.scrollBy(scrollDelta)
            if (consumed != 0f) {
                checkAndPerformSwap()
            }
        }
        return true
    }

    private fun checkAndPerformSwap() {
        val activeId = draggingTrackId ?: return
        val fromIndex = displayTracks.indexOfFirst { it.id == activeId }
        if (fromIndex < 0) return

        val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
        val currentInfo = visibleItems.firstOrNull { it.key == activeId } ?: return
        val visualTop = initialItemOffsetPx + accumulatedDragPx
        val visualCenter = visualTop + currentInfo.size * 0.5f

        val targetInfo: LazyListItemInfo = visibleItems.firstOrNull { candidate ->
            candidate.key != activeId &&
                candidate.index in displayTracks.indices &&
                visualCenter in candidate.offset.toFloat()..(candidate.offset + candidate.size).toFloat()
        } ?: return

        val toIndex = targetInfo.index
        if (toIndex == fromIndex || toIndex !in displayTracks.indices) return

        val firstVisibleIndex = lazyListState.firstVisibleItemIndex
        val firstVisibleOffset = lazyListState.firstVisibleItemScrollOffset

        val moved = displayTracks.removeAt(fromIndex)
        displayTracks.add(toIndex, moved)
        orderChangedDuringDrag = true

        // Prevent LazyColumn from anchoring the viewport unexpectedly when index 0 swaps.
        if (fromIndex == firstVisibleIndex || toIndex == firstVisibleIndex || fromIndex == 0 || toIndex == 0) {
            coroutineScope.launch {
                lazyListState.scrollToItem(firstVisibleIndex, firstVisibleOffset)
            }
        }

        if (hapticsEnabledProvider()) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
}

@Composable
fun rememberTrackDragDropState(
    lazyListState: LazyListState,
    tracks: List<AudioTrack>,
    bottomClearanceDp: Float = 122f,
    onOrderCommitted: (List<Long>) -> Unit
): TrackDragDropState {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val settings = LocalGlassSettings.current
    val latestOnCommit by rememberUpdatedState(onOrderCommitted)
    val latestHapticsEnabled by rememberUpdatedState(settings.crystalTouchFeedback)

    val edgeThresholdPx = with(density) { 84.dp.toPx() }
    val bottomClearancePx = with(density) { bottomClearanceDp.dp.toPx() }
    val maxScrollStepPx = with(density) { 18.dp.toPx() }

    val state = remember(lazyListState, edgeThresholdPx, bottomClearancePx, maxScrollStepPx) {
        TrackDragDropState(
            lazyListState = lazyListState,
            haptic = haptic,
            coroutineScope = scope,
            edgeThresholdPx = edgeThresholdPx,
            bottomClearancePx = bottomClearancePx,
            maxScrollStepPx = maxScrollStepPx,
            hapticsEnabledProvider = { latestHapticsEnabled },
            onOrderCommitted = { latestOnCommit(it) }
        )
    }

    LaunchedEffect(tracks, state.isDragging) {
        if (!state.isDragging) {
            state.syncTracks(tracks)
        }
    }

    LaunchedEffect(state.draggingTrackId) {
        if (state.draggingTrackId != null) {
            while (state.draggingTrackId != null) {
                withFrameNanos { }
                state.runAutoScrollTick()
            }
        }
    }

    return state
}

fun Modifier.trackDragHandle(
    state: TrackDragDropState,
    trackId: Long,
    enabled: Boolean
): Modifier {
    if (!enabled) return this
    return this.pointerInput(state, trackId) {
        detectVerticalDragGestures(
            onDragStart = { state.startDrag(trackId) },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                state.dragBy(dragAmount)
            },
            onDragEnd = { state.endDrag() },
            onDragCancel = { state.endDrag() }
        )
    }
}
