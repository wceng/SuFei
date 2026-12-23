package dev.wceng.sufei.util

fun cleanPoemContent(content: String): String {
    var result = content
    // 使用 Unicode 编码支持 () 和 （）
    val open = "\\u0028\\uFF08"
    val close = "\\u0029\\uFF09"
    val regex = Regex("[$open][^$open$close]*[$close]")
    
    var prev: String
    do {
        prev = result
        result = result.replace(regex, "")
    } while (result != prev)

    return result.trim()
}

fun String.cleanTitle(): String {
    return if (this.contains("/")) {
        this.substringBefore("/").trim()
    } else {
        this
    }
}

fun String.cleanAuthor(): String {
    return this.replace(Regex("\\s+撰\\s*$"), "").trim()
}

fun String.cleanDescription(): String {
    return this.replace("▲", "").trim()
}

private const val CLOSING_PUNCTUATION = "”’」』》）】〕〗〙〛"

/**
 * 在标点后切分句子，但紧跟在标点后的右引号/右括号归属前一句，
 * 避免出现下一行以 "”" 开头的情况（如：曰：“天下无马！”）。
 */
private val VERSE_SPLIT_REGEX = Regex(
    "(?<=[，。！？；][$CLOSING_PUNCTUATION]{0,6})(?![，。！？；$CLOSING_PUNCTUATION])"
)

/**
 * 将一段文本按句切分，保证右引号、右括号始终跟随前一句。
 */
fun splitVerses(text: String): List<String> {
    val rawSegments = text.split(VERSE_SPLIT_REGEX)
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    // 兜底：若因异常空格等原因导致闭合标点落在句首，将其归回上一句
    val merged = mutableListOf<String>()
    for (segment in rawSegments) {
        val closingCount = segment.takeWhile { it in CLOSING_PUNCTUATION }.length
        if (closingCount > 0 && merged.isNotEmpty()) {
            merged[merged.lastIndex] = merged.last() + segment.take(closingCount)
            val rest = segment.drop(closingCount).trim()
            if (rest.isNotEmpty()) merged.add(rest)
        } else {
            merged.add(segment)
        }
    }
    return merged
}

fun extractVerses(content: String): List<String> {
    return content.split("\n").flatMap { paragraph ->
        splitVerses(paragraph)
    }
}
