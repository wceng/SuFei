package dev.wceng.sufei.data.local.room

import androidx.room.*
import dev.wceng.sufei.data.local.room.entity.TuneEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TuneDao {
    @Query("SELECT * FROM tunes ORDER BY name ASC")
    fun getAllTunes(): Flow<List<TuneEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTunes(tunes: List<TuneEntity>)

    @Query("SELECT COUNT(*) FROM tunes")
    suspend fun getTuneCount(): Int

    @Query("SELECT * FROM tunes WHERE name = :name LIMIT 1")
    suspend fun getTuneByName(name: String): TuneEntity?

    /**
     * 在标题中查找词牌名：支持“词牌·题”“词牌（题）”“词牌 题”“词牌/别名”等格式，
     * 优先匹配最长的词牌名，避免短词牌名误匹配。
     */
    @Query("""
        SELECT * FROM tunes
        WHERE :title = name
           OR :title LIKE name || '·%'
           OR :title LIKE name || '・%'
           OR :title LIKE name || '（%'
           OR :title LIKE name || '(%'
           OR :title LIKE name || ' %'
           OR :title LIKE name || '　%'
           OR :title LIKE name || '/%'
           OR :title LIKE name || ' /%'
        ORDER BY LENGTH(name) DESC
        LIMIT 1
    """)
    suspend fun findTuneInTitle(title: String): TuneEntity?
}
