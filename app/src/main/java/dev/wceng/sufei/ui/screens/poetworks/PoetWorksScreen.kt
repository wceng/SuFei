package dev.wceng.sufei.ui.screens.poetworks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import dev.wceng.sufei.R
import dev.wceng.sufei.ui.components.PoemPreviewCard
import dev.wceng.sufei.ui.components.SuFeiSearchField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoetWorksScreen(
    onBack: () -> Unit,
    onPoemClick: (String) -> Unit,
    viewModel: PoetWorksViewModel
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val poems = viewModel.poemPagingFlow.collectAsLazyPagingItems()

    var isSearchVisible by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.poet_works_title, viewModel.poetName),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        isSearchVisible = !isSearchVisible
                        if (!isSearchVisible) {
                            viewModel.onSearchQueryChange("")
                            focusManager.clearFocus()
                        }
                    }) {
                        Icon(
                            imageVector = if (isSearchVisible) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = stringResource(
                                if (isSearchVisible) R.string.action_close else R.string.action_search
                            )
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AnimatedVisibility(
                visible = isSearchVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                SuFeiSearchField(
                    value = searchQuery,
                    onValueChange = viewModel::onSearchQueryChange,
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

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (val refreshState = poems.loadState.refresh) {
                    is LoadState.Loading -> {
                        if (poems.itemCount == 0) {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        }
                    }
                    is LoadState.Error -> {
                        if (poems.itemCount == 0) {
                            TextButton(
                                onClick = { poems.retry() },
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                Text(text = stringResource(R.string.explore_load_retry))
                            }
                        }
                    }
                    is LoadState.NotLoading -> {
                        if (poems.itemCount == 0) {
                            val emptyText = if (searchQuery.isBlank()) {
                                stringResource(R.string.poet_detail_no_works)
                            } else {
                                stringResource(R.string.poet_works_search_no_results)
                            }
                            Text(
                                text = emptyText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }

                if (poems.itemCount > 0) {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalItemSpacing = 12.dp
                    ) {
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
                                item(
                                    key = "load_more",
                                    span = StaggeredGridItemSpan.FullLine
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.padding(8.dp),
                                            strokeWidth = 2.dp
                                        )
                                    }
                                }
                            }
                            is LoadState.Error -> {
                                item(
                                    key = "load_error",
                                    span = StaggeredGridItemSpan.FullLine
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        TextButton(onClick = { poems.retry() }) {
                                            Text(text = stringResource(R.string.explore_load_retry))
                                        }
                                    }
                                }
                            }
                            is LoadState.NotLoading -> {
                                if (appendState.endOfPaginationReached) {
                                    item(
                                        key = "no_more",
                                        span = StaggeredGridItemSpan.FullLine
                                    ) {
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
    }
}
