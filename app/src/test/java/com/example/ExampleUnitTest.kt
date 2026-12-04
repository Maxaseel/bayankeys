package com.example

import com.example.data.model.KeyButtonShape
import com.example.data.model.KeyboardThemePresets
import com.example.util.AiTextTargetResolver
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun keyButtonShapesHaveStableIdsAndIncludeAllRequestedOptions() {
    val requestedIds = setOf(
      "circle", "sharp", "rounded", "pill", "borderless",
      "double_chamfer", "diamond_slanted"
    )
    assertEquals(requestedIds, KeyButtonShape.entries.map { it.id }.toSet())
    KeyButtonShape.entries.forEach { shape ->
      assertEquals(shape, KeyButtonShape.fromId(shape.id))
    }
  }

  @Test
  fun referenceThemesAreAvailableInPresetCatalog() {
    val expectedIds = setOf(
      "crimson_night", "silver_glass", "os_glass_white", "deep_black", "os_premium_white"
    )
    assertTrue(KeyboardThemePresets.all.map { it.id }.containsAll(expectedIds))
  }

  @Test
  fun selectedTextIsTheOnlyAiTargetAndKeepsItsRange() {
    val target = AiTextTargetResolver.resolve(
      fullText = "Hello wonderful world",
      selectedText = "wonderful",
      selectionStart = 6,
      selectionEnd = 15
    )
    assertEquals("wonderful", target.textToProcess)
    assertFalse(target.replaceWholeField)
    assertEquals(6, target.selectionStartInEditor)
    assertEquals(15, target.selectionEndInEditor)
    assertEquals(6, target.selectionStartInText)
    assertEquals(15, target.selectionEndInText)
  }

  @Test
  fun reversedSelectionAndExtractedWindowOffsetAreNormalized() {
    val target = AiTextTargetResolver.resolve(
      fullText = "wonderful world",
      selectedText = "wonderful",
      selectionStart = 109,
      selectionEnd = 100,
      textStartOffset = 100
    )
    assertEquals("wonderful", target.textToProcess)
    assertEquals(100, target.selectionStartInEditor)
    assertEquals(109, target.selectionEndInEditor)
    assertEquals(0, target.selectionStartInText)
    assertEquals(9, target.selectionEndInText)
  }

  @Test
  fun repeatedSelectedTextUsesItsActualSelectionRatherThanFirstOccurrence() {
    val target = AiTextTargetResolver.resolve(
      fullText = "same text same",
      selectedText = "same",
      selectionStart = 10,
      selectionEnd = 14,
      textStartOffset = 100
    )
    assertEquals(110, target.selectionStartInEditor)
    assertEquals(114, target.selectionEndInEditor)
    assertEquals(10, target.selectionStartInText)
    assertEquals(14, target.selectionEndInText)
  }

  @Test
  fun noSelectionUsesWholeFieldAsAiTarget() {
    val target = AiTextTargetResolver.resolve(
      fullText = "Translate the complete field",
      selectedText = null,
      selectionStart = 8,
      selectionEnd = 8
    )
    assertEquals("Translate the complete field", target.textToProcess)
    assertTrue(target.replaceWholeField)
    assertNull(target.selectionStartInEditor)
    assertNull(target.selectionEndInEditor)
  }
}
