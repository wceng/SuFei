package dev.wceng.sufei.ui.screens.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.wceng.sufei.data.model.Poet
import dev.wceng.sufei.data.model.Tag
import dev.wceng.sufei.data.model.Tune
import dev.wceng.sufei.data.model.UserPoem
import dev.wceng.sufei.data.repository.PoemRepository
import dev.wceng.sufei.data.repository.UserPreferencesRepository
import dev.wceng.sufei.util.ChineseConverter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = ExploreViewModel.Factory::class)
class ExploreViewModel @AssistedInject constructor(
    @Assisted("initialQuery") private val initialQuery: String?,
    @Assisted("initialTag") private val initialTag: String?,
    @Assisted("initialTune") private val initialTune: String?,
    @Assisted("initialDynasty") private val initialDynasty: String?,
    private val poemRepository: PoemRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow(initialQuery ?: "")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedDynasty = MutableStateFlow<String?>(initialDynasty)
    val selectedDynasty = _selectedDynasty.asStateFlow()

    private val _selectedTag = MutableStateFlow(initialTag)
    val selectedTag = _selectedTag.asStateFlow()

    private val _selectedTune = MutableStateFlow(initialTune)
    val selectedTune = _selectedTune.asStateFlow()

    // 抽屉内部搜索词
    private val _drawerSearchQuery = MutableStateFlow("")
    val drawerSearchQuery = _drawerSearchQuery.asStateFlow()

    // 热门推荐（原本在 Manager 里的逻辑回归）
    private val hotTagNames = listOf(
        "唐诗三百首", "宋词三百首", "古诗三百首", "送别", "思乡",
        "山水", "边塞", "咏物", "抒情", "爱情",
        "爱国", "哲理", "闺怨", "豪放", "婉约",
    )

    val recommendedTags: StateFlow<List<Tag>> = combine(
        _selectedTag,
        userPreferencesRepository.userPreferences
    ) { selected, prefs ->
        val convertedHotNames = hotTagNames.map { ChineseConverter.convert(it, prefs.chineseVariant) }
        val top = convertedHotNames.map { Tag(it) }.toMutableList()
        if (selected != null && top.none { it.name == selected }) {
            top.add(0, Tag(selected))
        }
        top
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = hotTagNames.map { Tag(it) }
    )

    private val hotTuneNames = listOf(
        "浣溪沙", "水调歌头", "菩萨蛮", "鹧鸪天", "满江红",
        "临江仙", "蝶恋花", "西江月", "念奴娇", "减字木兰花",
        "沁园春", "点绛唇", "贺新郎", "清平乐", "虞美人",
    )

    val recommendedTunes: StateFlow<List<Tune>> = combine(
        _selectedTune,
        userPreferencesRepository.userPreferences
    ) { selected, prefs ->
        val convertedHotNames = hotTuneNames.map { ChineseConverter.convert(it, prefs.chineseVariant) }
        val top = convertedHotNames.map { Tune(it) }.toMutableList()
        if (selected != null && top.none { it.name == selected }) {
            top.add(0, Tune(selected))
        }
        top
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = hotTuneNames.map { Tune(it) }
    )

    // 所有标签/词牌数据（供抽屉展示）
    val allTags: StateFlow<List<String>> = combine(
        poemRepository.getAllTags(),
        _drawerSearchQuery.debounce(300)
    ) { tags, query ->
        tags.map { it.name }
            .filter { it.contains(query, ignoreCase = true) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allTunes: StateFlow<List<String>> = combine(
        poemRepository.getAllTunes(),
        _drawerSearchQuery.debounce(300)
    ) { tunes, query ->
        tunes.map { it.name }
            .filter { it.contains(query, ignoreCase = true) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // 诗人搜索（仅按关键词查询，单独维护列表）
    val poets: StateFlow<List<Poet>> = _searchQuery
        .debounce(200)
        .flatMapLatest { query ->
            if (query.isBlank()) {
                flowOf(emptyList())
            } else {
                poemRepository.searchPoets(query)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // 诗词分页搜索结果（Paging 3）
    val poemPagingFlow: Flow<PagingData<UserPoem>> =
        combine(_searchQuery, _selectedDynasty, _selectedTag, _selectedTune) { query, dynasty, tag, tune ->
            DataTuple(query, dynasty, tag, tune)
        }
            .debounce(200)
            .flatMapLatest { tuple ->
                poemRepository.searchPoemsPaging(
                    query = tuple.query,
                    dynasty = tuple.dynasty,
                    tag = tuple.tag,
                    tune = tuple.tune
                )
            }
            .cachedIn(viewModelScope)

    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun onDynastySelect(dynasty: String?) {
        _selectedDynasty.value = dynasty
    }

    fun onTagSelect(tag: String?) {
        _selectedTag.value = tag
    }

    fun onTuneSelect(tune: String?) {
        _selectedTune.value = tune
    }

    fun onDrawerSearchQueryChange(query: String) {
        _drawerSearchQuery.value = query
    }

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("initialQuery") initialQuery: String?,
            @Assisted("initialTag") initialTag: String?,
            @Assisted("initialTune") initialTune: String?,
            @Assisted("initialDynasty") initialDynasty: String?
        ): ExploreViewModel
    }

    private data class DataTuple(val query: String, val dynasty: String?, val tag: String?, val tune: String?)
}
