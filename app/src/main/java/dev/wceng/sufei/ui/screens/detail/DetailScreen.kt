package dev.wceng.sufei.ui.screens.detail

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.wceng.sufei.R
import dev.wceng.sufei.data.model.Poem
import dev.wceng.sufei.data.model.Tune
import dev.wceng.sufei.data.model.UserPoem
import dev.wceng.sufei.data.model.UserPreferences
import dev.wceng.sufei.ui.theme.FeihongColor
import dev.wceng.sufei.ui.theme.SuFeiTheme
import dev.wceng.sufei.util.extractVerses
import dev.wceng.sufei.util.splitVerses
import dev.wceng.sufei.widget.BedsidePoemWidget
import dev.wceng.sufei.widget.BedsidePoemWidgetReceiver
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(
    onBack: () -> Unit,
    onPoetClick: (String) -> Unit,
    onTagClick: (String) -> Unit,
    onDynastyClick: (String) -> Unit,
    viewModel: DetailViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    val isTtsPlaying by viewModel.isTtsPlaying.collectAsState()
    val currentSentenceIndex by viewModel.currentSentenceIndex.collectAsState()
    val tuneInfo by viewModel.tuneInfo.collectAsState()

    val errorPoemNotFound = stringResource(R.string.error_poem_not_found)

    DisposableEffect(viewModel) {
        onDispose {
            viewModel.stopTts()
        }
    }

    // 收集 ViewModel 发射的诗人 ID 并跳转
    LaunchedEffect(viewModel) {
        viewModel.poetIdFlow.collect { poetId ->
            onPoetClick(poetId)
        }
    }

    DetailContent(
        uiState = uiState,
        isTtsPlaying = isTtsPlaying,
        currentSentenceIndex = currentSentenceIndex,
        tuneInfo = tuneInfo,
        onBack = onBack,
        onPoetClick = { poetName ->
            viewModel.navigateToPoetByName(poetName)
        },
        onTagClick = onTagClick,
        onDynastyClick = onDynastyClick,
        onPinToWidget = {
            viewModel.pinToWidget()
            scope.launch {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    GlanceAppWidgetManager(context)
                        .setWidgetPreviews(BedsidePoemWidgetReceiver::class)
                }
                GlanceAppWidgetManager(context).requestPinGlanceAppWidget(
                    receiver = BedsidePoemWidgetReceiver::class.java,
                    preview = BedsidePoemWidget(),
                    previewState = DpSize(250.dp, 180.dp)
                )
            }
        },
        onFavoriteToggle = { isFavorite ->
            viewModel.toggleFavorite(isFavorite)
        },
        onTtsToggle = { sentences ->
            viewModel.toggleTts(sentences)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailContent(
    uiState: DetailUiState,
    isTtsPlaying: Boolean,
    currentSentenceIndex: Int?,
    tuneInfo: Tune?,
    onBack: () -> Unit,
    onPoetClick: (String) -> Unit,
    onTagClick: (String) -> Unit,
    onDynastyClick: (String) -> Unit,
    onPinToWidget: () -> Unit,
    onFavoriteToggle: (Boolean) -> Unit,
    onTtsToggle: (List<String>) -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (uiState is DetailUiState.Success) {
                        val userPoem = uiState.userPoem
                        val poem = userPoem.poem
                        val actionTtsStop = stringResource(R.string.action_tts_stop)
                        val actionTtsStart = stringResource(R.string.action_tts_start)
                        IconButton(onClick = {
                            val paragraphs = poem.content.split("\n")
                            val verses = paragraphs.flatMap { p -> splitVerses(p) }
                            val ttsSentences = listOf(poem.title, poem.dynasty, poem.author) + verses
                            onTtsToggle(ttsSentences)
                        }) {
                            Icon(
                                imageVector = if (isTtsPlaying) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isTtsPlaying) actionTtsStop else actionTtsStart,
                                tint = if (isTtsPlaying) MaterialTheme.colorScheme.primary else LocalContentColor.current
                            )
                        }
                        IconButton(onClick = onPinToWidget) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = stringResource(R.string.action_pin_widget)
                            )
                        }
                        IconButton(onClick = { onFavoriteToggle(!userPoem.isFavorite) }) {
                            Icon(
                                imageVector = if (userPoem.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = stringResource(R.string.action_favorite),
                                tint = if (userPoem.isFavorite) FeihongColor else LocalContentColor.current
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState) {
                is DetailUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is DetailUiState.Success -> {
                    PoemReader(
                        userPoem = uiState.userPoem,
                        onPoetClick = onPoetClick,
                        onTagClick = onTagClick,
                        onDynastyClick = onDynastyClick,
                        userPreferences = uiState.userPreferences,
                        currentSentenceIndex = currentSentenceIndex,
                        tuneInfo = tuneInfo
                    )
                }
                is DetailUiState.Error -> {
                    Text(
                        text = stringResource(uiState.messageRes),
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PoemReader(
    userPoem: UserPoem,
    onPoetClick: (String) -> Unit,
    onTagClick: (String) -> Unit,
    onDynastyClick: (String) -> Unit,
    userPreferences: UserPreferences,
    currentSentenceIndex: Int?,
    tuneInfo: Tune?,
    modifier: Modifier = Modifier
) {
    val poem = userPoem.poem
    var showTuneDialog by rememberSaveable { mutableStateOf(false) }
    val tuneRange: IntRange? = remember(poem.title, tuneInfo?.name) {
        val tuneName = tuneInfo?.name
        if (tuneName.isNullOrEmpty()) {
            null
        } else {
            val start = poem.title.indexOf(tuneName)
            if (start >= 0) start until (start + tuneName.length) else null
        }
    }
    val titleText = buildAnnotatedString {
        val range = tuneRange
        if (range == null) {
            append(poem.title)
        } else {
            append(poem.title.substring(0, range.first))
            withLink(
                LinkAnnotation.Clickable(
                    tag = "tune_info",
                    linkInteractionListener = { showTuneDialog = true }
                )
            ) {
                withStyle(
                    SpanStyle(
                        color = MaterialTheme.colorScheme.primary,
                        textDecoration = TextDecoration.Underline
                    )
                ) {
                    append(poem.title.substring(range.first, range.last + 1))
                }
            }
            append(poem.title.substring(range.last + 1))
        }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 标题（存在对应词牌时，仅词牌部分可点击）
        Text(
            text = titleText,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = (20 * userPreferences.fontSizeMultiplier).sp,
                letterSpacing = 2.sp,
                color = if (currentSentenceIndex == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 朝代作者
        Row {
            Text(
                text = poem.dynasty,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = if (currentSentenceIndex == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    fontSize = (14 * userPreferences.fontSizeMultiplier).sp
                ),
                modifier = Modifier.clickable { onDynastyClick(poem.dynasty) }
            )
            Text(
                text = " · ",
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    fontSize = (14 * userPreferences.fontSizeMultiplier).sp
                )
            )
            Text(
                text = poem.author,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = if (currentSentenceIndex == 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    fontSize = (14 * userPreferences.fontSizeMultiplier).sp
                ),
                modifier = Modifier.clickable { onPoetClick(poem.author) }
            )
        }

        // 标签展示 (TagCloud)
        if (poem.tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                poem.tags.forEach { tag ->
                    SuggestionChip(
                        onClick = { onTagClick(tag) },
                        label = {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (11 * userPreferences.fontSizeMultiplier).sp
                                )
                            )
                        },
                        border = SuggestionChipDefaults.suggestionChipBorder(
                            enabled = true,
                            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)
                        ),
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            labelColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        // --- 生命周期感知选择 ---
        val lifecycleOwner = LocalLifecycleOwner.current
        val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
        val isSelectionEnabled = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

        if (isSelectionEnabled) {
            SelectionContainer {
                PoemBody(poem.content, userPreferences, currentSentenceIndex)
            }
        } else {
            PoemBody(poem.content, userPreferences, currentSentenceIndex)
        }
        
        if (!poem.notes.isNullOrBlank() || !poem.translation.isNullOrBlank() || !poem.intro.isNullOrBlank() || !poem.background.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(64.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(32.dp))
            
            InterpretationSection(title = stringResource(R.string.interpretation_notes), content = poem.notes, fontSizeMultiplier = userPreferences.fontSizeMultiplier, lineHeightMultiplier = userPreferences.lineHeightMultiplier, isSelectionEnabled = isSelectionEnabled)
            InterpretationSection(title = stringResource(R.string.interpretation_translation), content = poem.translation, fontSizeMultiplier = userPreferences.fontSizeMultiplier, lineHeightMultiplier = userPreferences.lineHeightMultiplier, isSelectionEnabled = isSelectionEnabled)
            InterpretationSection(title = stringResource(R.string.interpretation_analysis), content = poem.intro, fontSizeMultiplier = userPreferences.fontSizeMultiplier, lineHeightMultiplier = userPreferences.lineHeightMultiplier, isSelectionEnabled = isSelectionEnabled)
            InterpretationSection(title = stringResource(R.string.interpretation_background), content = poem.background, fontSizeMultiplier = userPreferences.fontSizeMultiplier, lineHeightMultiplier = userPreferences.lineHeightMultiplier, isSelectionEnabled = isSelectionEnabled)
        }

        Spacer(modifier = Modifier.height(64.dp))
    }

    if (showTuneDialog && tuneInfo != null) {
        val tune = tuneInfo
        AlertDialog(
            onDismissRequest = { showTuneDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.tune_dialog_title, tune.name),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                SelectionContainer {
                    Text(
                        text = tune.description.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showTuneDialog = false }) {
                    Text(text = stringResource(R.string.action_close))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PoemBody(content: String, userPreferences: UserPreferences, currentSentenceIndex: Int?) {
    // 过滤空行，避免空白段落产生多余间距
    val paragraphs = content.split("\n").filter { it.isNotBlank() }
    var globalVerseIndex = 3 // 从 3 开始，因为 0:标题, 1:朝代, 2:作者
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        paragraphs.forEachIndexed { index, paragraph ->
            // 段（阙）之间留出比句内行距更大的空白，形成明显分隔
            if (index > 0) {
                Spacer(modifier = Modifier.height((28 * userPreferences.lineHeightMultiplier).dp))
            }
            FlowRow(
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.spacedBy((12 * userPreferences.lineHeightMultiplier).dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val verses = extractVerses(paragraph)
                verses.forEach { verse ->
                    val isHighlight = currentSentenceIndex == globalVerseIndex
                    Text(
                        text = verse.trim(),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = if (isHighlight) FontWeight.Normal else FontWeight.Light,
                            fontSize = (18 * userPreferences.fontSizeMultiplier).sp,
                            lineHeight = (32 * userPreferences.lineHeightMultiplier).sp,
                            letterSpacing = 2.sp,
                            color = if (isHighlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                        ),
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    globalVerseIndex++
                }
            }
        }
    }
}


@Composable
fun InterpretationSection(
    title: String,
    content: String?,
    fontSizeMultiplier: Float,
    lineHeightMultiplier: Float,
    isSelectionEnabled: Boolean = true
) {
    if (content.isNullOrBlank()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = (16 * fontSizeMultiplier).sp
            )
        )
        Spacer(modifier = Modifier.height(12.dp))
        val contentText: @Composable () -> Unit = {
            Text(
                text = content,
                style = MaterialTheme.typography.bodyLarge.copy(
                    lineHeight = (24 * fontSizeMultiplier * lineHeightMultiplier).sp,
                    fontSize = (14 * fontSizeMultiplier).sp
                )
            )
        }
        // 仅正文内容可选中复制，标题不可选
        if (isSelectionEnabled) {
            SelectionContainer {
                contentText()
            }
        } else {
            contentText()
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DetailContentPreview() {
    SuFeiTheme {
        DetailContent(
            uiState = DetailUiState.Success(
                userPoem = UserPoem(
                    poem = Poem(
                        id = "uuid",
                        sourceUrl = "",
                        title = "望月怀远",
                        author = "张九龄",
                        dynasty = "唐代",
                        content = "海上生明月，天涯共此时。\n\n情人怨遥夜，竟夕起相思。",
                        notes = "怀远：怀念远方的亲人。",
                        translation = "辽阔无边的大海上升起一轮明月...",
                        background = "这是创作背景...",
                        tags = listOf("唐诗三百首", "五言绝句", "月亮"),
                    ),
                    isFavorite = false
                ),
                userPreferences = UserPreferences(fontSizeMultiplier = 1.0f, lineHeightMultiplier = 1.0f)
            ),
            isTtsPlaying = false,
            currentSentenceIndex = null,
            tuneInfo = null,
            onBack = {},
            onPoetClick = {},
            onTagClick = {},
            onDynastyClick = {},
            onPinToWidget = {},
            onFavoriteToggle = {},
            onTtsToggle = {}
        )
    }
}
