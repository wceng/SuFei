package dev.wceng.sufei.util

import dev.wceng.sufei.data.model.Poem
import kotlin.math.abs

object PoemExtractor {

    private enum class Genre { SHI, CI, PROSE }

    private const val CLOSING_QUOTES = "”’」』》）】〕〗〙〛"
    private const val SENTENCE_END_CHARS = "。！？!?"
    private const val PROSE_FUNCTION_CHARS = "之乎者也矣焉哉而则乃曰"

    private val PUNCTUATION_REGEX = Regex("\\p{P}")
    private val WHITESPACE_REGEX = Regex("\\s+")

    private val CI_TAG_KEYWORDS = listOf(
        "词牌", "宋词", "唐词", "五代词", "元词", "明词", "清词",
        "词三百首", "诗余", "曲子词", "元曲", "散曲", "曲牌", "北曲", "南曲"
    )

    /** 常见意象与情感词，用于给候选名句加分 */
    private val HIGHLIGHT_KEYWORDS = listOf(
        "明月", "月", "花", "春", "秋", "山", "水", "云", "风", "雨", "雪",
        "江", "河", "海", "酒", "梦", "泪", "愁", "相思", "故乡", "天涯",
        "人间", "人生", "千古", "万里", "千年", "不知", "何处", "何时", "多少",
        "谁", "归来", "回首", "断肠", "阑珊", "清风", "白云", "青山", "绿水",
        "英雄", "功名", "知己", "故人"
    )

    /**
     * 判断是否为词/曲
     */
    fun isCi(poem: Poem): Boolean = detectGenre(poem) == Genre.CI

    private fun detectGenre(poem: Poem): Genre {
        // 1. 明确的结构化特征：词牌、词题分隔符
        if (!poem.tune.isNullOrBlank()) return Genre.CI
        val title = poem.title
        if (title.contains('·') || title.contains('・')) return Genre.CI
        if (looksLikeCiTitleWithSpace(title)) return Genre.CI

        // 2. 标签中的词/曲标识
        if (poem.tags.any { rawTag ->
                val tag = ChineseConverter.toSimplified(rawTag)
                CI_TAG_KEYWORDS.any { tag.contains(it) }
            }
        ) return Genre.CI

        val paragraphs = poem.content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (paragraphs.isEmpty()) return Genre.SHI

        val clauseTexts = paragraphs
            .flatMap { splitVerses(it) }
            .map { stripPunctuation(it) }
            .filter { it.isNotEmpty() }
        if (clauseTexts.isEmpty()) return Genre.SHI

        // 3. 古文/散文：虚词密度高或句子整体偏长
        if (looksLikeProse(clauseTexts)) return Genre.PROSE

        // 4. 常规诗：句长统一为四言、五言或七言（绝句、律诗、四言诗）
        val lengths = clauseTexts.map { it.length }
        if (lengths.distinct().size == 1 && lengths.first() in 4..7) return Genre.SHI

        // 5. 古体诗/乐府：以五、七言为主，偶有三言、杂言
        val shiLikeRatio = lengths.count { it in 5..7 }.toDouble() / lengths.size
        return if (shiLikeRatio >= 0.7) Genre.SHI else Genre.CI
    }

    /**
     * 数据集中部分词以“词牌 题序”的形式命名，例如“水调歌头 丙辰九日，从猎涿水道中”
     */
    private fun looksLikeCiTitleWithSpace(title: String): Boolean {
        val trimmed = title.trim()
        if (trimmed.contains('/') || trimmed.contains('·')) return false
        // 排除“立秋 其三”“杂感四首 其二”这类组诗标题
        if (Regex("其[一二三四五六七八九十百千0-9]|[二三四五六七八九十百千0-9]+首").containsMatchIn(trimmed)) {
            return false
        }
        val firstToken = trimmed.substringBefore(' ').trim()
        return firstToken.length in 2..5 && trimmed.length > firstToken.length
    }

