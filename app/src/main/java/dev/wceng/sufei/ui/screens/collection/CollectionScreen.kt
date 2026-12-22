package dev.wceng.sufei.ui.screens.collection

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.wceng.sufei.R
import dev.wceng.sufei.data.model.Poem
import dev.wceng.sufei.data.model.UserPoem
import dev.wceng.sufei.domain.model.GroupedUserPoem
import dev.wceng.sufei.ui.components.SuFeiSearchField
import dev.wceng.sufei.ui.components.SwipeAction
import dev.wceng.sufei.ui.components.SwipeActionsRow
import dev.wceng.sufei.ui.navigation.NavigationResult
import dev.wceng.sufei.ui.theme.LocalAppFontFamily
import dev.wceng.sufei.ui.theme.SuFeiTheme
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

@Composable
fun CollectionScreen(
    onPoemClick: (String) -> Unit,
    onWritePoemClick: () -> Unit,
    onEditPoemClick: (String) -> Unit,
    navigationResults: StateFlow<NavigationResult?>,
    onNavigationResultConsumed: () -> NavigationResult?,
    viewModel: CollectionViewModel = hiltViewModel()
) {
    val displayedGroups by viewModel.displayedGroups.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val removedFavoriteMsg = stringResource(R.string.snackbar_removed_favorite)
    val undoLabel = stringResource(R.string.snackbar_undo)
    val savedMessage = stringResource(R.string.write_poem_save_success)
    val viewLabel = stringResource(R.string.action_view)

    // 处理从写诗页返回的保存结果：切到「创作」并显示可“查看”的提示
    LaunchedEffect(Unit) {
        navigationResults.filterNotNull().collect { result ->
            onNavigationResultConsumed()
            when (result) {
                is NavigationResult.PoemSaved -> {
                    viewModel.onCategorySelected(CollectionCategory.CREATED)
                    val snackbarResult = snackbarHostState.showSnackbar(
                        message = savedMessage,
                        actionLabel = viewLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (snackbarResult == SnackbarResult.ActionPerformed) {
                        onPoemClick(result.poemId)
                    }
                }
            }
        }
    }

    CollectionContent(
        displayedGroups = displayedGroups,
        selectedCategory = selectedCategory,
        onCategorySelected = viewModel::onCategorySelected,
        searchQuery = searchQuery,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        snackbarHostState = snackbarHostState,
        onPoemClick = onPoemClick,
        onWritePoemClick = onWritePoemClick,
        onEditPoem = onEditPoemClick,
        onDeletePoem = viewModel::deleteCreatedPoem,
        onDeleteHistory = viewModel::deleteHistoryPoem,
        onClearHistory = viewModel::clearAllHistory,
        onToggleFavorite = { id, isFav ->
            viewModel.toggleFavorite(id, isFav)
            if (!isFav) {
                scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = removedFavoriteMsg,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.toggleFavorite(id, true)
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CollectionContent(
    displayedGroups: List<GroupedUserPoem>,
    selectedCategory: CollectionCategory,
    onCategorySelected: (CollectionCategory) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    snackbarHostState: SnackbarHostState,
    onPoemClick: (String) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onWritePoemClick: () -> Unit,
    onEditPoem: (String) -> Unit,
    onDeletePoem: (String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    var isSearchVisible by rememberSaveable { mutableStateOf(false) }
    // 同一时间仅允许一行处于滑动展开状态
    var openedItemId by rememberSaveable { mutableStateOf<String?>(null) }
    // 待确认删除的创作诗词
    var poemPendingDelete by remember { mutableStateOf<UserPoem?>(null) }
    // 确认清空全部足迹
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(selectedCategory) {
        openedItemId = null
    }

    val listState = rememberLazyListState()
    // 滚动方向控制悬浮栏显隐：比较相邻滚动位置（条目索引 + 条内偏移），
    // 上滑（内容向下滚动）隐藏，下滑/静止/刚进入时显示
    var lastIndex by remember(listState) { mutableIntStateOf(listState.firstVisibleItemIndex) }
    var lastOffset by remember(listState) { mutableIntStateOf(listState.firstVisibleItemScrollOffset) }
    val isFabVisible by remember(listState) {
        derivedStateOf {
            val currentIndex = listState.firstVisibleItemIndex
            val currentOffset = listState.firstVisibleItemScrollOffset
            val scrollingDown = if (currentIndex == lastIndex) {
                currentOffset > lastOffset
            } else {
                currentIndex > lastIndex
            }
            lastIndex = currentIndex
            lastOffset = currentOffset
            !scrollingDown
        }
    }

    Scaffold(
        floatingActionButton = {
            // 显隐动画：显示时上滑进入，隐藏时下滑退出
            AnimatedVisibility(
                visible = isFabVisible,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                CollectionFloatingBar(
                    selectedCategory = selectedCategory,
                    onCategorySelected = onCategorySelected
                )
            }
        },
        // material3 1.4 中 FAB 定位类型为 FabPosition（旧名 FloatingActionButtonPosition 已移除）
        floatingActionButtonPosition = FabPosition.Center,
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Text(stringResource(R.string.tab_collection), fontWeight = FontWeight.Bold) 
                },
                actions = {
                    if (selectedCategory == CollectionCategory.HISTORY) {
                        IconButton(onClick = { showClearHistoryDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = stringResource(R.string.collection_clear_history)
                            )
                        }
                    }
                    IconButton(onClick = { 
                        isSearchVisible = !isSearchVisible
                        if (!isSearchVisible) {
                            onSearchQueryChange("")
                            focusManager.clearFocus()
                        }
                    }) {
                        Icon(
                            imageVector = if (isSearchVisible) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = stringResource(if (isSearchVisible) R.string.action_close else R.string.action_search)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(
                    visible = isSearchVisible,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    SuFeiSearchField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .focusRequester(focusRequester),
                        placeholder = stringResource(R.string.explore_main_search_placeholder)
                    )

                    LaunchedEffect(isSearchVisible) {
                        if (isSearchVisible) {
                            focusRequester.requestFocus()
                        }
                    }
                }

                if (displayedGroups.isEmpty()) {
                    val isEmptyCollection = searchQuery.isEmpty()
                    EmptyCollectionState(
                        title = if (isEmptyCollection) {
                            if (selectedCategory == CollectionCategory.HISTORY)
                                stringResource(R.string.empty_history_title)
                            else
                                stringResource(R.string.empty_collection_title)
                        } else
                            stringResource(R.string.collection_search_no_results),
                        subtitle = if (isEmptyCollection) {
                            if (selectedCategory == CollectionCategory.HISTORY)
                                stringResource(R.string.empty_history_subtitle)
                            else
                                stringResource(R.string.empty_collection_subtitle)
                        } else
                            "",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        displayedGroups.forEach { group ->
                            stickyHeader(key = group.dateLabel) {
                                DateHeader(
                                    dateLabel = group.dateLabel,
                                    modifier = Modifier.animateItem()
                                )
                            }
                            items(group.poems, key = { it.poem.id }) { userPoem ->
                                val swipeActions = when (selectedCategory) {
                                    CollectionCategory.FAVORITES -> listOf(
                                        SwipeAction(
                                            label = stringResource(R.string.action_remove_favorite),
                                            icon = Icons.Default.FavoriteBorder,
                                            onClick = { onToggleFavorite(userPoem.poem.id, false) },
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                    CollectionCategory.CREATED -> listOf(
                                        SwipeAction(
                                            label = stringResource(R.string.action_edit),
                                            icon = Icons.Default.Edit,
                                            onClick = { onEditPoem(userPoem.poem.id) },
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        SwipeAction(
                                            label = stringResource(R.string.action_delete),
                                            icon = Icons.Default.Delete,
                                            onClick = { poemPendingDelete = userPoem },
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    )
                                    CollectionCategory.HISTORY -> listOf(
                                        SwipeAction(
                                            label = stringResource(R.string.action_delete),
                                            icon = Icons.Default.Delete,
                                            onClick = { onDeleteHistory(userPoem.poem.id) },
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    )
                                }
                                SwipeActionsRow(
                                    actions = swipeActions,
                                    modifier = Modifier.animateItem(),
                                    isOpen = openedItemId == userPoem.poem.id,
                                    onOpenChanged = { open ->
                                        if (open) {
                                            openedItemId = userPoem.poem.id
                                        } else if (openedItemId == userPoem.poem.id) {
                                            openedItemId = null
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    FavoritePoemItem(
                                        modifier = Modifier,
                                        userPoem = userPoem,
                                        onClick = { onPoemClick(userPoem.poem.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 右下角撰写悬浮按钮：仅在选中「创作」时显示
            AnimatedVisibility(
                visible = selectedCategory == CollectionCategory.CREATED && isFabVisible,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                ExtendedFloatingActionButton(
                    onClick = onWritePoemClick,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null
                        )
                    },
                    text = {
                        Text(
                            text = stringResource(R.string.action_write_poem),
                            fontFamily = LocalAppFontFamily.current,
                            fontWeight = FontWeight.Medium
                        )
                    }
                )
            }
        }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.collection_clear_history_title),
                    fontFamily = LocalAppFontFamily.current,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.collection_clear_history_message),
                    fontFamily = LocalAppFontFamily.current
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearHistoryDialog = false
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_clear),
                        color = MaterialTheme.colorScheme.error,
                        fontFamily = LocalAppFontFamily.current
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        fontFamily = LocalAppFontFamily.current
                    )
                }
            }
        )
    }

    poemPendingDelete?.let { pending ->
        AlertDialog(
            onDismissRequest = { poemPendingDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.collection_delete_poem_title),
                    fontFamily = LocalAppFontFamily.current,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.collection_delete_poem_message, pending.poem.title),
                    fontFamily = LocalAppFontFamily.current
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePoem(pending.poem.id)
                        poemPendingDelete = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                        fontFamily = LocalAppFontFamily.current
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { poemPendingDelete = null }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        fontFamily = LocalAppFontFamily.current
                    )
                }
            }
        )
    }
}

@Composable
fun DateHeader(
    dateLabel: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(vertical = 8.dp)
        )
    }
}

@Composable
fun FavoritePoemItem(
    modifier: Modifier,
    userPoem: UserPoem,
    onClick: () -> Unit
) {
    val poem = userPoem.poem
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = poem.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = "${poem.dynasty} · ${poem.author}",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.padding(vertical = 4.dp)
            )
            Text(
                text = poem.content.replace("\n", " "),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 底部居中悬浮的类别切换栏：收藏 / 创作 / 足迹
 */
@Composable
fun CollectionFloatingBar(
    selectedCategory: CollectionCategory,
    onCategorySelected: (CollectionCategory) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        border = BorderStroke(
            0.5.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryTabButton(
                label = stringResource(R.string.action_favorite),
                selected = selectedCategory == CollectionCategory.FAVORITES,
                onClick = { onCategorySelected(CollectionCategory.FAVORITES) }
            )
            CategoryTabButton(
                label = stringResource(R.string.collection_tab_user_created),
                selected = selectedCategory == CollectionCategory.CREATED,
                onClick = { onCategorySelected(CollectionCategory.CREATED) }
            )
            CategoryTabButton(
                label = stringResource(R.string.collection_tab_history),
                selected = selectedCategory == CollectionCategory.HISTORY,
                onClick = { onCategorySelected(CollectionCategory.HISTORY) }
            )
        }
    }
}

/** 类别切换按钮：选中高亮 */
@Composable
fun CategoryTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun EmptyCollectionState(
    title: String = stringResource(R.string.empty_collection_title),
    subtitle: String = stringResource(R.string.empty_collection_subtitle),
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                )
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CollectionContentPreview() {
    SuFeiTheme {
        CollectionContent(
            displayedGroups = listOf(
                GroupedUserPoem(
                    dateLabel = "7月8日",
                    poems = listOf(
                        UserPoem(
                            poem = Poem(
                                id = "1",
                                sourceUrl = "",
                                title = "春晓",
                                author = "孟浩然",
                                dynasty = "唐",
                                content = "春眠不觉晓，处处闻啼鸟。\n夜来风雨声，花落知多少。",
                                tags = listOf()
                            ),
                            isFavorite = true,
                            favoritedTimestamp = System.currentTimeMillis()
                        )
                    )
                )
            ),
            selectedCategory = CollectionCategory.FAVORITES,
            onCategorySelected = {},
            searchQuery = "",
            onSearchQueryChange = {},
            snackbarHostState = remember { SnackbarHostState() },
            onPoemClick = {},
            onToggleFavorite = { _, _ -> },
            onWritePoemClick = {},
            onEditPoem = {},
            onDeletePoem = {},
            onDeleteHistory = {},
            onClearHistory = {}
        )
    }
}
