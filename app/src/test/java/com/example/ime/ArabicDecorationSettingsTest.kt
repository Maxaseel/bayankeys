package com.example.ime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ArabicDecorationSettingsTest {
    @Test
    fun packagedStyle41AndPauseResumeAcrossSettingsInstances() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val assetMap = context.assets.open("arabic_decorations.json").bufferedReader(Charsets.UTF_8).use {
            ArabicTextDecorator.loadStyle41Map(it.readText())
        }
        val settings = SettingsRepository(context)
        val examples = listOf(
            "يكتب بدون نقط بهذا الشكل" to "ٮكٺ̇ٮ ٮدوں̇ ں̇فْط ٮهد̇ا الس̇كل",
            "ذال ياء" to "د̇ال ٮاء"
        )
        suspend fun transform(text: String, current: SettingsRepository) = ArabicTextDecorator.transform(
            text, current.decorationStyleIndexFlow.first(), emptyList(),
            enabled = current.decorationEnabledFlow.first(), style41Map = assetMap
        )

        settings.selectDecorationStyle(41)
        for ((source, expected) in examples) {
            val actual = transform(source, settings)
            assertEquals(expected, actual)
            println("Style 41: $source → $actual")
        }
        settings.setDecorationEnabled(false)

        val reopened = SettingsRepository(context)
        assertEquals(41, reopened.decorationStyleIndexFlow.first())
        assertFalse(reopened.decorationEnabledFlow.first())
        assertEquals("يَكْتُبُ", transform("يَكْتُبُ", reopened))
        for ((source, _) in examples) assertEquals(source, transform(source, reopened))

        reopened.setDecorationEnabled(true)
        assertEquals(41, settings.decorationStyleIndexFlow.first())
        assertTrue(settings.decorationEnabledFlow.first())
        for ((source, expected) in examples) assertEquals(expected, transform(source, settings))

        reopened.setDecorationEnabled(false)
        reopened.selectDecorationStyle(15)
        assertEquals(15, settings.decorationStyleIndexFlow.first())
        assertTrue(settings.decorationEnabledFlow.first())
        settings.selectDecorationStyle(0)
        assertEquals(0, reopened.decorationStyleIndexFlow.first())
        assertEquals("ذال ياء", transform("ذال ياء", reopened))
    }
}
