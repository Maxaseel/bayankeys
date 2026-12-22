package com.example.ime

import android.content.Context
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TermuxTerminalInputTest {
    // Like TerminalView, this connection holds composing text until the editable is drained.
    private class Terminal : BaseInputConnection(View(ApplicationProvider.getApplicationContext<Context>()), true) {
        val output = mutableListOf<String>()
        val keys = mutableListOf<KeyEvent>()

        override fun commitText(text: CharSequence, newCursorPosition: Int): Boolean {
            super.commitText(text, newCursorPosition)
            val buffer = checkNotNull(editable)
            output.add(buffer.toString())
            buffer.clear()
            return true
        }

        override fun sendKeyEvent(event: KeyEvent): Boolean = keys.add(event)
    }

    @Test fun commitsImmediatelyWithoutRewritingOrSynthesizingTextKeys() {
        val expected = listOf("a", "7", "|", " ", "مرحبا🙂", "one\ntwo")
        for (type in listOf(InputType.TYPE_NULL, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)) {
            val connection = Terminal()
            val terminal = checkNotNull(TermuxTerminalInput.forEditor(editor("com.termux", type), connection))
            expected.forEachIndexed { index, text ->
                terminal.commit(text)
                assertEquals(expected.take(index + 1), connection.output)
            }
            assertEquals(emptyList<KeyEvent>(), connection.keys)
        }
    }

    @Test fun sendsOnePressPerBackspaceAndEnterWithoutTextCommits() {
        val connection = Terminal()
        val terminal = checkNotNull(TermuxTerminalInput.forEditor(editor("com.termux", InputType.TYPE_NULL), connection))
        terminal.backspace()
        terminal.enter()
        assertEquals(listOf(KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_ENTER),
            connection.keys.map { it.keyCode })
        assertEquals(listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP, KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP),
            connection.keys.map { it.action })
        assertEquals(emptyList<String>(), connection.output)
    }

    @Test fun keepsRegularTermuxFieldsAndOtherAppsOnTheirExistingPath() {
        val connection = Terminal()
        for (info in listOf(null, editor("com.termux", InputType.TYPE_CLASS_TEXT),
            editor("com.android.chrome", InputType.TYPE_NULL), editor("org.telegram.messenger", InputType.TYPE_CLASS_TEXT))) {
            assertNull(TermuxTerminalInput.forEditor(info, connection))
        }
    }

    private fun editor(pkg: String, type: Int) = EditorInfo().apply {
        packageName = pkg
        inputType = type
    }
}
