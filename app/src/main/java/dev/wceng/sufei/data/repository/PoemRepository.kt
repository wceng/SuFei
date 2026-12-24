package dev.wceng.sufei.data.repository

import dev.wceng.sufei.data.model.Poet
import dev.wceng.sufei.data.model.Poem
import dev.wceng.sufei.data.model.PoemDraft
import dev.wceng.sufei.data.model.SearchResult
import dev.wceng.sufei.data.model.Tag
import dev.wceng.sufei.data.model.Tune
import androidx.paging.PagingData
import dev.wceng.sufei.data.model.UserPoem
import kotlinx.coroutines.flow.Flow

interface PoemRepository {
    /**
     * 获取所有诗词 (带实时偏好状态)
     */
    fun getAllUserPoems(limit: Int = 50): Flow<List<UserPoem>>

    /**
     * 根据 ID 获取单首诗词 (带实时偏好状态)
     */
    fun getUserPoemById(id: String): Flow<UserPoem?>

    /**
     * 搜索诗词，支持朝代和标签过滤
     */
    fun searchUserPoems(
        query: String, 
        dynasty: String? = null, 
        tag: String? = null,
        tune: String? = null,
        limit: Int = 50
    ): Flow<List<UserPoem>>

    /**
     * 混合搜索：返回诗人和诗词的流
     */
    fun searchAll(
        query: String,
        dynasty: String? = null,
        tag: String? = null,
        tune: String? = null,
        limit: Int = 50
    ): Flow<SearchResult>

    /**
     * 分页搜索诗词（供万卷页使用），结果与当前用户偏好（收藏、繁简）实时合并
     */
    fun searchPoemsPaging(
        query: String,
        dynasty: String? = null,
        tag: String? = null,
        tune: String? = null
    ): Flow<PagingData<UserPoem>>

    /**
     * 获取高质量随机诗词
     */
    fun getRandomUserPoem(): Flow<UserPoem?>

    /**
     * 获取一系列高质量随机诗词
     */
    fun getRandomUserPoems(limit: Int = 10): Flow<List<UserPoem>>

    /**
     * 获取收藏的诗词
     */
    fun getFavoriteUserPoems(): Flow<List<UserPoem>>

    /**
     * 保存用户创作的诗词（写入 poems 表），返回诗词 ID
     */
    suspend fun saveUserPoem(draft: PoemDraft): String

    /**
     * 更新用户创作的诗词
     */
    suspend fun updateUserPoem(id: String, draft: PoemDraft)

    /**
     * 删除诗词（用于保存失败时回滚）
     */
    suspend fun deleteUserPoem(id: String)

    /**
     * 获取用户创作的诗词（创作时间戳复用 favoritedTimestamp 字段）
     */
    fun getUserCreatedPoems(): Flow<List<UserPoem>>

    /**
     * 获取所有标签
     */
    fun getAllTags(): Flow<List<Tag>>

    /**
     * 获取所有词牌
     */
    fun getAllTunes(): Flow<List<Tune>>

    /**
     * 根据诗词标题（或已有词牌字段）查找数据库中的词牌及其描述，
     * 返回结果已按当前繁简偏好转换。找不到或没有描述时返回 null。
     */
    suspend fun findTuneByTitle(title: String, tuneName: String? = null): Tune?

    /**
     * 搜索诗人
     */
    fun searchPoets(query: String): Flow<List<Poet>>

    /**
     * 根据诗人名查询诗人 ID
     */
    suspend fun getPoetIdByName(name: String): String?

    /**
     * 根据 ID 获取诗人详情
     */
    fun getPoetById(id: String): Flow<Poet?>

    /**
     * 获取指定诗人的所有作品
     */
    fun getPoemsByPoet(authorName: String): Flow<List<UserPoem>>

    /**
     * 分页获取指定诗人的作品，支持按关键词过滤标题/正文
     */
    fun getPoemsByPoetPaging(
        authorName: String,
        query: String = ""
    ): Flow<PagingData<UserPoem>>

    /**
     * 设置待固定的诗词 ID（用户点击 Pin 后写入内存，不持久化）
     */
    fun setPendingWidgetPoem(poemId: String)

    /**
     * 解析 widget 实例对应的诗词 ID（Widget provideGlance 时调用）
     */
    suspend fun resolveWidgetPoemId(appWidgetId: Int): String?

    /**
     * 获取足迹/阅读历史诗词列表 (按阅读时间降序)
     */
    fun getReadingHistoryUserPoems(limit: Int = 200): Flow<List<UserPoem>>

    /**
     * 记录/更新诗词查阅足迹
     */
    suspend fun recordPoemVisit(poemId: String)

    /**
     * 删除单条足迹记录
     */
    suspend fun deleteReadingHistory(poemId: String)

    /**
     * 清空全部足迹记录
     */
    suspend fun clearAllReadingHistory()
}
