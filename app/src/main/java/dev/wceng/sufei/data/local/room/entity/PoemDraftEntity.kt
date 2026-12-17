package dev.wceng.sufei.data.local.room.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import dev.wceng.sufei.data.model.PoemDraftItem

/**
 * 写诗草稿表：仅保存用户未正式提交的草稿作品
 */
@Entity(tableName = "poem_drafts")
data class PoemDraftEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val dynasty: String,
    val author: String,
    val tags: List<String>,
    val tuneId: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long
)

fun PoemDraftEntity.toPoemDraftItem(): PoemDraftItem {
    return PoemDraftItem(
        id = id,
        title = title,
        dynasty = dynasty,
        author = author,
        tags = tags,
        tuneId = tuneId,
        content = content,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
