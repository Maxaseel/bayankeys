package com.example

import android.content.Context
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.KeyboardFontStyle
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.fontFamilyFor
import java.io.File
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ImportedFontRenderingTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test fun rejectedOrMissingImportedFontUsesCairo() {
        val invalid = File.createTempFile("invalid", ".font", context.cacheDir)
        try {
            invalid.writeBytes(byteArrayOf(0, 1, 0, 0) + ByteArray(80))
            assertSame(CairoFontFamily, fontFamilyFor(KeyboardFontStyle.CUSTOM, invalid.path))
        } finally {
            assertTrue(invalid.delete())
        }
        assertSame(CairoFontFamily, fontFamilyFor(KeyboardFontStyle.CUSTOM, invalid.path))
    }

    @Test fun loadedFontStillResolvesForComposeAfterSourceIsRemoved() {
        val file = File.createTempFile("imported", ".font", context.cacheDir)
        val family = try {
            File("src/main/res/font/cairo.ttf").copyTo(file, overwrite = true)
            fontFamilyFor(KeyboardFontStyle.CUSTOM, file.path)
        } finally {
            assertTrue(file.delete())
        }
        assertNotEquals(CairoFontFamily, family)
        val resolver = createFontFamilyResolver(context)
        assertNotNull(resolver.resolve(family, FontWeight.Normal).value)
        assertNotNull(resolver.resolve(family, FontWeight.Bold).value)
    }
}
