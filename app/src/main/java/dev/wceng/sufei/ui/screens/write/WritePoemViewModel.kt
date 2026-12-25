package dev.wceng.sufei.ui.screens.write

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.wceng.sufei.R
import dev.wceng.sufei.data.model.PoemDraft
import dev.wceng.sufei.data.model.PoemDraftItem
import dev.wceng.sufei.data.repository.PoemDraftRepository
import dev.wceng.sufei.data.repository.PoemRepository
import dev.wceng.sufei.data.repository.UserPreferencesRepository
import dev.wceng.sufei.ui.navigation.WritePoem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 撰写诗词页 ViewModel：保存 = 创作诗写入 poems 表 + DataStore 登记创作标记
 */
@HiltViewModel(assistedFactory = WritePoemViewModel.Factory::class)
class WritePoemViewModel @AssistedInject constructor(
    private val poemRepository: PoemRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val poemDraftRepository: PoemDraftRepository,
    @Assisted route: WritePoem
) : ViewModel() {

    private val poemId: String? = route.poemId

    /** 是否处于修改已有诗词状态；编辑模式下不写入或读取草稿箱 */
    val isEditMode: Boolean = poemId != null

    private val _isLoading = MutableStateFlow(poemId != null)
    val isLoading = _isLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    /** 编辑模式下的原始诗词数据；新增模式为 null */
    private val _editingPoem = MutableStateFlow<EditingPoem?>(null)
    val editingPoem = _editingPoem.asStateFlow()

    /** 当前页面正在编辑的标题、朝代、作者、标签，用于随草稿持久化 */
    private val _metadata = MutableStateFlow(DraftMetadata())
    val metadata = _metadata.asStateFlow()

    /** 当前页面绑定的草稿 ID；null 表示未绑定草稿 */
    private val _activeDraftId = MutableStateFlow<Long?>(null)
    val activeDraftId = _activeDraftId.asStateFlow()

    /** 正式保存成功后，页面退出时不再重新写入草稿 */
    private var hasSavedPoem = false

    val drafts: StateFlow<List<PoemDraftItem>> = poemDraftRepository.getAllDrafts()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val draftCount: StateFlow<Int> = poemDraftRepository.getDraftCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    private val _events = Channel<SavePoemEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** 数据库中的全部标签（供保存抽屉搜索） */
    val allTags: StateFlow<List<String>> = poemRepository.getAllTags()
        .map { tags -> tags.map { it.name } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        if (poemId != null) loadPoem(poemId)
    }

    /** 加载待编辑的诗词 */
    private fun loadPoem(poemId: String) {
        viewModelScope.launch {
            try {
                val poem = poemRepository.getUserPoemById(poemId).firstOrNull()?.poem
                if (poem != null) {
                    _editingPoem.value = EditingPoem(
                        id = poem.id,
                        title = poem.title,
                        dynasty = poem.dynasty,
                        author = poem.author,
                        tags = poem.tags,
                        tuneName = poem.tune,
                        content = poem.content
                    )
                    _metadata.value = DraftMetadata(
                        title = poem.title,
                        dynasty = poem.dynasty,
                        author = poem.author,
                        tags = poem.tags
                    )
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun savePoem(draft: PoemDraft) {
        if (_isSaving.value) return
        if (draft.content.isBlank()) {
            viewModelScope.launch {
                _events.send(SavePoemEvent.Failure(R.string.write_poem_incomplete_content))
            }
            return
        }
        _metadata.value = DraftMetadata(
            title = draft.title,
            dynasty = draft.dynasty,
            author = draft.author,
            tags = draft.tags
        )
        _isSaving.value = true
        viewModelScope.launch {
            try {
                val editing = _editingPoem.value
                val id: String
                if (editing != null) {
                    poemRepository.updateUserPoem(editing.id, draft)
                    id = editing.id
                    _editingPoem.value = editing.copy(
                        title = draft.title,
                        dynasty = draft.dynasty,
                        author = draft.author,
                        tags = draft.tags,
                        tuneName = draft.tuneName,
                        content = draft.content
                    )
                } else {
                    id = poemRepository.saveUserPoem(draft)
                    try {
                        userPreferencesRepository.addUserPoem(id)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // DataStore 登记失败时回滚已写入的诗词，避免残留孤儿数据
                        poemRepository.deleteUserPoem(id)
                        throw e
                    }
                }
                val activeDraftId = _activeDraftId.value
                if (activeDraftId != null) {
                    try {
                        poemDraftRepository.deleteDraft(activeDraftId)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // 草稿清理失败不影响正式保存结果
                    }
                    _activeDraftId.value = null
                }
                hasSavedPoem = true
                _events.send(SavePoemEvent.Success(id))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.send(SavePoemEvent.Failure(R.string.write_poem_save_failed))
            } finally {
                _isSaving.value = false
            }
        }
    }

    /**
     * 切换词牌前保存草稿：有文字时，已绑定草稿则更新原草稿，否则新建一条草稿。
     * 切换后与旧草稿解绑，新词牌下写的内容会作为新草稿保存，
     * 如果新词牌下没有写内容，则原草稿保持不变。
     */
    fun saveDraftBeforeTuneSwitch(tuneId: String, content: String, hasContent: Boolean) {
        if (isEditMode || hasSavedPoem) return
        poemDraftRepository.enqueueDraftWrite {
            val metadata = _metadata.value
            val draftId = _activeDraftId.value
            if (hasContent) {
                if (draftId != null) {
                    poemDraftRepository.updateDraft(
                        id = draftId,
                        title = metadata.title,
                        dynasty = metadata.dynasty,
                        author = metadata.author,
                        tags = metadata.tags,
                        tuneId = tuneId,
                        content = content
                    )
                } else {
                    poemDraftRepository.insertDraft(
                        title = metadata.title,
                        dynasty = metadata.dynasty,
                        author = metadata.author,
                        tags = metadata.tags,
                        tuneId = tuneId,
                        content = content
                    )
                }
            }
            // 无论当前是否有内容，切换词牌后都解除旧草稿绑定，
            // 避免旧草稿绑定残留导致新词牌内容覆盖原草稿
            _activeDraftId.value = null
            if (draftId != null) {
                _metadata.value = DraftMetadata()
            }
        }
    }

    /** 保存抽屉中正在填写的作品信息实时同步到当前草稿元数据 */
    fun updateMetadata(title: String, dynasty: String, author: String, tags: List<String>) {
        _metadata.value = DraftMetadata(
            title = title,
            dynasty = dynasty,
            author = author,
            tags = tags
        )
    }

    /** 直接删除指定草稿；若删除的是当前绑定的草稿则解除绑定 */
    fun deleteDraft(draftId: Long) {
        poemDraftRepository.enqueueDraftWrite {
            poemDraftRepository.deleteDraft(draftId)
            if (_activeDraftId.value == draftId) {
                _activeDraftId.value = null
            }
        }
    }

    /**
     * 从草稿箱切换到另一条草稿：
     * 若当前页面已绑定草稿且有内容，先把当前修改保存回原草稿，再绑定新草稿。
     */
    fun switchToDraft(
        draft: PoemDraftItem,
        previousTuneId: String,
        previousContent: String,
        previousHasContent: Boolean
    ) {
        if (isEditMode) return
        val previousDraftId = _activeDraftId.value
        // 当前已是该草稿时不重新绑定，避免重新加载旧的草稿快照覆盖页面上的修改
        if (previousDraftId == draft.id) return
        val previousMetadata = _metadata.value
        _activeDraftId.value = draft.id
        _metadata.value = DraftMetadata(
            title = draft.title,
            dynasty = draft.dynasty,
            author = draft.author,
            tags = draft.tags
        )
        if (previousHasContent) {
            poemDraftRepository.enqueueDraftWrite {
                if (previousDraftId != null) {
                    poemDraftRepository.updateDraft(
                        id = previousDraftId,
                        title = previousMetadata.title,
                        dynasty = previousMetadata.dynasty,
                        author = previousMetadata.author,
                        tags = previousMetadata.tags,
                        tuneId = previousTuneId,
                        content = previousContent
                    )
                } else {
                    // 未绑定草稿的新写内容在切换草稿前也先存入草稿箱，避免丢失
                    poemDraftRepository.insertDraft(
                        title = previousMetadata.title,
                        dynasty = previousMetadata.dynasty,
                        author = previousMetadata.author,
                        tags = previousMetadata.tags,
                        tuneId = previousTuneId,
                        content = previousContent
                    )
                }
            }
        }
    }

    /**
     * 写诗页面暂停或退出时保存/更新草稿：
     * - 已绑定草稿则更新原草稿；
     * - 未绑定且有正文文字则新建草稿并绑定，后续暂停/退出会更新同一条。
     * 空内容不处理，避免切换词牌后的空页面覆盖原草稿。
     */
    fun saveDraftOnPause(tuneId: String, content: String, hasContent: Boolean) {
        if (isEditMode || !hasContent || hasSavedPoem) return
        poemDraftRepository.enqueueDraftWrite {
            val metadata = _metadata.value
            val draftId = _activeDraftId.value
            if (draftId != null) {
                poemDraftRepository.updateDraft(
                    id = draftId,
                    title = metadata.title,
                    dynasty = metadata.dynasty,
                    author = metadata.author,
                    tags = metadata.tags,
                    tuneId = tuneId,
                    content = content
                )
            } else {
                val newId = poemDraftRepository.insertDraft(
                    title = metadata.title,
                    dynasty = metadata.dynasty,
                    author = metadata.author,
                    tags = metadata.tags,
                    tuneId = tuneId,
                    content = content
                )
                _activeDraftId.value = newId
            }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(route: WritePoem): WritePoemViewModel
    }
}

data class DraftMetadata(
    val title: String = "",
    val dynasty: String = "",
    val author: String = "",
    val tags: List<String> = emptyList()
)

data class EditingPoem(
    val id: String,
    val title: String,
    val dynasty: String,
    val author: String,
    val tags: List<String>,
    val tuneName: String?,
    val content: String
)

sealed interface SavePoemEvent {
    data class Success(val poemId: String) : SavePoemEvent
    data class Failure(val messageRes: Int) : SavePoemEvent
}
