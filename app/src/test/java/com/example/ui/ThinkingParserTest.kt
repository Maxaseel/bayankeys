package com.example.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThinkingParserTest {
    @Test
    fun `extracts tagged reasoning and following answer`() {
        val parsed = ThinkingParser.parse("<think>Need calculate.</think>Final answer is 42.")
        assertEquals("Need calculate.", parsed.thinking)
        assertEquals("Final answer is 42.", parsed.answer)
        assertTrue(!parsed.isThinking)
    }

    @Test
    fun `removes every tagged reasoning block between answer fragments`() {
        val parsed = ThinkingParser.parse(
            "We<think>private thought one.</think> need respond<think>private thought two.</think> in Arabic."
        )
        assertEquals("private thought one.\n\nprivate thought two.", parsed.thinking)
        assertEquals("We need respond in Arabic.", parsed.answer)
        assertTrue(!parsed.isThinking)
    }

    @Test
    fun `keeps incomplete final reasoning block out of the answer during streaming`() {
        val parsed = ThinkingParser.parse("Keep<think>first thought.</think> these words<think>still reasoning")
        assertEquals("first thought.\n\nstill reasoning", parsed.thinking)
        assertEquals("Keep these words", parsed.answer)
        assertTrue(parsed.isThinking)
    }

    @Test
    fun `withholds a partial think tag after a completed reasoning block`() {
        val parsed = ThinkingParser.parse("Answer<think>private.</think> continues<thi")
        assertEquals("private.", parsed.thinking)
        assertEquals("Answer continues", parsed.answer)
        assertTrue(parsed.isThinking)
    }

    @Test
    fun `extracts text reasoning labels until final answer header`() {
        val parsed = ThinkingParser.parse("Reasoning:\nCheck the steps.\nFinal Answer:\n42")
        assertEquals("Check the steps.", parsed.thinking)
        assertEquals("42", parsed.answer)
        assertTrue(!parsed.isThinking)
    }

    @Test
    fun `extracts each supported plain text label`() {
        listOf("Thinking Process", "Thought", "Reasoning").forEach { label ->
            val parsed = ThinkingParser.parse("$label: inspect.\nAnswer: done")
            assertEquals("inspect.", parsed.thinking)
            assertEquals("done", parsed.answer)
        }
    }

    @Test
    fun `splits reasoning at a blank line`() {
        val parsed = ThinkingParser.parse("Thinking Process:\nInspect the image.\n\nHere is the answer.")
        assertEquals("Inspect the image.", parsed.thinking)
        assertEquals("Here is the answer.", parsed.answer)
    }

    @Test
    fun `splits concatenated asterisk separator and removes trailing parenthesis`() {
        val parsed = ThinkingParser.parse("Thought: I have checked the image)*أهلاً بك")
        assertEquals("I have checked the image", parsed.thinking)
        assertEquals("أهلاً بك", parsed.answer)
    }

    @Test
    fun `supports Thought label through end of streamed segment`() {
        val parsed = ThinkingParser.parse("Thought: Let me compare both options.")
        assertEquals("Let me compare both options.", parsed.thinking)
        assertEquals("", parsed.answer)
        assertTrue(parsed.isThinking)
    }

    @Test
    fun `does not leak partial Thinking Process header during streaming`() {
        val response = "Thinking Process:\nCompare the choices.\nFinal Answer:\nChoose A"
        for (index in 1.."Thinking Process:".length) {
            val prefix = response.substring(0, index)
            val parsed = ThinkingParser.parse(prefix)
            assertTrue("Leaked prefix: $prefix", !parsed.answer.contains("Thinking Process", ignoreCase = true))
        }
        val complete = ThinkingParser.parse(response)
        assertEquals("Compare the choices.", complete.thinking)
        assertEquals("Choose A", complete.answer)
    }
    @Test
    fun `separates table directly following think close tag and keeps final answer clean`() {
        val parsed = ThinkingParser.parse("<think>private reasoning</think>Intro | A | B |\n|---|---|---|\n|1|2|3|")
        assertEquals("private reasoning", parsed.thinking)
        assertEquals("Intro\n| A | B |\n|---|---|---|\n|1|2|3|", parsed.answer)
    }

    @Test
    fun `normalizes CRLF and trims whitespace around a final table`() {
        val parsed = ThinkingParser.parse("<think>thought</think>  \r\n| A | B |\r\n|---|---|\r\n|x|y|")
        assertEquals("| A | B |\n|---|---|\n|x|y|", parsed.answer)
    }

    @Test
    fun `hides Arabic research notes and returns only the final answer with sources`() {
        val response = """المستخدم يسأل: كم عدد سكان اليمن؟
لدي نتائج بحث ويب متاحة. يجب أن أستخدمها كمرجع فقط.
من النتائج:
- [1] مصدر أولي
أفضل رقم واضح هو 43 مليوناً، لكن يجب أن أكون حذراً.
الصياغة:
هذا مسودّة جواب أولى.
هل يجب أن أذكر الرقم القديم؟ قد يربك.
سأكتب الإجابة بالعربية.
الإجابة:
"يبلغ عدد سكان اليمن حوالي 43 مليون نسمة [1]."
المصادر:
- [1] https://example.org/population"""
        val parsed = ThinkingParser.parse(response)
        assertTrue(parsed.thinking.contains("المستخدم يسأل"))
        assertTrue(!parsed.answer.contains("يجب أن أستخدمها"))
        assertTrue(!parsed.answer.contains("مسودّة"))
        assertEquals("يبلغ عدد سكان اليمن حوالي 43 مليون نسمة [1].\nالمصادر:\n- [1] https://example.org/population", parsed.answer)
    }

    @Test
    fun `does not leak Arabic analysis or partial answer header while streaming`() {
        val response = "المستخدم يسأل: سؤال\nيجب أن أكون واضحاً.\nالإجابة: الجواب النهائي"
        val marker = "الإجابة:"
        for (index in 1 until marker.length) {
            val parsed = ThinkingParser.parse(response.substring(0, response.indexOf(marker) + index))
            assertTrue("Leaked draft: ${parsed.answer}", !parsed.answer.contains("يجب أن أكون"))
        }
        val final = ThinkingParser.parse(response)
        assertEquals("الجواب النهائي", final.answer)
    }

    @Test
    fun `leaves ordinary Arabic explanatory prose unchanged`() {
        val response = "من النتائج نلاحظ ارتفاعاً في العدد، لذلك فالتقدير تقريبي."
        assertEquals(response, ThinkingParser.parse(response).answer)
    }

    @Test
    fun `keeps the last polished answer when a provider repeats a streamed draft`() {
        val response = """المستخدم يسأل: كم عدد سكان اليمن؟
الإجابة النهائية:
يبلغ عدد سكان اليم ن حوالي 43 مليون نسمة. مسودة طويلة ومكررة قبل الروابط.
[1] مصدر قديم
يبلغ عدد سكان اليمن حوالي 43 مليون نسمة، مع توقعات بارتفاع العدد إلى نحو 60 مليون بحلول عام 2050.
[1] الرابط النهائي"""
        val parsed = ThinkingParser.parse(response)
        assertEquals(
            "يبلغ عدد سكان اليمن حوالي 43 مليون نسمة، مع توقعات بارتفاع العدد إلى نحو 60 مليون بحلول عام 2050.\n[1] الرابط النهائي",
            parsed.answer
        )
    }

    @Test
    fun `does not expose Arabic draft before an embedded think block`() {
        val response = """المستخدم يسأل: سؤال
لدي نتائج بحث ويب متاحة. يجب أن أستخدمها كمرجع فقط.
<think>draft planning</think>
الإجابة النهائية:
الجواب النهائي فقط."""
        val parsed = ThinkingParser.parse(response)
        assertEquals("الجواب النهائي فقط.", parsed.answer)
        assertTrue(parsed.thinking.contains("المستخدم يسأل"))
    }

    @Test
    fun `recognizes fragmented Arabic draft and final labels`() {
        val response = """الم ستخدم يس أل: سؤال
ل دي نت ائج بحث ويب مت احة.
الإ جابة الن هائية:
الجواب الن هائي فقط."""
        val parsed = ThinkingParser.parse(response)
        assertEquals("الجواب الن هائي فقط.", parsed.answer)
        assertTrue(parsed.thinking.contains("الم ستخدم"))
    }

}
