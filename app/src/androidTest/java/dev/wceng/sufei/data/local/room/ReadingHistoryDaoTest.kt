package dev.wceng.sufei.data.local.room

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.wceng.sufei.data.local.room.entity.ReadingHistoryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReadingHistoryDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: ReadingHistoryDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.readingHistoryDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertOrUpdateHistory_replacesSamePoemAndOrdersByTimestampDesc() = runBlocking {
        dao.insertOrUpdateHistory(ReadingHistoryEntity(poemId = "poem-1", visitedTimestamp = 100L))
        dao.insertOrUpdateHistory(ReadingHistoryEntity(poemId = "poem-2", visitedTimestamp = 200L))
        // 再次访问 poem-1 应更新其时间戳而非新增记录
        dao.insertOrUpdateHistory(ReadingHistoryEntity(poemId = "poem-1", visitedTimestamp = 300L))

        val history = dao.getReadingHistory(10).first()

        assertEquals(2, history.size)
        assertEquals("poem-1", history[0].poemId)
        assertEquals(300L, history[0].visitedTimestamp)
        assertEquals("poem-2", history[1].poemId)
    }

    @Test
    fun deleteByPoemId_removesSingleRecord() = runBlocking {
        dao.insertOrUpdateHistory(ReadingHistoryEntity(poemId = "poem-1", visitedTimestamp = 100L))
        dao.insertOrUpdateHistory(ReadingHistoryEntity(poemId = "poem-2", visitedTimestamp = 200L))

        dao.deleteByPoemId("poem-1")

        val history = dao.getReadingHistory(10).first()
        assertEquals(listOf("poem-2"), history.map { it.poemId })
    }

    @Test
    fun clearAll_removesAllRecords() = runBlocking {
        dao.insertOrUpdateHistory(ReadingHistoryEntity(poemId = "poem-1", visitedTimestamp = 100L))
        dao.insertOrUpdateHistory(ReadingHistoryEntity(poemId = "poem-2", visitedTimestamp = 200L))

        dao.clearAll()

        assertEquals(emptyList<ReadingHistoryEntity>(), dao.getReadingHistory(10).first())
    }
}
