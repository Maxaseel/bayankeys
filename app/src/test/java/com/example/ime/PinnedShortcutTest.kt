package com.example.ime

import android.text.InputType
import android.content.Context
import android.text.Editable
import android.text.Selection
import android.text.SpannableStringBuilder
import android.view.View
import android.view.inputmethod.BaseInputConnection
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ClipboardEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PinnedShortcutTest {
    @Test fun onlyUniquePinnedShortcutsExpandInOrdinaryTextFields() {
        val clip = ClipboardEntity(text = "العنوان الكامل", isPinned = true, shortcut = "عنو")
        assertEquals("العنوان الكامل", shortcutExpansion("عنو", listOf(clip), InputType.TYPE_CLASS_TEXT, false))
        assertNull(shortcutExpansion("عن", listOf(clip), InputType.TYPE_CLASS_TEXT, false))
        assertNull(shortcutExpansion("عنو", listOf(clip.copy(isPinned = false)), InputType.TYPE_CLASS_TEXT, false))
        assertNull(shortcutExpansion("عنو", listOf(clip, clip.copy(id = 2)), InputType.TYPE_CLASS_TEXT, false))
        assertNull(shortcutExpansion("عنو", listOf(clip), InputType.TYPE_CLASS_TEXT, true))
        assertNull(shortcutExpansion("عنو", listOf(clip), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD, false))
        assertNull(shortcutExpansion("عنو", listOf(clip), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD, false))
        assertNull(shortcutExpansion("عنو", listOf(clip), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD, false))
    }

    @Test fun replacesComposingWordAndKeepsTheBoundary() {
        val content = SpannableStringBuilder("ابدأ ")
        Selection.setSelection(content, content.length)
        val connection = object : BaseInputConnection(View(ApplicationProvider.getApplicationContext<Context>()), true) {
            override fun getEditable(): Editable = content
        }
        connection.setComposingText("عنو", 1)
        assertEquals(true, connection.commitShortcutExpansion("العنوان الكامل", " "))
        assertEquals("ابدأ العنوان الكامل ", content.toString())
    }
}
