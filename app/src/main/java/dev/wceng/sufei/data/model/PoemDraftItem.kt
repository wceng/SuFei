package dev.wceng.sufei.data.model

/**
 * 写诗页面中的草稿作品
 */
data class PoemDraftItem(
    val id: Long,
    val title: String,
    val dynasty: String,
    val author: String,
    val tags: List<String>,
    val tuneId: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long
)