    private fun looksLikeProse(clauseTexts: List<String>): Boolean {
        val totalChars = clauseTexts.sumOf { it.length }
        if (totalChars == 0) return false
        val functionCount = clauseTexts.sumOf { text ->
            text.count { it in PROSE_FUNCTION_CHARS }
        }
        val functionDensity = functionCount.toFloat() / totalChars
        val avgLength = totalChars.toFloat() / clauseTexts.size
        val longClauseRatio = clauseTexts.count { it.length > 12 }.toFloat() / clauseTexts.size

        if (functionDensity >= 0.14f) return true
        if (avgLength >= 14f && longClauseRatio >= 0.5f) return true
        return false
    }

    private fun stripPunctuation(text: String): String {
        return PUNCTUATION_REGEX.replace(text, "")
            .let { WHITESPACE_REGEX.replace(it, "") }
            .trim()
    }

    private fun isSentenceEnd(clause: String): Boolean {
        val trimmed = clause.trim().trimEnd { it in CLOSING_QUOTES }
        val lastChar = trimmed.lastOrNull() ?: return false
        return lastChar in SENTENCE_END_CHARS
    }

    private data class Clause(
        val raw: String,
        val clean: String,
        val length: Int
    )

    private data class Sentence(
        val clauses: List<Clause>,
        val index: Int
    )

    private data class Candidate(
        val clauses: List<Clause>,
        val clean: String,
        val length: Int,
        val sentenceIndex: Int
    )

    private data class ScoreContext(
        val genre: Genre,
        val sentenceCount: Int
    )

    /**
     * 提取精华句子，综合文体、句长、意象、对仗、虚词密度与位置打分，
     * 返回按标点分割的短语列表（每个元素对应卡片上的一行）。
     */
    fun extractHighlight(poem: Poem, keepPunctuation: Boolean = false): List<String> {
        val content = poem.content
        val genre = detectGenre(poem)

        val sentences = buildSentences(content)
        if (sentences.isEmpty()) {
            val fallback = stripPunctuation(content).take(12)
            return if (fallback.isEmpty()) emptyList()
            else if (keepPunctuation) listOf(content.trim()) else listOf(fallback)
        }

        val candidates = buildCandidates(sentences, genre)
        if (candidates.isEmpty()) {
            val fallbackClauses = sentences.flatMap { it.clauses }
                .filter { it.clean.isNotEmpty() }
                .take(2)
            return formatClauses(fallbackClauses, keepPunctuation)
        }

        val context = ScoreContext(genre, sentences.size)
        val best = candidates.maxByOrNull { scoreCandidate(it, context) } ?: candidates.first()
        return formatClauses(best.clauses, keepPunctuation)
    }

    private fun formatClauses(clauses: List<Clause>, keepPunctuation: Boolean): List<String> {
        return if (keepPunctuation) {
            clauses.map { it.raw.trim() }.filter { it.isNotEmpty() }
        } else {
            clauses.map { it.clean }.filter { it.isNotEmpty() }
        }
    }

    private fun buildSentences(content: String): List<Sentence> {
        val paragraphs = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val sentences = mutableListOf<List<Clause>>()

        paragraphs.forEach { paragraph ->
            val clauses = splitVerses(paragraph).mapNotNull { raw ->
                val clean = stripPunctuation(raw)
                if (clean.isEmpty()) null else Clause(raw.trim(), clean, clean.length)
            }
            if (clauses.isEmpty()) return@forEach

            var pending = mutableListOf<Clause>()
            clauses.forEach { clause ->
                pending.add(clause)
                if (isSentenceEnd(clause.raw)) {
                    sentences.add(pending)
                    pending = mutableListOf()
                }
            }
            if (pending.isNotEmpty()) {
                sentences.add(pending)
            }
        }

        return sentences.mapIndexed { index, clauses -> Sentence(clauses, index) }
    }

