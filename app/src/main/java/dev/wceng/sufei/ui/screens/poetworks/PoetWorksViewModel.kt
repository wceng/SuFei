package dev.wceng.sufei.ui.screens.poetworks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.wceng.sufei.data.model.UserPoem
import dev.wceng.sufei.data.repository.PoemRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = PoetWorksViewModel.Factory::class)
class PoetWorksViewModel @AssistedInject constructor(
    @Assisted val poetName: String,
    private val poemRepository: PoemRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    /** 当前诗人的作品分页流，按搜索词实时过滤 */
    val poemPagingFlow: Flow<PagingData<UserPoem>> =
        _searchQuery
            .debounce(200)
            .distinctUntilChanged()
            .flatMapLatest { query ->
                poemRepository.getPoemsByPoetPaging(poetName, query)
            }
            .cachedIn(viewModelScope)

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    @AssistedFactory
    interface Factory {
        fun create(poetName: String): PoetWorksViewModel
    }
}
