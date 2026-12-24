package dev.wceng.sufei.data.local.room

import androidx.paging.PagingSource
import androidx.room.*
import dev.wceng.sufei.data.local.room.entity.PoemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PoemDao {
    @Query("SELECT * FROM poems ORDER BY popularity DESC, id ASC LIMIT :limit")
    fun getAllPoems(limit: Int): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE id = :id")
    fun getPoemByIdFlow(id: String): Flow<PoemEntity?>

    @Query("SELECT * FROM poems WHERE id = :id")
    suspend fun getPoemById(id: String): PoemEntity?

    @Query("SELECT * FROM poems WHERE id IN (:ids)")
    fun getPoemsByIds(ids: Collection<String>): Flow<List<PoemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoems(poems: List<PoemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoem(poem: PoemEntity)

    @Query("DELETE FROM poems WHERE id = :id")
    suspend fun deletePoemById(id: String)

    @Query("SELECT COUNT(*) FROM poems")
    suspend fun getPoemCount(): Int

    @Query("""
        SELECT * FROM poems 
        WHERE (:dynasty IS NULL OR dynasty = :dynasty)
        AND (:tag IS NULL OR tags LIKE '%' || :tag || '%')
        AND (:tune IS NULL OR tune = :tune OR title LIKE '%' || :tune || '%')
        AND (title LIKE '%' || :query || '%' OR author LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%')
        ORDER BY popularity DESC, id ASC
        LIMIT :limit
    """)
    fun searchPoems(query: String, dynasty: String?, tag: String?, tune: String?, limit: Int = 50): Flow<List<PoemEntity>>

    @Query("""
        SELECT * FROM poems
        WHERE (:dynasty IS NULL OR dynasty = :dynasty)
        AND (:tag IS NULL OR tags LIKE '%' || :tag || '%')
        AND (:tune IS NULL OR tune = :tune OR title LIKE '%' || :tune || '%')
        AND (title LIKE '%' || :query || '%' OR author LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%')
        ORDER BY
            CASE
                WHEN :query = '' THEN 0
                WHEN title LIKE '%' || :query || '%' THEN 0
                WHEN author LIKE '%' || :query || '%' THEN 1
                ELSE 2
            END ASC,
            popularity DESC,
            id ASC
    """)
    fun searchPoemsPaging(
        query: String,
        dynasty: String?,
        tag: String?,
        tune: String?
    ): PagingSource<Int, PoemEntity>

    @Query("SELECT * FROM poems WHERE author = :authorName ORDER BY popularity DESC, id ASC LIMIT :limit")
    fun getPoemsByAuthor(authorName: String, limit: Int = 20): Flow<List<PoemEntity>>

    @Query("""
        SELECT * FROM poems
        WHERE author = :authorName
        AND (:query = '' OR title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%')
        ORDER BY
            CASE
                WHEN :query != '' AND title LIKE '%' || :query || '%' THEN 0
                ELSE 1
            END ASC,
            popularity DESC,
            id ASC
    """)
    fun getPoemsByAuthorPaging(
        authorName: String,
        query: String
    ): PagingSource<Int, PoemEntity>

    @Query("""
        SELECT * FROM poems 
        WHERE (
            notes IS NOT NULL AND notes != '' 
            AND translation IS NOT NULL AND translation != '' 
            AND intro IS NOT NULL AND intro != ''
        )
        OR popularity >= 120
        ORDER BY RANDOM() LIMIT :limit
    """)
    fun getHighQualityRandomPoems(limit: Int): Flow<List<PoemEntity>>
}