    private fun buildCandidates(sentences: List<Sentence>, genre: Genre): List<Candidate> {
        val candidates = mutableListOf<Candidate>()

        fun addCandidate(clauses: List<Clause>, sentenceIndex: Int) {
            if (clauses.isEmpty()) return
            val clean = clauses.joinToString("") { it.clean }
            val length = clauses.sumOf { it.length }
            if (length < 4 || length > 28) return
            candidates.add(Candidate(clauses, clean, length, sentenceIndex))
        }

        sentences.forEach { sentence ->
            val clauses = sentence.clauses
            if (clauses.isEmpty()) return@forEach

            when (genre) {
                Genre.PROSE -> {
                    // 古文以完整句为主要候选；过长时退化为句内短语组合
                    val sentenceLength = clauses.sumOf { it.length }
                    if (sentenceLength <= 26) {
                        addCandidate(clauses, sentence.index)
                    }
                    clauses.forEach { addCandidate(listOf(it), sentence.index) }
                    if (clauses.size >= 2) {
                        for (i in 0 until clauses.size - 1) {
                            addCandidate(listOf(clauses[i], clauses[i + 1]), sentence.index)
                        }
                    }
                }
                Genre.SHI, Genre.CI -> {
                    if (clauses.size == 1) {
                        addCandidate(clauses, sentence.index)
                    } else {
                        // 相邻两句组成一联/一个短语组
                        for (i in 0 until clauses.size - 1) {
                            addCandidate(listOf(clauses[i], clauses[i + 1]), sentence.index)
                        }
                        // 短句整句（如“转朱阁，低绮户，照无眠”）
                        addCandidate(clauses, sentence.index)
                    }
                    clauses.forEach { clause ->
                        if (clause.length >= 5) {
                            addCandidate(listOf(clause), sentence.index)
                        }
                    }
                }
            }
        }
        return candidates
    }

    private fun scoreCandidate(candidate: Candidate, context: ScoreContext): Double {
        var score = 0.0
        val length = candidate.length

        // 句长分：过短、过长均降权
        score += when (length) {
            in 8..18 -> 4.0
            in 6..22 -> 2.5
            in 4..26 -> 1.0
            else -> -3.0
        }

        // 两句结构：对仗工整优先
        if (candidate.clauses.size == 2) {
            val firstLength = candidate.clauses[0].length
            val secondLength = candidate.clauses[1].length
            when {
                firstLength == secondLength && firstLength >= 4 -> score += 1.6
                abs(firstLength - secondLength) <= 1 -> score += 0.6
            }
        } else if (candidate.clauses.size > 2) {
            score += 0.4
        }

        // 意象 / 情感词
        val keywordHits = HIGHLIGHT_KEYWORDS.count { candidate.clean.contains(it) }
        score += minOf(keywordHits, 4) * 0.8

        // 虚词密度：降低散文、议论句权重
        val functionCount = candidate.clean.count { it in PROSE_FUNCTION_CHARS }
        val functionDensity = functionCount.toFloat() / length.coerceAtLeast(1)
        score -= minOf(functionDensity * 8.0, 3.0)

        // 虚词收尾（也、矣、焉、哉、耳）略降权
        val lastChar = candidate.clean.lastOrNull()
        if (lastChar != null && lastChar in "也矣焉哉耳") {
            score -= 1.0
        }

        // 叠字/重复度过高（如“莫、莫、莫”）降权
        val distinctRatio = candidate.clean.toSet().size.toFloat() / length.coerceAtLeast(1)
        if (distinctRatio < 0.5f) {
            score -= 2.0
        }

        // 位置分
        score += positionScore(candidate, context)

        return score
    }

    private fun positionScore(candidate: Candidate, context: ScoreContext): Double {
        val sentenceCount = context.sentenceCount
        if (sentenceCount <= 1) return 0.5

        val idx = candidate.sentenceIndex
        val ratio = idx.toDouble() / (sentenceCount - 1)

        return when (context.genre) {
            Genre.SHI -> when {
                // 绝句：后联常为点睛之笔
                sentenceCount == 2 -> if (idx == 1) 1.0 else 0.4
                // 律诗及长诗：偏重中段（颔联、颈联）
                else -> (1.8 * (1 - abs(ratio - 0.5) * 2)).coerceAtLeast(-0.6)
            }
            Genre.CI -> {
                // 词：偏重下阕/中后段，但不独占最后一句
                val base = 1.2 * (1 - abs(ratio - 0.65) * 2)
                val headPenalty = if (idx == 0) -0.3 else 0.0
                (base + headPenalty).coerceAtLeast(-0.5)
            }
            Genre.PROSE -> {
                // 古文名句多在中后段
                (1.0 * (1 - abs(ratio - 0.7) * 2)).coerceAtLeast(-0.5)
            }
        }
    }
}
