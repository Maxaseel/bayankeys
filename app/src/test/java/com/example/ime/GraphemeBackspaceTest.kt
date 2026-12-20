package com.example.ime

import android.content.Context
import android.text.Editable
import android.text.Selection
import android.text.SpannableStringBuilder
import android.view.View
import android.view.inputmethod.BaseInputConnection
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GraphemeBackspaceTest {
    private class Editor(text: String) : BaseInputConnection(View(ApplicationProvider.getApplicationContext<Context>()), true) {
        val content = SpannableStringBuilder(text).apply { Selection.setSelection(this, length) }
        override fun getEditable(): Editable = content
    }

    @Test fun deletesWholeEmojiFromEditorAndComposingText() {
        for (emoji in listOf("😀", "❤️", "👍🏽", "🇾🇪", "👨‍👩‍👧‍👦")) {
            val editor = Editor("نص$emoji")
            editor.deletePreviousGrapheme()
            assertEquals("نص", editor.content.toString())
            val composing = StringBuilder("نص$emoji")
            composing.delete(previousGraphemeStart(composing.toString()), composing.length)
            assertEquals("نص", composing.toString())
        }
    }

    @Test fun deletesARegularCharacter() {
        val editor = Editor("نص")
        editor.deletePreviousGrapheme()
        assertEquals("ن", editor.content.toString())
    }
}
