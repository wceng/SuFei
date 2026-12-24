package dev.wceng.sufei.util

import dev.wceng.sufei.data.model.Poem

/**
 * 诗词热度评分工具。
 *
 * 仅依赖诗词自身字段，不访问数据库，供导入数据时写入 popularity 字段，
 * 也用于离线评估权重配置。
 */
object PoemPopularityScorer {

    /**
     * 经典合集标签 -> 分值（所有标签均需存在于项目 tags.jsonl 中，由单元测试校验）。
     *
     * 主合集取命中的最高分；次级精选每条额外 +20，合集分封顶 120，
     * 避免同时命中主合集与次级精选时被重复加权。
     */
    internal val COLLECTION_TAG_SCORES = mapOf(
        "唐诗三百首" to 100,
        "宋词三百首" to 100,
        "古诗三百首" to 100,
        "古文观止" to 70,
        "诗经" to 70,
        "宋词精选" to 20,
        "辞赋精选" to 20,
        "古诗十九首" to 20
    )

    internal val PRIMARY_COLLECTION_TAGS = setOf(
        "唐诗三百首", "宋词三百首", "古诗三百首", "古文观止", "诗经"
    )

    internal val SECONDARY_COLLECTION_TAGS = setOf(
        "宋词精选", "辞赋精选", "古诗十九首"
    )

    /**
     * 教材/必背类标签 -> 按学段分层分值。
     * 取命中标签中的最高分，每多命中一个额外 +5，封顶 60。
     */
    internal val TEXTBOOK_TAG_SCORES = mapOf(
        "小学生必背古诗70首" to 50,
        "小学生必背古诗80首" to 50,
        "小学古诗" to 40,
        "小学文言文" to 40,
        "早教古诗100首" to 40,
        "初中古诗" to 35,
        "初中文言文" to 35,
        "高中古诗" to 30,
        "高中文言文" to 30
    )

    /** 名家属顶级名家，+30 */
    internal val TOP_FAMOUS_AUTHORS = setOf(
        "李白", "杜甫", "苏轼", "辛弃疾", "李清照", "王维", "白居易", "陆游",
        "李商隐", "杜牧", "柳永", "欧阳修", "王安石", "孟浩然", "范仲淹", "陶渊明"
    )

    /** 其他常见名家，+15 */
    internal val OTHER_FAMOUS_AUTHORS = setOf(
        "王昌龄", "王之涣", "贺知章", "韩愈", "柳宗元", "岑参", "高适", "韦应物",
        "元稹", "张九龄", "温庭筠", "李贺", "曹操", "曹植", "屈原", "王勃",
        "骆宾王", "张继", "崔颢", "晏殊", "晏几道", "秦观", "周邦彦", "姜夔",
        "李煜", "文天祥", "元好问", "马致远", "关汉卿", "纳兰性德", "龚自珍",
        "郑燮", "袁枚", "杨万里", "范成大", "朱熹", "于谦", "岳飞"
    )

    internal const val COLLECTION_SCORE_CAP = 120
    internal const val SECONDARY_COLLECTION_BONUS = 20
    internal const val TEXTBOOK_SCORE_CAP = 60
    internal const val TEXTBOOK_EXTRA_BONUS = 5
    internal const val NOTES_SCORE = 5
    internal const val TRANSLATION_SCORE = 5
    internal const val INTRO_SCORE = 10
    internal const val BACKGROUND_SCORE = 5
    internal const val TOP_FAMOUS_AUTHOR_SCORE = 30
    internal const val OTHER_FAMOUS_AUTHOR_SCORE = 15

    data class ScoreBreakdown(
        val collection: Int = 0,
        val textbook: Int = 0,
        val completeness: Int = 0,
        val author: Int = 0
    ) {
        val total: Int get() = collection + textbook + completeness + author
    }

    fun evaluate(poem: Poem): ScoreBreakdown = evaluate(
        author = poem.author,
        tags = poem.tags,
        notes = poem.notes,
        translation = poem.translation,
        intro = poem.intro,
        background = poem.background
    )

    fun score(poem: Poem): Int = evaluate(poem).total

    fun evaluate(
        author: String,
        tags: List<String>,
        notes: String?,
        translation: String?,
        intro: String?,
        background: String?
    ): ScoreBreakdown {
        val primaryScore = COLLECTION_TAG_SCORES
            .filter { (tagName, _) -> tagName in PRIMARY_COLLECTION_TAGS && tagName in tags }
            .values
            .maxOrNull() ?: 0
        val secondaryBonus = tags
            .distinct()
            .count { it in SECONDARY_COLLECTION_TAGS } * SECONDARY_COLLECTION_BONUS
        val collection = (primaryScore + secondaryBonus).coerceAtMost(COLLECTION_SCORE_CAP)

        val textbookScores = TEXTBOOK_TAG_SCORES
            .filterKeys { it in tags }
            .values
            .sortedDescending()
        val textbook = if (textbookScores.isEmpty()) {
            0
        } else {
            (textbookScores.first() + (textbookScores.size - 1) * TEXTBOOK_EXTRA_BONUS)
                .coerceAtMost(TEXTBOOK_SCORE_CAP)
        }

        var completeness = 0
        if (!notes.isNullOrBlank()) completeness += NOTES_SCORE
        if (!translation.isNullOrBlank()) completeness += TRANSLATION_SCORE
        if (!intro.isNullOrBlank()) completeness += INTRO_SCORE
        if (!background.isNullOrBlank()) completeness += BACKGROUND_SCORE

        val authorScore = when (author) {
            in TOP_FAMOUS_AUTHORS -> TOP_FAMOUS_AUTHOR_SCORE
            in OTHER_FAMOUS_AUTHORS -> OTHER_FAMOUS_AUTHOR_SCORE
            else -> 0
        }

        return ScoreBreakdown(
            collection = collection,
            textbook = textbook,
            completeness = completeness,
            author = authorScore
        )
    }
}
