package dev.wceng.sufei.util

import dev.wceng.sufei.data.model.Poem
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.PriorityQueue

class PoemPopularityScorerTest {

    @Test
    fun `classic collection tag adds collection score`() {
        val breakdown = PoemPopularityScorer.evaluate(
            author = "未知作者",
            tags = listOf("唐诗三百首"),
            notes = null,
            translation = null,
            intro = null,
            background = null
        )
        assertEquals(100, breakdown.collection)
        assertEquals(100, breakdown.total)
    }

    @Test
    fun `textbook tag only scores once`() {
        val breakdown = PoemPopularityScorer.evaluate(
            author = "未知作者",
            tags = listOf("小学生必背古诗70首", "小学古诗", "早教古诗100首"),
            notes = null,
            translation = null,
            intro = null,
            background = null
        )
        assertEquals(0, breakdown.collection)
        assertEquals(60, breakdown.textbook)
        assertEquals(60, breakdown.total)
    }

    @Test
    fun `textbook score is tiered and capped`() {
        val seniorHigh = PoemPopularityScorer.evaluate(
            author = "未知作者",
            tags = listOf("高中古诗"),
            notes = null,
            translation = null,
            intro = null,
            background = null
        )
        val multiple = PoemPopularityScorer.evaluate(
            author = "未知作者",
            tags = listOf("小学生必背古诗70首", "小学古诗", "早教古诗100首", "初中古诗", "高中古诗"),
            notes = null,
            translation = null,
            intro = null,
            background = null
        )
        assertEquals(30, seniorHigh.textbook)
        assertEquals(60, multiple.textbook)
    }

    @Test
    fun `secondary collection bonus is capped`() {
        val breakdown = PoemPopularityScorer.evaluate(
            author = "未知作者",
            tags = listOf("宋词三百首", "宋词精选"),
            notes = null,
            translation = null,
            intro = null,
            background = null
        )
        assertEquals(120, breakdown.collection)
    }

    @Test
    fun `configured hot tags all exist in bundled tags dataset`() {
        val assetsDir = listOf(File("src/main/assets"), File("app/src/main/assets"))
            .firstOrNull { it.isDirectory }
            ?: error("Cannot find assets directory")
        val parser = Json { ignoreUnknownKeys = true }
        val bundledTags = File(assetsDir, "tags.jsonl").readLines()
            .mapNotNull { line ->
                line.takeIf { it.isNotBlank() }
                    ?.let { runCatching { parser.decodeFromString<TagName>(it).name }.getOrNull() }
            }
            .toSet()

        assertTrue("标签数据为空", bundledTags.isNotEmpty())
        val configuredTags = PoemPopularityScorer.COLLECTION_TAG_SCORES.keys +
            PoemPopularityScorer.TEXTBOOK_TAG_SCORES.keys
        val missing = configuredTags.filter { it !in bundledTags }
        assertTrue("以下热门标签不存在于 tags.jsonl 中: $missing", missing.isEmpty())
    }

    @Test
    fun `completeness fields add expected scores`() {
        val breakdown = PoemPopularityScorer.evaluate(
            author = "未知作者",
            tags = emptyList(),
            notes = "注释",
            translation = "译文",
            intro = "赏析",
            background = "背景"
        )
        assertEquals(5 + 5 + 10 + 5, breakdown.completeness)
        assertEquals(25, breakdown.total)
    }

    @Test
    fun `famous author gets author bonus`() {
        val famous = PoemPopularityScorer.evaluate(
            author = "李白",
            tags = emptyList(),
            notes = null,
            translation = null,
            intro = null,
            background = null
        )
        val otherFamous = PoemPopularityScorer.evaluate(
            author = "王昌龄",
            tags = emptyList(),
            notes = null,
            translation = null,
            intro = null,
            background = null
        )
        val ordinary = PoemPopularityScorer.evaluate(
            author = "某位诗人",
            tags = emptyList(),
            notes = null,
            translation = null,
            intro = null,
            background = null
        )
        assertEquals(30, famous.author)
        assertEquals(15, otherFamous.author)
        assertEquals(0, ordinary.author)
    }

    @Test
    fun `classic and complete famous poem has higher score than ordinary poem`() {
        val classic = createPoem(
            title = "静夜思",
            author = "李白",
            tags = listOf("唐诗三百首", "小学生必背古诗70首", "月亮"),
            notes = "床：井台",
            translation = "明亮的月光洒在床前",
            intro = "这是一首思乡名篇",
            background = "作于扬州旅舍"
        )
        val ordinary = createPoem(
            title = "某首冷门诗",
            author = "无名氏",
            tags = listOf("写景"),
            notes = null,
            translation = null,
            intro = null,
            background = null
        )

        assertEquals(
            100 + 50 + 25 + 30,
            PoemPopularityScorer.score(classic)
        )
        assertTrue(PoemPopularityScorer.score(classic) > PoemPopularityScorer.score(ordinary))
    }

