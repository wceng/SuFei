package dev.wceng.sufei.data.local.room.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 浏览足迹/历史 数据库实体类
 */
@Entity(
    tableName = "reading_history",
    indices = [Index(value = ["poemId"], unique = true)]
)
data class ReadingHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val poemId: String,
    val visitedTimestamp: Long
)
