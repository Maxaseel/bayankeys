package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinnedClipboardLayoutTest {
    @Test
    fun movingCardIntoAnotherCardMovesOnlyTheCollidingCardAside() {
        val cards = listOf(
            PinnedCardRect(id = 1, x = 8f, y = 8f, width = 110f, height = 92f),
            PinnedCardRect(id = 2, x = 126f, y = 8f, width = 110f, height = 238f),
            PinnedCardRect(id = 3, x = 8f, y = 254f, width = 110f, height = 116f)
        )

        val preview = previewPinnedDrop(
            cards = cards,
            movingId = 1,
            targetX = 126f,
            targetY = 8f,
            boardWidth = 360f
        )

        assertTrue(pinnedCardsDoNotOverlap(preview, gap = 8f))
        assertEquals(126f, preview.first { it.id == 1L }.x, 0.001f)
        assertEquals(238f, preview.first { it.id == 2L }.height, 0.001f)
        assertEquals(116f, preview.first { it.id == 3L }.height, 0.001f)
        assertEquals(8f, preview.first { it.id == 3L }.x, 0.001f)
        assertEquals(254f, preview.first { it.id == 3L }.y, 0.001f)
    }

    @Test
    fun droppingOutsideBoardClampsOnlyTheMovingCardAndKeepsOtherDimensions() {
        val cards = listOf(
            PinnedCardRect(id = 10, x = 20f, y = 20f, width = 140f, height = 88f),
            PinnedCardRect(id = 11, x = 10f, y = 130f, width = 240f, height = 260f)
        )

        val preview = previewPinnedDrop(cards, movingId = 10, targetX = 900f, targetY = -45f, boardWidth = 300f)
        val moving = preview.first { it.id == 10L }
        val longCard = preview.first { it.id == 11L }

        assertEquals(160f, moving.x, 0.001f)
        assertEquals(0f, moving.y, 0.001f)
        assertEquals(240f, longCard.width, 0.001f)
        assertEquals(260f, longCard.height, 0.001f)
        assertTrue(pinnedCardsDoNotOverlap(preview, gap = 8f))
    }

    @Test
    fun previewDoesNotMutatePersistedBasePositions() {
        val cards = listOf(
            PinnedCardRect(id = 21, x = 0f, y = 0f, width = 100f, height = 100f),
            PinnedCardRect(id = 22, x = 108f, y = 0f, width = 100f, height = 100f)
        )

        previewPinnedDrop(cards, movingId = 21, targetX = 108f, targetY = 0f, boardWidth = 320f)

        assertEquals(0f, cards.first { it.id == 21L }.x, 0.001f)
        assertEquals(108f, cards.first { it.id == 22L }.x, 0.001f)
    }
}
