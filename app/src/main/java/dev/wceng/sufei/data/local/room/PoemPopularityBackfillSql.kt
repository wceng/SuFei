package dev.wceng.sufei.data.local.room

import dev.wceng.sufei.util.PoemPopularityScorer

/**
 * 根据 [PoemPopularityScorer] 的配置动态生成历史数据 popularity 回填 SQL，
 * 保证迁移回填逻辑与 Kotlin 评分规则使用同一份标签/权重配置。
 */
internal fun buildPoemPopularityBackfillSql(): String {
    val collectionExpr = buildCollectionExpr()
    val textbookExpr = buildTextbookExpr()
    val completenessExpr = buildCompletenessExpr()
    val authorExpr = buildAuthorExpr()
    return "UPDATE poems SET popularity = " +
        "($collectionExpr) + ($textbookExpr) + ($completenessExpr) + ($authorExpr)"
}

private fun buildCollectionExpr(): String {
    val primaryEntries = PoemPopularityScorer.COLLECTION_TAG_SCORES
        .filterKeys { it in PoemPopularityScorer.PRIMARY_COLLECTION_TAGS }
    val primaryByScore = primaryEntries.entries
        .groupBy({ it.value }, { it.key })
        .toSortedMap(reverseOrder())

    val primaryCase = buildString {
        append("CASE")
        primaryByScore.forEach { (score, tags) ->
            append(" WHEN ")
            append(tags.joinToString(" OR ") { tagMatchExpr(it) })
            append(" THEN ")
            append(score)
        }
        append(" ELSE 0 END")
    }

    val secondaryCount = PoemPopularityScorer.SECONDARY_COLLECTION_TAGS
        .sorted()
        .joinToString(" + ") { "CASE WHEN ${tagMatchExpr(it)} THEN 1 ELSE 0 END" }

    return "MIN(${PoemPopularityScorer.COLLECTION_SCORE_CAP}, " +
        "($primaryCase) + ($secondaryCount) * ${PoemPopularityScorer.SECONDARY_COLLECTION_BONUS})"
}

private fun buildTextbookExpr(): String {
    val textbook = PoemPopularityScorer.TEXTBOOK_TAG_SCORES
    val byScore = textbook.entries
        .groupBy({ it.value }, { it.key })
        .toSortedMap(reverseOrder())

    val maxCase = buildString {
        append("CASE")
        byScore.forEach { (score, tags) ->
            append(" WHEN ")
            append(tags.joinToString(" OR ") { tagMatchExpr(it) })
            append(" THEN ")
            append(score)
        }
        append(" ELSE 0 END")
    }
    val countExpr = "(" + textbook.keys.joinToString(" + ") {
        "CASE WHEN ${tagMatchExpr(it)} THEN 1 ELSE 0 END"
    } + ")"

    return "CASE WHEN $countExpr = 0 THEN 0 ELSE " +
        "MIN(${PoemPopularityScorer.TEXTBOOK_SCORE_CAP}, " +
        "($maxCase) + ($countExpr - 1) * ${PoemPopularityScorer.TEXTBOOK_EXTRA_BONUS}) END"
}

private fun buildCompletenessExpr(): String {
    val parts = listOf(
        nonBlankScoreExpr("notes", PoemPopularityScorer.NOTES_SCORE),
        nonBlankScoreExpr("translation", PoemPopularityScorer.TRANSLATION_SCORE),
        nonBlankScoreExpr("intro", PoemPopularityScorer.INTRO_SCORE),
        nonBlankScoreExpr("background", PoemPopularityScorer.BACKGROUND_SCORE)
    )
    return parts.joinToString(" + ")
}

private fun buildAuthorExpr(): String {
    val top = PoemPopularityScorer.TOP_FAMOUS_AUTHORS
        .sorted()
        .joinToString(", ") { sqlLiteral(it) }
    val others = PoemPopularityScorer.OTHER_FAMOUS_AUTHORS
        .filterNot { it in PoemPopularityScorer.TOP_FAMOUS_AUTHORS }
        .sorted()
        .joinToString(", ") { sqlLiteral(it) }
    return "CASE WHEN author IN ($top) THEN ${PoemPopularityScorer.TOP_FAMOUS_AUTHOR_SCORE} " +
        "WHEN author IN ($others) THEN ${PoemPopularityScorer.OTHER_FAMOUS_AUTHOR_SCORE} " +
        "ELSE 0 END"
}

/**
 * 标签在数据库中以 JSON 数组字符串保存，使用 instr 精确匹配带引号的完整标签，
 * 避免子串误匹配与 LIKE 通配符问题。
 */
private fun tagMatchExpr(tag: String): String = "instr(tags, ${sqlLiteral("\"$tag\"")}) > 0"

private fun nonBlankScoreExpr(column: String, score: Int): String {
    val cleaned = "TRIM(REPLACE(REPLACE(REPLACE(REPLACE($column, char(10), ''), char(13), ''), char(9), ''), ' ', ''))"
    return "CASE WHEN $column IS NOT NULL AND $cleaned != '' THEN $score ELSE 0 END"
}

private fun sqlLiteral(value: String): String = "'${value.replace("'", "''")}'"
