package dev.wceng.sufei.data.model

/**
 * 用户撰写诗词的提交数据
 */
data class PoemDraft(
    val title: String,
    val content: String,
    val dynasty: String,
    val author: String,
    val tags: List<String>,
    val tuneName: String?
)
