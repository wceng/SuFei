package dev.wceng.sufei.ui.screens.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import dev.wceng.sufei.R
import dev.wceng.sufei.data.model.Poem
import dev.wceng.sufei.data.model.Poet
import dev.wceng.sufei.data.model.Tag
import dev.wceng.sufei.data.model.Tune
import dev.wceng.sufei.data.model.UserPoem
import dev.wceng.sufei.ui.components.PoemPreviewCard
import dev.wceng.sufei.ui.components.PoetPreviewCard
import dev.wceng.sufei.ui.components.SuFeiSearchField
import dev.wceng.sufei.ui.theme.SuFeiTheme
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class DrawerType {
    TAG, TUNE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onPoemClick: (String) -> Unit,
    onPoetClick: (String) -> Unit,
    viewModel: ExploreViewModel = hiltViewModel()
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val poets by viewModel.poets.collectAsState()
    val poems = viewModel.poemPagingFlow.collectAsLazyPagingItems()
    val selectedDynasty by viewModel.selectedDynasty.collectAsState()
    val selectedTag by viewModel.selectedTag.collectAsState()
    val selectedTune by viewModel.selectedTune.collectAsState()
    val recommendedTags by viewModel.recommendedTags.collectAsState()
    val recommendedTunes by viewModel.recommendedTunes.collectAsState()

    val allTags by viewModel.allTags.collectAsState()
    val allTunes by viewModel.allTunes.collectAsState()
    val drawerSearchQuery by viewModel.drawerSearchQuery.collectAsState()

    var showDrawer by remember { mutableStateOf(false) }
    var drawerType by remember { mutableStateOf(DrawerType.TAG) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {
        ExploreContent(
            searchQuery = searchQuery,
            onSearchQueryChange = viewModel::onSearchQueryChange,
            selectedDynasty = selectedDynasty,
            onDynastySelect = viewModel::onDynastySelect,
            selectedTag = selectedTag,
            onTagSelect = viewModel::onTagSelect,
            selectedTune = selectedTune,
            onTuneSelect = viewModel::onTuneSelect,
            recommendedTags = recommendedTags,
            recommendedTunes = recommendedTunes,
            poets = poets,
            poems = poems,
            onPoemClick = onPoemClick,
            onPoetClick = onPoetClick,
            onAllTagsClick = {
                drawerType = DrawerType.TAG
                showDrawer = true
            },
            onAllTunesClick = {
                drawerType = DrawerType.TUNE
                showDrawer = true
            },
        )

        if (showDrawer) {
            ModalBottomSheet(
                onDismissRequest = {
                    showDrawer = false
                    viewModel.onDrawerSearchQueryChange("")
                },
                sheetState = sheetState,
            ) {
                ExploreDrawerContent(
                    title = if (drawerType == DrawerType.TAG) stringResource(R.string.explore_tags_plaza) else stringResource(R.string.explore_tunes_plaza),
                    query = drawerSearchQuery,
                    onQueryChange = viewModel::onDrawerSearchQueryChange,
                    items = if (drawerType == DrawerType.TAG) allTags else allTunes,
                    selectedItem = if (drawerType == DrawerType.TAG) selectedTag else selectedTune,
                    onItemClick = { item ->
                        if (drawerType == DrawerType.TAG) {
                            viewModel.onTagSelect(if (selectedTag == item) null else item)
                        } else {
                            viewModel.onTuneSelect(if (selectedTune == item) null else item)
                        }
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            showDrawer = false
                            viewModel.onDrawerSearchQueryChange("")
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreDrawerContent(
    title: String,
    query: String,
    onQueryChange: (String) -> Unit,
    items: List<String>,
    selectedItem: String?,
    onItemClick: (String) -> Unit
) {
    val chunkedItems = remember(items) { items.chunked(50) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(vertical = 8.dp)
        )

        SuFeiSearchField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.padding(vertical = 8.dp),
            placeholder = stringResource(R.string.explore_search_placeholder)
        )

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(chunkedItems) { chunk ->
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    chunk.forEach { item ->
                        FilterChip(
                            selected = selectedItem == item,
                            onClick = { onItemClick(item) },
                            label = { Text(text = item) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreContent(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedDynasty: String?,
    onDynastySelect: (String?) -> Unit,
    selectedTag: String?,
    onTagSelect: (String?) -> Unit,
    selectedTune: String?,
    onTuneSelect: (String?) -> Unit,
    recommendedTags: List<Tag>,
    recommendedTunes: List<Tune>,
    poets: List<Poet>,
    poems: LazyPagingItems<UserPoem>,
    onPoemClick: (String) -> Unit,
    onPoetClick: (String) -> Unit,
    onAllTagsClick: () -> Unit,
    onAllTunesClick: () -> Unit,
) {
    val dynasties = stringArrayResource(R.array.dynasties).toList()

    val dynastyListState = rememberLazyListState()
    val tuneListState = rememberLazyListState()
    val tagListState = rememberLazyListState()

    // 定义滚动行为
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    LaunchedEffect(selectedDynasty) {
        selectedDynasty?.let { name ->
            val index = dynasties.indexOf(name)
            if (index >= 0) dynastyListState.animateScrollToItem(index)
        }
    }
    LaunchedEffect(selectedTune, recommendedTunes) {
        selectedTune?.let { name ->
            val index = recommendedTunes.indexOfFirst { it.name == name }
            if (index >= 0) tuneListState.animateScrollToItem(index)
        }
    }
    LaunchedEffect(selectedTag, recommendedTags) {
        selectedTag?.let { name ->
            val index = recommendedTags.indexOfFirst { it.name == name }
            if (index >= 0) tagListState.animateScrollToItem(index)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
    ) {
        // 固定搜索框
        SearchBar(
            inputField = {
                SearchBarDefaults.InputField(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onSearch = { },
                    expanded = false,
                    onExpandedChange = { },
                    placeholder = { Text(stringResource(R.string.explore_main_search_placeholder)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = null)
                            }
                        }
                    }
                )
            },
            expanded = false,
            onExpandedChange = { },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            content = { }
        )

        // 标签栏容器：位移 + 渐变消失
        Box(
            modifier = Modifier
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val height = placeable.height
                    if (scrollBehavior.state.heightOffsetLimit != -height.toFloat()) {
                        scrollBehavior.state.heightOffsetLimit = -height.toFloat()
                    }
                    
                    val currentHeight = (height + scrollBehavior.state.heightOffset).roundToInt()
                    layout(placeable.width, currentHeight) {
                        placeable.placeRelative(0, scrollBehavior.state.heightOffset.roundToInt())
                    }
                }
                .graphicsLayer {
                    // 计算透明度：1.0 -> 0.0
                    val limit = scrollBehavior.state.heightOffsetLimit
                    alpha = if (limit != 0f) {
                        (1f - (scrollBehavior.state.heightOffset / limit)).coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                }
                .clipToBounds()
        ) {
            Column {
                FilterRow(
                    items = dynasties,
                    selected = selectedDynasty,
                    onSelect = onDynastySelect,
                    state = dynastyListState
                )
                FilterRowWithMore(
                    items = recommendedTunes.map { it.name },
                    selected = selectedTune,
                    onSelect = onTuneSelect,
                    onMore = onAllTunesClick,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    state = tuneListState
                )
                FilterRowWithMore(
                    items = recommendedTags.map { it.name },
                    selected = selectedTag,
                    onSelect = onTagSelect,
                    onMore = onAllTagsClick,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    state = tagListState
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalItemSpacing = 12.dp
        ) {
            if (poets.isNotEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    SectionTitle(stringResource(R.string.explore_section_poet))
                }
                items(poets, key = { "poet_${it.id}" }) { poet ->
                    PoetPreviewCard(poet = poet, onClick = { onPoetClick(poet.id) })
                }
            }

            when (val refreshState = poems.loadState.refresh) {
                is LoadState.Loading -> {
                    if (poems.itemCount == 0) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                }
                is LoadState.Error -> {
                    if (poems.itemCount == 0) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            ExploreLoadErrorFooter(onRetry = { poems.retry() })
                        }
                    }
                }
                is LoadState.NotLoading -> Unit
            }

            if (poems.itemCount > 0) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    SectionTitle(stringResource(R.string.explore_section_poem))
                }
                items(
                    count = poems.itemCount,
                    key = poems.itemKey { poem -> "poem_${poem.poem.id}" }
                ) { index ->
                    val userPoem = poems[index]
                    if (userPoem != null) {
                        PoemPreviewCard(
                            userPoem = userPoem,
                            onClick = { onPoemClick(userPoem.poem.id) }
                        )
                    }
                }

                when (val appendState = poems.loadState.append) {
                    is LoadState.Loading -> {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }
                    }
                    is LoadState.Error -> {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            ExploreLoadErrorFooter(onRetry = { poems.retry() })
                        }
                    }
                    is LoadState.NotLoading -> {
                        if (appendState.endOfPaginationReached) {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                Text(
                                    text = stringResource(R.string.explore_no_more),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FilterRow(
    items: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit,
    state: LazyListState
) {
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(items) { _, item ->
            FilterChip(
                selected = selected == item,
                onClick = { onSelect(if (selected == item) null else item) },
                label = { Text(text = item) }
            )
        }
    }
}

@Composable
fun FilterRowWithMore(
    items: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit,
    onMore: () -> Unit,
    containerColor: Color,
    state: LazyListState
) {
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(items) { _, item ->
            FilterChip(
                selected = selected == item,
                onClick = { onSelect(if (selected == item) null else item) },
                label = { Text(text = item) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = containerColor
                )
            )
        }
        item {
            IconButton(onClick = onMore, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.MoreHoriz,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ExploreLoadErrorFooter(onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        TextButton(onClick = onRetry) {
            Text(text = stringResource(R.string.explore_load_retry))
        }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier
            .padding(vertical = 8.dp)
            .fillMaxWidth()
    )
}

@Preview(showBackground = true)
@Composable
fun ExploreContentPreview() {
    SuFeiTheme {
        val samplePoems = remember {
            flowOf(
                PagingData.from(
                    listOf(
                        UserPoem(
                            poem = Poem(
                                id = "1",
                                sourceUrl = "",
                                title = "静夜思",
                                author = "李白",
                                dynasty = "唐代",
                                content = "床前明月光...",
                                tags = listOf()
                            ),
                            isFavorite = false
                        )
                    )
                )
            )
        }
        ExploreContent(
            searchQuery = "李白",
            onSearchQueryChange = {},
            selectedDynasty = "唐代",
            onDynastySelect = {},
            selectedTag = "送别",
            onTagSelect = {},
            selectedTune = "浣溪沙",
            onTuneSelect = {},
            recommendedTags = listOf(Tag("送别")),
            recommendedTunes = listOf(Tune("浣溪沙")),
            poets = listOf(Poet(id = "1", name = "李白", dynasty = "唐代", lifetime = "诗仙李白...")),
            poems = samplePoems.collectAsLazyPagingItems(),
            onPoemClick = {},
            onPoetClick = {},
            onAllTagsClick = {},
            onAllTunesClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ExploreDrawerContentPreview() {
    SuFeiTheme {
        ExploreDrawerContent(
            title = "所有标签",
            query = "",
            onQueryChange = {},
            items = listOf(
                "唐诗三百首", "宋词三百首", "古诗三百首", "送别", "思乡",
                "山水", "边塞", "咏物", "抒情", "爱情",
                "爱国", "哲理", "闺怨", "豪放", "婉约"
            ),
            selectedItem = "送别",
            onItemClick = {}
        )
    }
}
