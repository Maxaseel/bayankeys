package com.example

import com.example.data.model.KeyButtonShape
import com.example.data.model.KeyboardThemePresets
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
}
