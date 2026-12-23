package dev.wceng.sufei.util

import dev.wceng.sufei.data.model.Poem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PoemExtractorTest {

    @Test
    fun `five character quatrain picks meaningful couplet`() {
        val poem = createPoem(
            title = "静夜思",
            content = "床前明月光，疑是地上霜。\n举头望明月，低头思故乡。"
        )

        assertFalse(PoemExtractor.isCi(poem))
        assertEquals(
            listOf("举头望明月", "低头思故乡"),
            PoemExtractor.extractHighlight(poem)
        )
    }

    @Test
    fun `ci does not fall back to repetitive last sentence`() {
        val poem = createPoem(
            title = "钗头凤·红酥手",
            content = "红酥手，黄縢酒，满城春色宫墙柳。东风恶，欢情薄。一怀愁绪，几年离索。错、错、错。\n" +
                "春如旧，人空瘦，泪痕红浥鲛绡透。桃花落，闲池阁。山盟虽在，锦书难托。莫、莫、莫！"
        )

        assertTrue(PoemExtractor.isCi(poem))
        val result = PoemExtractor.extractHighlight(poem)
        assertTrue(result.isNotEmpty())
        assertFalse(result.joinToString("").contains("莫莫莫"))
    }

    @Test
    fun `group poem title with space is not treated as ci`() {
        val poem = createPoem(
            title = "立秋 其三",
            content = "乳鸦啼散玉屏空，一枕新凉一扇风。\n睡起秋声无觅处，满阶梧叶月明中。"
        )

        assertFalse(PoemExtractor.isCi(poem))
    }

    @Test
    fun `ancient style poem is not misclassified as ci`() {
        val poem = createPoem(
            title = "将进酒",
            content = "君不见黄河之水天上来，奔流到海不复回。\n" +
                "君不见高堂明镜悲白发，朝如青丝暮成雪。\n" +
                "人生得意须尽欢，莫使金樽空对月。\n" +
                "天生我材必有用，千金散尽还复来。\n" +
                "烹羊宰牛且为乐，会须一饮三百杯。"
        )

        assertFalse(PoemExtractor.isCi(poem))
        val result = PoemExtractor.extractHighlight(poem)
        assertTrue(result.isNotEmpty())
        assertFalse(result.joinToString("").contains("会须一饮三百杯"))
    }

    @Test
    fun `prose keeps closing quote with previous clause`() {
        val poem = createPoem(
            title = "马说",
            content = "策之不以其道，食之不能尽其材，鸣之而不能通其意，执策而临之，曰：“天下无马！”呜呼！其真无马邪？其真不知马也！"
        )

        assertFalse(PoemExtractor.isCi(poem))
        val result = PoemExtractor.extractHighlight(poem)
        assertTrue(result.isNotEmpty())
        result.forEach { line ->
            assertFalse("不应以闭合标点开头: $line", line.first() in "，。！？；”’」』》）】")
        }
    }

    @Test
    fun `keep punctuation preserves punctuation`() {
        val poem = createPoem(
            title = "静夜思",
            content = "床前明月光，疑是地上霜。\n举头望明月，低头思故乡。"
        )

        assertEquals(
            listOf("举头望明月，", "低头思故乡。"),
            PoemExtractor.extractHighlight(poem, keepPunctuation = true)
        )
    }

    @Test
    fun `blank content returns empty list`() {
        val poem = createPoem(title = "无题", content = "   ")
        assertTrue(PoemExtractor.extractHighlight(poem).isEmpty())
    }

    private fun createPoem(
        title: String,
        content: String,
        tags: List<String> = emptyList(),
        tune: String? = null
    ) = Poem(
        id = "test",
        sourceUrl = "",
        title = title,
        author = "作者",
        dynasty = "唐代",
        content = content,
        tags = tags,
        tune = tune
    )
}
