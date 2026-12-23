package dev.wceng.sufei.util

import org.junit.Assert.assertEquals
import org.junit.Test

class PoemParserTest {

    @Test
    fun `cleanPoemContent removes Chinese parentheses`() {
        val original = "床前明月光（疑是地上霜）"
        val expected = "床前明月光"
        assertEquals(expected, cleanPoemContent(original))
    }

    @Test
    fun `cleanPoemContent removes English parentheses`() {
        val original = "Hello (World)"
        val expected = "Hello"
        assertEquals(expected, cleanPoemContent(original))
    }


    @Test
    fun `cleanTitle removes content after slash`() {
        assertEquals("出师表", "出师表 / 前出师表".cleanTitle())
    }

    @Test
    fun `cleanAuthor removes space and Zhuan at end`() {
        assertEquals("吕不韦", "吕不韦 撰".cleanAuthor())
    }

    @Test
    fun `cleanDescription removes triangle symbols`() {
        assertEquals("描述", "描述▲▲".cleanDescription())
    }

    @Test
    fun `extractVerses keeps closing quote with previous sentence`() {
        val content = "策之不以其道，食之不能尽其材，鸣之而不能通其意，执策而临之，曰：“天下无马！”呜呼！其真无马邪？其真不知马也！"
        val verses = extractVerses(content)

        assertEquals(
            listOf(
                "策之不以其道，",
                "食之不能尽其材，",
                "鸣之而不能通其意，",
                "执策而临之，",
                "曰：“天下无马！”",
                "呜呼！",
                "其真无马邪？",
                "其真不知马也！"
            ),
            verses
        )
    }

    @Test
    fun `extractVerses keeps consecutive punctuation together`() {
        val verses = extractVerses("其真无马邪？！其真不知马也！")
        assertEquals(listOf("其真无马邪？！", "其真不知马也！"), verses)
    }

    @Test
    fun `splitVerses attaches stray leading closing quote to previous sentence`() {
        assertEquals(listOf("曰：“天下无马！”", "呜呼！"), splitVerses("曰：“天下无马！ ”呜呼！"))
    }
}
