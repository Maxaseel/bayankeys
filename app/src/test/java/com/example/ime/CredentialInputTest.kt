package com.example.ime

import android.content.Context
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.BaseInputConnection
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CredentialInputTest {
    private class Editor(private val acceptsCommit: Boolean, private val acceptsKeys: Boolean = true) :
        BaseInputConnection(View(ApplicationProvider.getApplicationContext<Context>()), true) {
        val commits = mutableListOf<String>()
        val events = mutableListOf<KeyEvent>()
        override fun finishComposingText() = true
        override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
            commits.add(text.toString())
            return acceptsCommit
        }
        override fun sendKeyEvent(event: KeyEvent): Boolean {
            events.add(event)
            return acceptsKeys
        }
    }

    @Test fun commitsCredentialExactlyAndDoesNotSendDuplicateKeys() {
        val editor = Editor(true)
        val value = " p-🔑ك "
        assertTrue(editor.insertCredential(value, false) { error("No key fallback expected") })
        assertEquals(listOf(value), editor.commits)
        assertTrue(editor.events.isEmpty())
    }

    @Test fun rejectedCommitOrKeyOnlyEditorUseKeyFallback() {
        val events = arrayOf(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_1), KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_1))
        for (keyOnly in listOf(false, true)) {
            val editor = Editor(false)
            assertTrue(editor.insertCredential("1", keyOnly) {
                assertArrayEquals(charArrayOf('1'), it)
                events
            })
            assertEquals(if (keyOnly) emptyList() else listOf("1"), editor.commits)
            assertEquals(events.map { it.action }, editor.events.map { it.action })
        }
    }

    @Test fun unsupportedFallbackReportsFailureWithoutSendingPartialText() {
        val editor = Editor(false)
        assertFalse(editor.insertCredential("🔑", false) { null })
        assertTrue(editor.events.isEmpty())
        assertFalse(editor.insertCredential("1\n", true) { error("No control keys should be sent") })
        val rejectingEditor = Editor(false, acceptsKeys = false)
        assertFalse(rejectingEditor.insertCredential("1", true) { arrayOf(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_1)) })
    }

    @Test fun recognizesWebAndNumericPasswordFieldsButNotOrdinaryFields() {
        assertTrue(isCredentialEditor(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD))
        assertTrue(isCredentialEditor(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD))
        assertFalse(isCredentialEditor(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED))
        assertFalse(isCredentialEditor(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS))
    }
}
