package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.example.R
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProviderBrandRenderingTest {
    @Test
    fun allProviderMarksRenderVisibleShapesAndGeminiIsNotClipped() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (brand in ModelBrand.entries) {
            val image = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
            val drawable = checkNotNull(ContextCompat.getDrawable(context, brand.drawableRes))
            drawable.setBounds(0, 0, 100, 100)
            drawable.draw(Canvas(image))
            val pixels = (0 until 100).flatMap { y -> (0 until 100).mapNotNull { x ->
                if (android.graphics.Color.alpha(image.getPixel(x, y)) > 50) x to y else null
            } }
            assertTrue("${brand.label} drew too little", pixels.size > 30)
            val width = pixels.maxOf { it.first } - pixels.minOf { it.first }
            val height = pixels.maxOf { it.second } - pixels.minOf { it.second }
            assertTrue("${brand.label} is clipped to $width x $height", width > 12 && height > 8)
            if (brand.drawableRes == R.drawable.ic_brand_gemini) {
                assertTrue("Gemini should occupy the icon in both directions", width > 65 && height > 65)
            }
        }
    }
}
