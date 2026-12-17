package dev.wceng.sufei.data.local.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import dev.wceng.sufei.data.local.room.entity.PoemDraftEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PoemDraftDao {
    @Query("SELECT * FROM poem_drafts ORDER BY updatedAt DESC")
    fun getAllDrafts(): Flow<List<PoemDraftEntity>>

    @Query("SELECT COUNT(*) FROM poem_drafts")
    fun getDraftCount(): Flow<Int>

    @Query("SELECT * FROM poem_drafts WHERE id = :id")
    suspend fun getDraftById(id: Long): PoemDraftEntity?

    @Insert
    suspend fun insertDraft(draft: PoemDraftEntity): Long

    @Update
    suspend fun updateDraft(draft: PoemDraftEntity)

    @Query("DELETE FROM poem_drafts WHERE id = :id")
    suspend fun deleteDraftById(id: Long)
}
