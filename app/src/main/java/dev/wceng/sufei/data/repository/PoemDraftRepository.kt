package dev.wceng.sufei.data.repository

import dev.wceng.sufei.data.local.room.PoemDraftDao
import dev.wceng.sufei.data.local.room.entity.PoemDraftEntity
import dev.wceng.sufei.data.local.room.entity.toPoemDraftItem
import dev.wceng.sufei.data.model.PoemDraftItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 写诗草稿仓库
 */
@Singleton
class PoemDraftRepository @Inject constructor(
    private val poemDraftDao: PoemDraftDao
) {
    /** 用于页面暂停/退出等场景的后台草稿写入，避免依赖 ViewModel 生命周期 */
    private val writeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** 串行写队列，保证连续保存/更新草稿时按调用顺序执行，避免重复插入 */
    private val writeQueue = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        writeScope.launch {
            for (action in writeQueue) {
                try {
                    action()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // 单次写入失败不影响后续草稿写入
                }
            }
        }
    }

    /** 将草稿写入任务加入串行队列，由仓库后台作用域执行 */
    fun enqueueDraftWrite(action: suspend () -> Unit) {
        writeQueue.trySend(action)
    }

    fun getAllDrafts(): Flow<List<PoemDraftItem>> {
        return poemDraftDao.getAllDrafts().map { entities ->
            entities.map { it.toPoemDraftItem() }
        }
    }

    fun getDraftCount(): Flow<Int> = poemDraftDao.getDraftCount()

    suspend fun insertDraft(
        title: String,
        dynasty: String,
        author: String,
        tags: List<String>,
        tuneId: String,
        content: String
    ): Long {
        val now = System.currentTimeMillis()
        return poemDraftDao.insertDraft(
            PoemDraftEntity(
                title = title,
                dynasty = dynasty,
                author = author,
                tags = tags,
                tuneId = tuneId,
                content = content,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateDraft(
        id: Long,
        title: String,
        dynasty: String,
        author: String,
        tags: List<String>,
        tuneId: String,
        content: String
    ) {
        val existing = poemDraftDao.getDraftById(id) ?: return
        poemDraftDao.updateDraft(
            existing.copy(
                title = title,
                dynasty = dynasty,
                author = author,
                tags = tags,
                tuneId = tuneId,
                content = content,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteDraft(id: Long) {
        poemDraftDao.deleteDraftById(id)
    }
}
