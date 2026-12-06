package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ClipboardEntity
import com.example.data.local.PinnedClipboardPlacement
import com.example.ui.AppStrings.pick
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
internal fun PinnedClipboardBoard(
    pinned: List<ClipboardEntity>,
    isAr: Boolean,
    onPin: (ClipboardEntity) -> Unit,
    onCopy: (ClipboardEntity) -> Unit,
    onDelete: (ClipboardEntity) -> Unit,
    onSavePlacements: (List<PinnedClipboardPlacement>) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val densityScale = density.density
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scrollState = rememberScrollState()
    val measuredSizes = remember { mutableStateMapOf<Long, IntSize>() }
    val initialLayoutSubmitted = remember { mutableSetOf<Long>() }
    val viewportHeight = 360.dp
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragStartX by remember { mutableStateOf(0f) }
    var dragStartY by remember { mutableStateOf(0f) }
    var dragDeltaX by remember { mutableStateOf(0f) }
    var dragDeltaY by remember { mutableStateOf(0f) }
    var dragScrollAdjustment by remember { mutableStateOf(0f) }
    var pointerStartViewportY by remember { mutableStateOf(0f) }
    var scrollAtDragStart by remember { mutableStateOf(0f) }
    var committedPreview by remember { mutableStateOf<Map<Long, PinnedCardRect>?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .height(viewportHeight)
            .clipToBounds()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.24f), RoundedCornerShape(18.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        val boardWidth = maxWidth.value
        val defaultWidth = min(230f, max(124f, (boardWidth - 24f) / 2f))
            .coerceAtMost(max(120f, boardWidth - 16f))
        val measuredHeights = pinned.mapNotNull { clip ->
            measuredSizes[clip.id]?.let { clip.id to (it.height / densityScale) }
        }.toMap()
        val restaggerSavedLayout = shouldRestaggerSavedLayout(pinned, defaultWidth)
        val baseRects = buildPinnedBoardLayout(pinned, boardWidth, defaultWidth, measuredHeights, restaggerSavedLayout)
        val livePreview = draggingId?.let { id ->
            previewPinnedDrop(
                cards = baseRects,
                movingId = id,
                targetX = dragStartX + dragDeltaX,
                targetY = dragStartY + dragDeltaY + dragScrollAdjustment,
                boardWidth = boardWidth
            )
        }
        val displayRects = livePreview ?: committedPreview?.let { committed ->
            baseRects.map { committed[it.id] ?: it }
        } ?: baseRects
        val displayById = displayRects.associateBy { it.id }
        val contentHeight = max(
            viewportHeight.value,
            (displayRects.maxOfOrNull { it.y + it.height } ?: viewportHeight.value) + 16f
        ).dp

        LaunchedEffect(pinned, measuredSizes.size, boardWidth, draggingId, restaggerSavedLayout) {
            if (draggingId != null) return@LaunchedEffect
            val needsInitialPlacement = if (restaggerSavedLayout) pinned else pinned.filter { it.pinXdp < 0f || it.pinYdp < 0f }
            if (needsInitialPlacement.isEmpty() || needsInitialPlacement.any { measuredSizes[it.id] == null }) return@LaunchedEffect
            val pending = needsInitialPlacement.filterNot { it.id in initialLayoutSubmitted }
            if (pending.isNotEmpty()) {
                pending.forEach { initialLayoutSubmitted += it.id }
                onSavePlacements(pending.mapNotNull { clip ->
                    baseRects.firstOrNull { it.id == clip.id }?.let { rect ->
                        PinnedClipboardPlacement(
                            id = clip.id,
                            xDp = rect.x,
                            yDp = rect.y,
                            widthDp = rect.width,
                            order = clip.pinOrder
                        )
                    }
                })
            }
        }

        LaunchedEffect(pinned, committedPreview) {
            val committed = committedPreview ?: return@LaunchedEffect
            val saved = pinned.all { clip ->
                val rect = committed[clip.id]
                rect != null && clip.pinXdp >= 0f &&
                    abs(clip.pinXdp - rect.x) < 0.6f &&
                    abs(clip.pinYdp - rect.y) < 0.6f &&
                    abs(clip.pinWidthDp - rect.width) < 0.6f
            }
            if (saved) committedPreview = null
        }

        Box(modifier = Modifier.fillMaxHeight().verticalScroll(scrollState)) {
            Box(modifier = Modifier.fillMaxWidth().height(contentHeight)) {
                draggingId?.let { id ->
                    displayById[id]?.let { rect ->
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        with(density) { (rect.x - 3f).dp.roundToPx() },
                                        with(density) { (rect.y - 3f).dp.roundToPx() }
                                    )
                                }
                                .size((rect.width + 6f).dp, (rect.height + 6f).dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                        )
                    }
                }
                val renderOrder = pinned.sortedBy { if (it.id == draggingId) Long.MAX_VALUE else it.pinOrder }
                renderOrder.forEach { clip ->
                    val rect = displayById[clip.id] ?: return@forEach
                    PinnedClipCard(
                        clip = clip,
                        isAr = isAr,
                        dragging = draggingId == clip.id,
                        onPin = { onPin(clip) },
                        onCopy = { onCopy(clip) },
                        onDelete = { onDelete(clip) },
                        onDragStart = { touchOffset ->
                            draggingId = clip.id
                            dragStartX = rect.x
                            dragStartY = rect.y
                            dragDeltaX = 0f
                            dragDeltaY = 0f
                            dragScrollAdjustment = 0f
                            scrollAtDragStart = scrollState.value / densityScale
                            pointerStartViewportY = rect.y + touchOffset.y / densityScale - scrollAtDragStart
                            committedPreview = null
                        },
                        onDrag = { amount ->
                            if (draggingId == clip.id) {
                                dragDeltaX += (if (isRtl) -amount.x else amount.x) / densityScale
                                dragDeltaY += amount.y / densityScale
                                val pointerY = pointerStartViewportY + dragDeltaY -
                                    (scrollState.value / densityScale - scrollAtDragStart)
                                val edgeBand = 48f
                                val scrollRequest = when {
                                    pointerY < edgeBand -> -min(20f, (edgeBand - pointerY) * 0.35f)
                                    pointerY > viewportHeight.value - edgeBand ->
                                        min(20f, (pointerY - (viewportHeight.value - edgeBand)) * 0.35f)
                                    else -> 0f
                                }
                                if (scrollRequest != 0f) {
                                    val consumedPx = scrollState.dispatchRawDelta(scrollRequest * densityScale)
                                    dragScrollAdjustment += consumedPx / densityScale
                                }
                            }
                        },
                        onDragEnd = {
                            if (draggingId == clip.id) {
                                val finalRects = previewPinnedDrop(
                                    cards = baseRects,
                                    movingId = clip.id,
                                    targetX = dragStartX + dragDeltaX,
                                    targetY = dragStartY + dragDeltaY + dragScrollAdjustment,
                                    boardWidth = boardWidth
                                )
                                val finalById = finalRects.associateBy { it.id }
                                committedPreview = finalById
                                draggingId = null
                                val orderById = finalRects.sortedWith(compareBy<PinnedCardRect> { it.y }.thenBy { it.x })
                                    .mapIndexed { index, cardRect -> cardRect.id to index.toLong() }.toMap()
                                onSavePlacements(finalRects.map { cardRect ->
                                    PinnedClipboardPlacement(
                                        id = cardRect.id,
                                        xDp = cardRect.x,
                                        yDp = cardRect.y,
                                        widthDp = cardRect.width,
                                        order = orderById[cardRect.id] ?: 0L
                                    )
                                })
                            }
                        },
                        onDragCancel = {
                            if (draggingId == clip.id) {
                                draggingId = null
                                dragScrollAdjustment = 0f
                            }
                        },
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    with(density) { rect.x.dp.roundToPx() },
                                    with(density) { rect.y.dp.roundToPx() }
                                )
                            }
                            .width(rect.width.dp)
                            .onSizeChanged { size ->
                                if (measuredSizes[clip.id] != size) measuredSizes[clip.id] = size
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun PinnedClipCard(
    clip: ClipboardEntity,
    isAr: Boolean,
    dragging: Boolean,
    onPin: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (dragging) 2.dp else 1.dp,
            if (dragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .graphicsLayer {
                alpha = if (dragging) 0.93f else 1f
                scaleX = if (dragging) 1.025f else 1f
                scaleY = if (dragging) 1.025f else 1f
                shadowElevation = if (dragging) 20.dp.toPx() else 0f
            }
            .pointerInput(clip.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { currentOnDragStart(it) },
                    onDrag = { change, amount ->
                        change.consume()
                        currentOnDrag(amount)
                    },
                    onDragEnd = { currentOnDragEnd() },
                    onDragCancel = { currentOnDragCancel() }
                )
            }
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                pick(isAr, "مثبت • اضغط مطولاً للتحريك", "Pinned • long-press to move"),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = clip.text,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
                textAlign = TextAlign.Start,
                modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = onPin, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.PushPin, contentDescription = pick(isAr, "إلغاء التثبيت", "Unpin"), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onCopy, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = pick(isAr, "نسخ", "Copy"), modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = pick(isAr, "حذف", "Delete"), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

private fun buildPinnedBoardLayout(
    pinned: List<ClipboardEntity>,
    boardWidth: Float,
    defaultWidth: Float,
    measuredHeights: Map<Long, Float>,
    restaggerSavedLayout: Boolean
): List<PinnedCardRect> {
    fun widthFor(clip: ClipboardEntity) =
        (clip.pinWidthDp.takeIf { it > 0f } ?: defaultWidth).coerceAtMost(max(120f, boardWidth - 16f))

    val sorted = pinned.sortedWith(compareBy<ClipboardEntity> { it.pinOrder }.thenByDescending { it.timestamp })
    val result = mutableListOf<PinnedCardRect>()
    val laneBottoms = mutableListOf(8f, 8f)
    val saved = if (restaggerSavedLayout) emptyList() else sorted.filter { it.pinXdp >= 0f && it.pinYdp >= 0f }

    saved.forEach { clip ->
        val width = widthFor(clip)
        val height = measuredHeights[clip.id] ?: estimatePinnedCardHeight(clip.text, width)
        val x = clip.pinXdp.coerceIn(0f, max(0f, boardWidth - width))
        result += PinnedCardRect(clip.id, x, clip.pinYdp, width, height)
        val lane = if (x + width / 2f < boardWidth / 2f) 0 else 1
        laneBottoms[lane] = max(laneBottoms[lane], clip.pinYdp + height + 8f)
    }

    val unplaced = if (restaggerSavedLayout) sorted else sorted.filter { it.pinXdp < 0f || it.pinYdp < 0f }
    unplaced.forEach { clip ->
        val width = widthFor(clip)
        val height = measuredHeights[clip.id] ?: estimatePinnedCardHeight(clip.text, width)
        val lane = if (laneBottoms[0] <= laneBottoms[1]) 0 else 1
        val x = if (lane == 0) {
            8f.coerceAtMost(max(0f, boardWidth - width))
        } else {
            max(8f, boardWidth - width - 8f).coerceAtMost(max(0f, boardWidth - width))
        }
        val y = laneBottoms[lane]
        result += PinnedCardRect(clip.id, x, y, width, height)
        laneBottoms[lane] = y + height + 8f
    }
    return result
}

private fun shouldRestaggerSavedLayout(pinned: List<ClipboardEntity>, defaultWidth: Float): Boolean {
    if (pinned.size < 2 || pinned.any { it.pinXdp < 0f || it.pinYdp < 0f }) return false
    val oldDefaultStack = pinned.all { clip ->
        clip.pinXdp <= 16f && (clip.pinWidthDp <= 0f || abs(clip.pinWidthDp - defaultWidth) < 1f)
    }
    if (!oldDefaultStack) return false
    return pinned.sortedBy { it.pinOrder }.zipWithNext().all { (first, second) -> second.pinYdp > first.pinYdp }
}

private fun estimatePinnedCardHeight(text: String, width: Float): Float {
    val approximateCharsPerLine = ((width - 24f) / 7.5f).toInt().coerceAtLeast(8)
    val lines = ((text.length + approximateCharsPerLine - 1) / approximateCharsPerLine).coerceAtLeast(1)
    return (84f + lines * 20f).coerceAtMost(356f)
}
