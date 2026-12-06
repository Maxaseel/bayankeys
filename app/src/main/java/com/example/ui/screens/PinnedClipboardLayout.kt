package com.example.ui.screens

import kotlin.math.max
import kotlin.math.min

/** A card's user-controlled position and measured, content-driven size, expressed in dp. */
internal data class PinnedCardRect(
    val id: Long,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

/**
 * Builds an in-memory drag preview. The dragged card is placed at the requested position and only
 * cards that collide with it (or with a card already moved aside) are moved. Saved positions are
 * not touched here; callers persist the returned rectangles only after the gesture ends.
 */
internal fun previewPinnedDrop(
    cards: List<PinnedCardRect>,
    movingId: Long,
    targetX: Float,
    targetY: Float,
    boardWidth: Float,
    gap: Float = 8f
): List<PinnedCardRect> {
    val moving = cards.firstOrNull { it.id == movingId } ?: return cards
    val maxX = max(0f, boardWidth - moving.width)
    val placedMoving = moving.copy(
        x = targetX.coerceIn(0f, maxX),
        y = max(0f, targetY)
    )
    val result = linkedMapOf<Long, PinnedCardRect>()
    result[movingId] = placedMoving
    val occupied = mutableListOf(placedMoving)

    val others = cards.asSequence()
        .filterNot { it.id == movingId }
        .sortedBy { distanceSquared(it, placedMoving) }
        .toList()

    others.forEach { card ->
        val placed = if (occupied.any { overlaps(card, it, gap) }) {
            findNearestFree(card, occupied, boardWidth, gap)
        } else {
            card
        }
        result[card.id] = placed
        occupied += placed
    }
    return cards.map { result[it.id] ?: it }
}

internal fun pinnedCardsDoNotOverlap(cards: List<PinnedCardRect>, gap: Float = 0f): Boolean =
    cards.indices.all { i ->
        (i + 1 until cards.size).all { j -> !overlaps(cards[i], cards[j], gap) }
    }

private fun overlaps(a: PinnedCardRect, b: PinnedCardRect, gap: Float): Boolean =
    a.x < b.x + b.width + gap &&
        a.x + a.width + gap > b.x &&
        a.y < b.y + b.height + gap &&
        a.y + a.height + gap > b.y

private fun distanceSquared(a: PinnedCardRect, b: PinnedCardRect): Float {
    val dx = (a.x + a.width / 2f) - (b.x + b.width / 2f)
    val dy = (a.y + a.height / 2f) - (b.y + b.height / 2f)
    return dx * dx + dy * dy
}

private fun findNearestFree(
    card: PinnedCardRect,
    occupied: List<PinnedCardRect>,
    boardWidth: Float,
    gap: Float
): PinnedCardRect {
    val maxX = max(0f, boardWidth - card.width)
    val candidates = linkedSetOf<Pair<Float, Float>>()
    fun add(x: Float, y: Float) {
        candidates += min(maxX, max(0f, x)) to max(0f, y)
    }

    add(card.x, card.y)
    occupied.forEach { rect ->
        add(rect.x, rect.y + rect.height + gap)
        add(rect.x, rect.y - card.height - gap)
        add(rect.x + rect.width + gap, rect.y)
        add(rect.x - card.width - gap, rect.y)
        add(rect.x + rect.width + gap, rect.y + rect.height - card.height)
        add(rect.x - card.width - gap, rect.y + rect.height - card.height)
    }
    candidates.asSequence()
        .map { (x, y) -> card.copy(x = x, y = y) }
        .filter { candidate -> occupied.none { overlaps(candidate, it, gap) } }
        .minByOrNull { distanceSquared(card, it) }
        ?.let { return it }

    // Dense areas: scan candidate rows from the card's preferred position downwards. The scan is
    // bounded by a guaranteed empty row below every already placed card.
    val step = max(16f, gap * 2f)
    val xCandidates = buildList {
        add(card.x.coerceIn(0f, maxX))
        add(0f)
        add(maxX)
        var x = step
        while (x < maxX) {
            add(x)
            x += step
        }
    }.distinct()
    val bottom = occupied.maxOfOrNull { it.y + it.height } ?: 0f
    var y = 0f
    val lastRow = bottom + card.height + step * 2f
    while (y <= lastRow) {
        xCandidates.forEach { x ->
            val candidate = card.copy(x = x, y = y)
            if (occupied.none { overlaps(candidate, it, gap) }) return candidate
        }
        y += step
    }
    return card.copy(x = card.x.coerceIn(0f, maxX), y = bottom + gap)
}
