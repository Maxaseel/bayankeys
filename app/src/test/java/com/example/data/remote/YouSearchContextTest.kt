package com.example.data.remote

import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class YouSearchContextTest {
    @Test
    fun `formats web result title url description and snippets`() {
        val raw = """{
            "results": {
                "web": [
                    {
                        "title": "Official page",
                        "url": "https://example.com/docs",
                        "description": "A short description",
                        "snippets": ["Useful extracted passage"]
                    }
                ]
            }
        }"""

        val context = formatYouSearchContext(raw)

        assertTrue(context.contains("Official page"))
        assertTrue(context.contains("https://example.com/docs"))
        assertTrue(context.contains("A short description"))
        assertTrue(context.contains("Useful extracted passage"))
    }

    @Test
    fun `ignores results without usable source data`() {
        val raw = """{"results":{"web":[{"title":" ","url":"javascript:alert(1)","description":" "}]}}"""

        assertTrue(formatYouSearchContext(raw).isBlank())
    }
}
