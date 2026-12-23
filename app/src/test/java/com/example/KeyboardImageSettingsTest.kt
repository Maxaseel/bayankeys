package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsRepository
import com.example.data.model.KeyboardImageFit
import com.example.data.model.KeyboardImageOptions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class KeyboardImageSettingsTest {
    @Test fun optionsSurviveProfilesAndResetForAnotherPhoto() = runBlocking {
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext<Context>())
        val original = settings.exportSettingsJson(JSONObject())
        try {
            val options = KeyboardImageOptions(KeyboardImageFit.FIT, 2f, -0.5f, 0.5f, 0.6f)
            settings.updateKeyboardBackground(imageUri = "content://photos/first")
            settings.updateKeyboardImageOptions(options)
            settings.saveKeyboardProfile("Image profile")
            settings.updateKeyboardImageOptions(KeyboardImageOptions())
            settings.applyKeyboardProfile("Image profile")
            assertEquals(options, settings.themeConfigFlow.first().backgroundImageOptions)
            settings.updateKeyboardBackground(imageUri = "content://photos/first")
            assertEquals(options, settings.themeConfigFlow.first().backgroundImageOptions)
            settings.updateKeyboardBackground(imageUri = "content://photos/second")
            assertEquals(KeyboardImageOptions(), settings.themeConfigFlow.first().backgroundImageOptions)
        } finally {
            settings.importSettingsJson(original, replace = true)
        }
    }
}
