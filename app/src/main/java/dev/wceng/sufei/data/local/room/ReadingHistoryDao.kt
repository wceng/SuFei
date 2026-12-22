package dev.wceng.sufei.data.local.room

import androidx.room.*
import dev.wceng.sufei.data.local.room.entity.ReadingHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingHistoryDao {
    @Query("SELECT * FROM reading_history ORDER BY visitedTimestamp DESC LIMIT :limit")
    fun getReadingHistory(limit: Int = 200): Flow<List<ReadingHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateHistory(history: ReadingHistoryEntity)

    @Query("SELECT * FROM reading_history WHERE poemId = :poemId LIMIT 1")
    suspend fun getHistoryByPoemId(poemId: String): ReadingHistoryEntity?

    @Query("DELETE FROM reading_history WHERE poemId = :poemId")
    suspend fun deleteByPoemId(poemId: String)

    @Query("DELETE FROM reading_history")
    suspend fun clearAll()
}