    @Test
    fun `collection score is capped`() {
        val breakdown = PoemPopularityScorer.evaluate(
            author = "未知作者",
            tags = listOf("唐诗三百首", "宋词三百首", "古诗三百首", "古文观止", "宋词精选", "辞赋精选", "古诗十九首"),
            notes = null,
            translation = null,
            intro = null,
            background = null
        )
        assertEquals(120, breakdown.collection)
    }

    @Test
    fun `generate top 100 report from bundled poems when env is set`() {
        val outputPath = System.getenv("POEM_SCORE_REPORT_PATH") ?: return
        val assetsDir = listOf(File("src/main/assets"), File("app/src/main/assets"))
            .firstOrNull { it.isDirectory }
            ?: error("Cannot find poem assets directory")
        val parser = Json { ignoreUnknownKeys = true; isLenient = true }
        val topCount = 100
        // 小顶堆：只保留当前分数最高的 100 首
        val comparator = compareBy<ScoredPoem>(
            { it.score },
            { it.poem.title },
            { it.poem.id }
        )
        val heap = PriorityQueue(topCount + 1, comparator)

        var totalScored = 0
        (0..4).forEach { index ->
            val file = File(assetsDir, "poems_$index.jsonl")
            if (!file.exists()) return@forEach
            file.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    if (line.isBlank()) return@forEach
                    runCatching { parser.decodeFromString<Poem>(line) }.getOrNull()?.let { poem ->
                        totalScored++
                        val score = PoemPopularityScorer.score(poem)
                        if (heap.size < topCount) {
                            heap.add(ScoredPoem(poem, score))
                        } else if (score > (heap.peek()?.score ?: Int.MIN_VALUE)) {
                            heap.poll()
                            heap.add(ScoredPoem(poem, score))
                        }
                    }
                }
            }
        }

        val topPoems = heap
            .sortedWith(
                compareByDescending<ScoredPoem> { it.score }
                    .thenBy { it.poem.title }
                    .thenBy { it.poem.id }
            )
            .take(topCount)

        val report = topPoems.mapIndexed { rank, scored ->
            val poem = scored.poem
            val breakdown = PoemPopularityScorer.evaluate(poem)
            ReportItem(
                rank = rank + 1,
                score = scored.score,
                collectionScore = breakdown.collection,
                textbookScore = breakdown.textbook,
                completenessScore = breakdown.completeness,
                authorScore = breakdown.author,
                id = poem.id,
                title = poem.title,
                author = poem.author,
                dynasty = poem.dynasty,
                tags = poem.tags,
                hasNotes = !poem.notes.isNullOrBlank(),
                hasTranslation = !poem.translation.isNullOrBlank(),
                hasIntro = !poem.intro.isNullOrBlank(),
                hasBackground = !poem.background.isNullOrBlank(),
                contentPreview = poem.content.replace("\n", " ").take(80)
            )
        }

        val json = Json { prettyPrint = true }
        val outputFile = File(outputPath)
        outputFile.parentFile?.mkdirs()
        outputFile.writeText(json.encodeToString(report))
        assertTrue("未解析到任何诗词数据", totalScored > 0)
        assertEquals(topCount, report.size)
    }

    private data class ScoredPoem(val poem: Poem, val score: Int)

    @Serializable
    private data class TagName(val name: String)

    @Serializable
    private data class ReportItem(
        val rank: Int,
        val score: Int,
        val collectionScore: Int,
        val textbookScore: Int,
        val completenessScore: Int,
        val authorScore: Int,
        val id: String,
        val title: String,
        val author: String,
        val dynasty: String,
        val tags: List<String>,
        val hasNotes: Boolean,
        val hasTranslation: Boolean,
        val hasIntro: Boolean,
        val hasBackground: Boolean,
        val contentPreview: String
    )

    private fun createPoem(
        title: String,
        author: String,
        tags: List<String>,
        notes: String?,
        translation: String?,
        intro: String?,
        background: String?
    ) = Poem(
        id = "test",
        sourceUrl = "",
        title = title,
        author = author,
        dynasty = "唐代",
        content = "床前明月光，疑是地上霜。",
        tags = tags,
        notes = notes,
        translation = translation,
        intro = intro,
        background = background
    )
}
