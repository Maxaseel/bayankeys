package com.example.ime

import androidx.compose.ui.geometry.Size
import com.example.data.model.KeyboardImageFit
import com.example.data.model.KeyboardImageOptions
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardBackgroundImageTest {
    @Test fun cropFitAndZoomUseTheKeyboardFrame() {
        val source = Size(100f, 200f)
        val frame = Size(200f, 100f)
        val crop = keyboardImageScale(KeyboardImageOptions()).computeScaleFactor(source, frame)
        assertEquals(2f, crop.scaleX, 0.001f)
        assertEquals(2f, crop.scaleY, 0.001f)
        val fit = keyboardImageScale(KeyboardImageOptions(fit = KeyboardImageFit.FIT, zoom = 2f))
            .computeScaleFactor(source, frame)
        assertEquals(1f, fit.scaleX, 0.001f)
        assertEquals(1f, fit.scaleY, 0.001f)
    }

    @Test fun invalidValuesAreClampedAndLegacyDefaultsRemainCenteredCrop() {
        val options = KeyboardImageOptions(zoom = Float.NaN, offsetX = 9f, offsetY = -9f, opacity = 0f).normalized()
        assertEquals(1f, options.zoom, 0f)
        assertEquals(1f, options.offsetX, 0f)
        assertEquals(-1f, options.offsetY, 0f)
        assertEquals(0.2f, options.opacity, 0f)
        assertEquals(KeyboardImageFit.CROP, KeyboardImageFit.fromId(null))
        assertEquals(KeyboardImageOptions(), KeyboardImageOptions().normalized())
    }
}
