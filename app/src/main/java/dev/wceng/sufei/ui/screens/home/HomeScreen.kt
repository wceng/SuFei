package dev.wceng.sufei.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.wceng.sufei.R
import dev.wceng.sufei.data.model.UserPoem
import dev.wceng.sufei.ui.components.DraggableCard
import dev.wceng.sufei.ui.components.PoemCardArtwork
import dev.wceng.sufei.ui.share.PoemShareHelper
import dev.wceng.sufei.ui.theme.FeihongColor
import dev.wceng.sufei.ui.theme.LocalAppFontFamily
import dev.wceng.sufei.util.PoemExtractor
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onPoemClick: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when (val state = uiState) {
            is HomeUiState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            is HomeUiState.Success -> {
                HomeContent(
                    userPoems = state.userPoems,
                    onPoemClick = { onPoemClick(it) },
                    onFavoriteToggle = { id, isFav -> viewModel.toggleFavorite(id, isFav) },
                    onSwiped = { viewModel.onCardSwiped() }
                )
            }

            is HomeUiState.Error -> {
                Text(
                    text = stringResource(state.messageRes),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun HomeContent(
    userPoems: List<UserPoem>,
    onPoemClick: (String) -> Unit,
    onFavoriteToggle: (String, Boolean) -> Unit,
    onSwiped: () -> Unit
) {
    val context = LocalContext.current
    // 获取当前顶层诗词用于按钮逻辑
    val currentPoem = userPoems.firstOrNull()
    val coroutineScope = rememberCoroutineScope()
    var isSharing by remember { mutableStateOf(false) }
    val colorScheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val appFontFamily = LocalAppFontFamily.current
    val shareImageSource = stringResource(R.string.share_image_source)

    Box(modifier = Modifier.fillMaxSize()) {
        // 卡片堆叠层
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 120.dp, top = 60.dp), // 留出下方按钮空间
            contentAlignment = Alignment.Center
        ) {
            if (userPoems.isEmpty()) {
                CircularProgressIndicator()
            } else {
                // 反向遍历以确保第一张在最上面
                userPoems.asReversed().forEachIndexed { index, userPoem ->
                    val isTopCard = index == userPoems.size - 1

                    val cardModifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 48.dp)

                    if (isTopCard) {
                        DraggableCard(
                            item = userPoem,
                            onSwiped = { _, _ -> onSwiped() },
                            modifier = cardModifier
                        ) {
                            PoemCardContent(userPoem, onClick = { onPoemClick(userPoem.poem.id) })
                        }
                    } else {
                        // 底层卡片：略微缩小或偏移以增加层次感 (可选)
                        Box(modifier = cardModifier) {
                            PoemCardContent(userPoem, onClick = {})
                        }
                    }
                }
            }
        }

        // 底部操作栏（始终绑定顶层卡片）
        if (currentPoem != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 48.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 分享
                val displayLines =
                    remember(currentPoem) { PoemExtractor.extractHighlight(currentPoem.poem) }
                val actionShare = stringResource(R.string.action_share)
                val sharePoemTitle = stringResource(R.string.share_poem_title)
                val shareFromApp = stringResource(R.string.share_from_app)
                val shareFormat = stringResource(R.string.share_content_format)

                IconButton(
                    enabled = !isSharing,
                    onClick = {
                        if (isSharing) return@IconButton
                        isSharing = true
                        coroutineScope.launch {
                            try {
                                val shared = PoemShareHelper.shareCardImage(
                                    context = context,
                                    poem = currentPoem.poem,
                                    displayLines = displayLines,
                                    colorScheme = colorScheme,
                                    typography = typography,
                                    fontFamily = appFontFamily,
                                    sourceText = shareImageSource,
                                    chooserTitle = sharePoemTitle
                                )
                                if (!shared) {
                                    PoemShareHelper.sharePoemText(
                                        context = context,
                                        poem = currentPoem.poem,
                                        displayLines = displayLines,
                                        chooserTitle = sharePoemTitle,
                                        fromApp = shareFromApp,
                                        format = shareFormat
                                    )
                                }
                            } finally {
                                isSharing = false
                            }
                        }
                    }
                ) {
                    if (isSharing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = actionShare,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }
                }

                // 收藏
                IconButton(onClick = {
                    onFavoriteToggle(
                        currentPoem.poem.id,
                        !currentPoem.isFavorite
                    )
                }) {
                    Icon(
                        imageVector = if (currentPoem.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = stringResource(R.string.action_favorite),
                        tint = if (currentPoem.isFavorite) FeihongColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = 0.4f
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun PoemCardContent(
    userPoem: UserPoem,
    onClick: () -> Unit
) {
    val poem = userPoem.poem
    val displayLines = remember(poem) { PoemExtractor.extractHighlight(poem) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 2.dp,
        shadowElevation = 0.5.dp
    ) {
        PoemCardArtwork(
            poem = poem,
            displayLines = displayLines
        )
    }
}
