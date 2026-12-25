package dev.wceng.sufei.ui.screens.write

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.wceng.sufei.R
import dev.wceng.sufei.data.model.PoemDraft
import dev.wceng.sufei.data.model.PoemDraftItem
import dev.wceng.sufei.ui.components.SuFeiSearchField
import dev.wceng.sufei.ui.components.SwipeAction
import dev.wceng.sufei.ui.components.SwipeActionsRow
import dev.wceng.sufei.ui.theme.FeihongColor
import dev.wceng.sufei.ui.theme.LocalAppFontFamily
import dev.wceng.sufei.ui.theme.LocalEditorTextStyles
import dev.wceng.sufei.util.ChineseConverter
import kotlinx.coroutines.launch

// --- 数据模型 ---

data class TunePattern(
    val id: String,
    @StringRes val nameRes: Int,
    val pattern: String,
    val description: String? = null
)

val samplePatterns = listOf(
    TunePattern("五言绝句", R.string.tune_wuyan_jueju, "⊙○⊙●●，⊙●●○○。\n⊙●⊙○●，⊙○●●○。"),
    TunePattern("七言绝句", R.string.tune_qiyan_jueju, "⊙●○○⊙●●，⊙○●●●○○。\n⊙○●●⊙○●，⊙●○○●●○。"),
    TunePattern("五言律诗", R.string.tune_wuyan_lvshi, "⊙●○○●，○○●●○。\n⊙○○●●，⊙●●○○。\n⊙●○○●，○○●●○。\n⊙○○●●，⊙●●○○。"),
    TunePattern("七言律诗", R.string.tune_qiyan_lvshi, "⊙●○○⊙●●，⊙○●●●○○。\n⊙○●●⊙○●，⊙●○○●●○。\n⊙●○○⊙●●，⊙○●●●○○。\n⊙○●●⊙○●，⊙●○○●●○。"),
    TunePattern("相见欢", R.string.tune_xiangjianhuan, "⊙○⊙●○○，●○○，⊙●⊙○⊙●●○○。\n⊙⊙●，⊙⊙●，●○○，⊙●⊙○⊙●●○○。"),
    TunePattern("浣溪沙", R.string.tune_huanxisha, "⊙●○○⊙●○，⊙○⊙●●○○，⊙○⊙●●○○。\n⊙●⊙○○●●，⊙○⊙●●○○，⊙○⊙●●○○。"),
    TunePattern("卜算子", R.string.tune_busuanzi, "⊙●●○○，⊙●○○●，⊙●○○●●○，⊙●○○●。\n⊙●●○○，⊙●○○●，⊙●○○●●○，⊙●○○●。"),
    TunePattern("鹧鸪天", R.string.tune_zhegutian, "⊙●○○●●○，⊙○⊙●●○○，⊙○⊙●○○●，⊙●○○●●○。\n⊙○●，●○○，⊙○⊙●●○○，⊙○⊙●○○●，⊙●○○●●○。"),
    TunePattern("水调歌头", R.string.tune_shuidiaogetou, "⊙●●○●，⊙●●○○，⊙○⊙●⊙●，⊙●●○○，⊙●⊙○⊙●，⊙●⊙○⊙●，⊙●●○○，⊙●⊙○●，⊙●●○○。\n⊙○●，⊙●●，●○○，⊙○⊙●，⊙●⊙●●○○，⊙●⊙○⊙●，⊙●⊙○⊙●，⊙●●○○，⊙●⊙○●，⊙●●○○。")
)

sealed class GridCell {
    data class InputSlot(val pattern: Char, val index: Int) : GridCell()
}

/** 句末标点候选（循环切换顺序） */
private val punctuationOptions = listOf("，", "。", "？", "！", "；", "、")

private val punctuationChars = punctuationOptions.map { it.first() }.toSet()

/** 方圆格只允许输入文本，标点、空白等其他字符直接忽略 */
private fun Char.isDisallowedGridInput(): Boolean {
    if (isWhitespace() || this in punctuationChars) return true
    return when (Character.getType(this)) {
        Character.CONNECTOR_PUNCTUATION.toInt(),
        Character.DASH_PUNCTUATION.toInt(),
        Character.START_PUNCTUATION.toInt(),
        Character.END_PUNCTUATION.toInt(),
        Character.INITIAL_QUOTE_PUNCTUATION.toInt(),
        Character.FINAL_QUOTE_PUNCTUATION.toInt(),
        Character.OTHER_PUNCTUATION.toInt() -> true
        else -> false
    }
}

/**
 * 解析结果：rows 每行仅含输入格；defaultPuncts 与 rows 平行，记录每行的句末标点（无则 ""）；
 * rowLineIndices 记录每个格子行所属的格律样式行号，用于保存时按样式中的换行位置排版。
 */
private data class ParsedGrid(
    val rows: List<List<GridCell>>,
    val defaultPuncts: List<String>,
    val rowLineIndices: List<Int>
)

// --- 逻辑处理 ---

/**
 * 将格律字符串解析为行列表，每行对应一句诗（以句末标点切分）。
 * 格律串中的空白行会保留为空行，由编辑器渲染为“联/阙”之间的间距。
 */
private fun parsePattern(pattern: String): ParsedGrid {
    var inputIndex = 0
    val rows = mutableListOf<List<GridCell>>()
    val defaultPuncts = mutableListOf<String>()
    val rowLineIndices = mutableListOf<Int>()
    pattern.split('\n').forEachIndexed { lineIndex, line ->
        var producedRow = false
        val row = mutableListOf<GridCell>()
        var trailingPunct = ""
        for (char in line) {
            when (char) {
                '○', '●', '⊙' -> row.add(GridCell.InputSlot(char, inputIndex++))
                '，', '。', '？', '！', '；', '、' -> {
                    // 句末标点即本句终点，另起一行
                    if (row.isNotEmpty()) {
                        rows.add(row.toList())
                        defaultPuncts.add(char.toString())
                        rowLineIndices.add(lineIndex)
                        row.clear()
                        producedRow = true
                    }
                }
                else -> { /* 忽略“韵”等标记 */ }
            }
        }
        if (row.isNotEmpty()) {
            rows.add(row.toList())
            defaultPuncts.add(trailingPunct)
            rowLineIndices.add(lineIndex)
            producedRow = true
        }
        // 空白行：保留为空行，作为“联/阙”间距
        if (!producedRow) {
            rows.add(emptyList())
            defaultPuncts.add("")
            rowLineIndices.add(lineIndex)
        }
    }
    return ParsedGrid(rows, defaultPuncts, rowLineIndices)
}

private data class GridContent(
    val chars: List<String>,
    val puncts: List<String>
)

/**
 * 将已保存的诗词正文按当前格律回填到格子与句末标点中。
 * 兼容旧的逐句换行格式，以及新的按联/阙分段的离线诗词格式。
 */
private fun parseContentToGrid(grid: ParsedGrid, content: String): GridContent {
    val totalSlots = grid.rows.flatten().count { it is GridCell.InputSlot }
    val chars = MutableList(totalSlots) { "" }
    val puncts = MutableList(grid.rows.size) { "" }

    val nonEmptyRows = grid.rows.mapIndexedNotNull { rowIndex, row ->
        val slots = row.filterIsInstance<GridCell.InputSlot>()
        if (slots.isEmpty()) null else rowIndex to slots
    }

    var pos = 0
    nonEmptyRows.forEach { (rowIndex, slots) ->
        while (pos < content.length && content[pos] == '\n') pos++
        var filled = 0
        var punct = ""
        while (filled < slots.size && pos < content.length) {
            val ch = content[pos]
            if (ch == '\n') break
            if (ch in punctuationChars) {
                punct = ch.toString()
                pos++
                break
            }
            if (ch != ' ') {
                chars[slots[filled].index] = ch.toString()
            }
            filled++
            pos++
        }
        if (punct.isEmpty() && pos < content.length && content[pos] in punctuationChars) {
            punct = content[pos].toString()
            pos++
        }
        if (punct.isNotEmpty()) {
            puncts[rowIndex] = punct
        }
    }
    return GridContent(chars, puncts)
}

/**
 * 将格子与标点序列化为正文文本。
 * 直接按照格律样式中的换行位置分段，不在保存时重新计算排版。
 */
private fun buildContentText(
    grid: ParsedGrid,
    chars: List<String>,
    puncts: List<String>
): String {
    val paragraphs = mutableListOf<String>()
    val current = StringBuilder()
    var currentLineIndex: Int? = null

    grid.rows.forEachIndexed { rowIndex, line ->
        val lineIndex = grid.rowLineIndices.getOrElse(rowIndex) { 0 }
        if (line.isNotEmpty() && currentLineIndex != null && lineIndex != currentLineIndex) {
            if (current.isNotEmpty()) {
                paragraphs.add(current.toString())
                current.clear()
            }
            currentLineIndex = lineIndex
        } else if (currentLineIndex == null) {
            currentLineIndex = lineIndex
        }
        if (line.isEmpty()) return@forEachIndexed

        line.forEach { cell ->
            when (cell) {
                is GridCell.InputSlot -> current.append(chars.getOrElse(cell.index) { "" }.ifEmpty { " " })
            }
        }
        puncts.getOrElse(rowIndex) { "" }.takeIf { it.isNotEmpty() }?.let { current.append(it) }
    }
    if (current.isNotEmpty()) {
        paragraphs.add(current.toString())
    }
    // 只清理首尾换行符，保留未完成草稿中用于占位的空格
    return paragraphs.joinToString("\n").trim('\n')
}

private data class DraftSnapshot(
    val tuneId: String,
    val content: String,
    val hasContent: Boolean
)

// --- UI 组件 ---

@Composable
fun PoemCell(
    text: String,
    isFocused: Boolean,
    onClick: () -> Unit,
    pattern: Char?,
    modifier: Modifier = Modifier,
    cellSize: Dp = 44.dp
) {
    // 选中态轻量动效：轻微放大 + 颜色平滑过渡
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1f,
        label = "cellScale"
    )
    // 填字后淡化平仄提示，避免与汉字争夺视线（保留微弱的格律参考）
    val patternAlpha by animateFloatAsState(
        targetValue = if (text.isNotEmpty()) 0.12f else 0.45f,
        label = "patternAlpha"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        label = "cellBorderColor"
    )
    val borderWidth = if (isFocused) 1.5.dp else 1.dp
    val backgroundColor by animateColorAsState(
        targetValue = when {
            isFocused -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f)
            text.isNotEmpty() -> MaterialTheme.colorScheme.surfaceContainerLow
            else -> Color.Transparent
        },
        label = "cellBackgroundColor"
    )

    val editorStyles = LocalEditorTextStyles.current
    Box(
        modifier = modifier
            .size(cellSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(backgroundColor, MaterialTheme.shapes.small)
            .border(borderWidth, borderColor, MaterialTheme.shapes.small)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // 底部的平仄提示（填字后淡化）
        pattern?.let {
            Text(
                text = it.toString(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp),
                style = editorStyles.pattern.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = patternAlpha)
                )
            )
        }

        // 单字展示（隐藏输入框负责实际输入）
        Text(
            text = text,
            style = editorStyles.cell.copy(
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
        )
    }
}

@Composable
fun PunctuationSlot(text: String, onClick: () -> Unit, size: Dp = 36.dp) {
    val editorStyles = LocalEditorTextStyles.current
    Box(
        modifier = Modifier
            .size(size)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.ifEmpty { "·" },
            style = editorStyles.punctuation.copy(
                color = if (text.isEmpty())
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                else
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}

/** 悬浮菜单里的单个标点选项（横排小方盒） */
@Composable
private fun PunctMenuItem(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val editorStyles = LocalEditorTextStyles.current
    Box(
        modifier = Modifier
            .size(28.dp)
            .background(
                if (isSelected)
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                else
                    Color.Transparent,
                RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = editorStyles.punctMenuItem.copy(
                color = if (isSelected)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}

/**
 * 句末标点悬浮菜单：锚定在标点槽**上方**，右缘与槽右缘对齐，横排显示所有符号。
 * 使用自定义 PopupPositionProvider 精确定位（DropdownMenu 默认锚在下方且内容尺寸会被 intrinsic 约束塌掉）。
 */
@Composable
private fun PunctMenuPopup(
    current: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val density = LocalDensity.current
    Popup(
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
        popupPositionProvider = object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val gapPx = with(density) { 8.dp.roundToPx() }
                return IntOffset(
                    // 右缘对齐标点槽右缘，长句行尾也不会溢出屏幕
                    x = anchorBounds.right - popupContentSize.width,
                    // 位于标点槽上方，紧贴其上
                    y = (anchorBounds.top - popupContentSize.height - gapPx).coerceAtLeast(0)
                )
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PunctMenuItem(
                    text = stringResource(R.string.write_poem_no_punct),
                    isSelected = current.isEmpty(),
                    onClick = { onSelect("") }
                )
                punctuationOptions.forEach { option ->
                    PunctMenuItem(
                        text = option,
                        isSelected = current == option,
                        onClick = { onSelect(option) }
                    )
                }
            }
        }
    }
}

@Composable
fun PoemGridEditor(
    cellsByLine: List<List<GridCell>>,
    charList: List<String>,
    focusedIndex: Int,
    onCellClick: (Int) -> Unit,
    puncts: List<String>,
    onPunctSelect: (Int, String) -> Unit
) {
    // 当前打开标点菜单的行（null = 无）
    var menuRow by remember { mutableStateOf<Int?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // 按最宽的“句”自适应格子尺寸，保证每句独占一行且不折行；每句末尾恒有一个标点槽
        val gap = 4.dp
        val punctSize = 36.dp // 标点槽点击区域（比格子略小，但远大于文字本身）
        val cellSize = cellsByLine
            .filter { it.isNotEmpty() }
            .map { row ->
                val inputs = row.count { it is GridCell.InputSlot }
                if (inputs > 0) {
                    (maxWidth - gap * (inputs - 1) - (punctSize + gap)) / inputs
                } else {
                    Dp.Infinity
                }
            }
            .minOrNull()
            ?.coerceIn(34.dp, 44.dp)
            ?: 44.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            cellsByLine.forEachIndexed { rowIndex, lineCells ->
                if (lineCells.isEmpty()) {
                    // 格律串中的空行代表“联/阙”的分隔，给出更大间距
                    Spacer(modifier = Modifier.height(6.dp))
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                        // 标点槽与格子底部对齐（标点应落在句子的下缘而非中间）
                        verticalAlignment = Alignment.Bottom
                    ) {
                        lineCells.forEach { cell ->
                            val slot = cell as GridCell.InputSlot
                            PoemCell(
                                text = charList.getOrElse(slot.index) { "" },
                                isFocused = focusedIndex == slot.index,
                                onClick = { onCellClick(slot.index) },
                                pattern = slot.pattern,
                                cellSize = cellSize
                            )
                        }
                        // 句末标点槽：点击在槽位上方弹出横排符号菜单
                        Box {
                            PunctuationSlot(
                                text = puncts.getOrElse(rowIndex) { "" },
                                onClick = { menuRow = rowIndex },
                                size = punctSize
                            )
                            if (menuRow == rowIndex) {
                                PunctMenuPopup(
                                    current = puncts.getOrElse(rowIndex) { "" },
                                    onSelect = { value ->
                                        onPunctSelect(rowIndex, value)
                                        menuRow = null
                                    },
                                    onDismiss = { menuRow = null }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- 题材（词牌）选择抽屉 ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TunePickerSheet(
    tunes: List<TunePattern>,
    selectedTune: TunePattern,
    onTuneSelected: (TunePattern) -> Unit,
    onDismiss: () -> Unit
) {
    // 跳过半屏折叠状态，内容按实际高度包裹展开
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val selectAndClose: (TunePattern) -> Unit = { tune ->
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onTuneSelected(tune)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.write_poem_select_tune),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = LocalAppFontFamily.current,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 12.dp)
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(tunes) { tune ->
                    val isSelected = tune == selectedTune
                    ListItem(
                        modifier = Modifier.clickable { selectAndClose(tune) },
                        colors = ListItemDefaults.colors(
                            containerColor = if (isSelected)
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            else
                                Color.Transparent
                        ),
                        leadingContent = {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = FeihongColor
                                )
                            }
                        },
                        headlineContent = {
                            Text(
                                text = stringResource(tune.nameRes),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = LocalAppFontFamily.current,
                                    fontWeight = FontWeight.Normal,
                                    color = if (isSelected)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.onSurface
                                )
                            )
                        },
                        supportingContent = {
                            // 题材下方的平仄标记（首行）
                            tune.pattern.split('\n').firstOrNull()?.let { firstLine ->
                                Text(
                                    text = firstLine,
                                    fontFamily = LocalAppFontFamily.current,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

// --- 草稿箱抽屉 ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DraftPickerSheet(
    drafts: List<PoemDraftItem>,
    onDraftSelected: (PoemDraftItem) -> Unit,
    onDraftDeleted: (PoemDraftItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var openedItemId by remember { mutableStateOf<Long?>(null) }
    val titlePlaceholder = stringResource(R.string.write_poem_title_placeholder)
    val deleteLabel = stringResource(R.string.action_delete)
    val tuneNames = samplePatterns.associate { it.id to stringResource(it.nameRes) }

    LaunchedEffect(query) {
        openedItemId = null
    }

    val filteredDrafts = remember(drafts, query, tuneNames) {
        val simplifiedQuery = ChineseConverter.toSimplified(query.trim())
        if (simplifiedQuery.isEmpty()) {
            drafts
        } else {
            drafts.filter { draft ->
                val searchable = listOf(
                    draft.title,
                    draft.dynasty,
                    draft.author,
                    draft.tags.joinToString(" "),
                    tuneNames[draft.tuneId].orEmpty(),
                    draft.content
                ).joinToString(" ")
                ChineseConverter.toSimplified(searchable).contains(simplifiedQuery, ignoreCase = true)
            }
        }
    }

    val selectAndClose: (PoemDraftItem) -> Unit = { draft ->
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDraftSelected(draft)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.write_poem_drafts),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = LocalAppFontFamily.current,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 12.dp)
            )
            SuFeiSearchField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.padding(horizontal = 20.dp),
                placeholder = stringResource(R.string.action_search)
            )
            if (filteredDrafts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.write_poem_drafts_empty),
                        fontFamily = LocalAppFontFamily.current,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp)
                ) {
                    items(filteredDrafts, key = { it.id }) { draft ->
                        val tuneLabel = tuneNames[draft.tuneId] ?: draft.tuneId
                        val preview = draft.content.replace('\n', ' ').trim()
                        SwipeActionsRow(
                            actions = listOf(
                                SwipeAction(
                                    label = deleteLabel,
                                    icon = Icons.Default.Delete,
                                    onClick = {
                                        onDraftDeleted(draft)
                                        if (openedItemId == draft.id) {
                                            openedItemId = null
                                        }
                                    },
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            ),
                            modifier = Modifier.animateItem(),
                            isOpen = openedItemId == draft.id,
                            onOpenChanged = { open ->
                                if (open) {
                                    openedItemId = draft.id
                                } else if (openedItemId == draft.id) {
                                    openedItemId = null
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            ListItem(
                                modifier = Modifier.clickable { selectAndClose(draft) },
                                headlineContent = {
                                    Text(
                                        text = draft.title.ifBlank { titlePlaceholder },
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = LocalAppFontFamily.current,
                                            fontWeight = FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = if (preview.isEmpty()) tuneLabel else "$tuneLabel · $preview",
                                        fontFamily = LocalAppFontFamily.current,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- 主页面与保存抽屉 ---

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SavePoemBottomSheet(
    databaseTags: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, dynasty: String, author: String, tags: List<String>) -> Unit,
    onMetadataChange: (title: String, dynasty: String, author: String, tags: List<String>) -> Unit,
    initialTitle: String = "",
    initialDynasty: String = "",
    initialAuthor: String = "",
    initialTags: List<String> = emptyList(),
    isSaving: Boolean = false,
    errorMessage: String? = null
) {
    // 默认空字符串，默认 HINT 分别为：“无题”、“当代”、“佚名”
    var poemTitle by remember { mutableStateOf(initialTitle) }
    var dynasty by remember { mutableStateOf(initialDynasty) }
    var author by remember { mutableStateOf(initialAuthor) }
    var tagSearchQuery by remember { mutableStateOf("") }
    val selectedTags = remember {
        mutableStateListOf<String>().apply { addAll(initialTags) }
    }
    LaunchedEffect(poemTitle, dynasty, author, selectedTags.toList()) {
        onMetadataChange(poemTitle, dynasty, author, selectedTags.toList())
    }
    val defaultTitle = stringResource(R.string.write_poem_title_placeholder)
    val defaultDynasty = stringResource(R.string.write_poem_dynasty_placeholder)
    val defaultAuthor = stringResource(R.string.write_poem_author_placeholder)

    val commonDatabaseTags = stringArrayResource(R.array.write_poem_common_tag_items).toList()

    val displayedTags = remember(tagSearchQuery, databaseTags) {
        if (tagSearchQuery.isBlank()) {
            commonDatabaseTags
        } else {
            val simplifiedQuery = ChineseConverter.toSimplified(tagSearchQuery.trim())
            databaseTags.filter { tag ->
                ChineseConverter.toSimplified(tag).contains(simplifiedQuery, ignoreCase = true)
            }
        }
    }

    // 跳过半屏状态，弹出时直接完整展开
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.write_poem_info_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = LocalAppFontFamily.current,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )

                // 1. 标题输入（无 Leading Icon，Hint：“无题”）
                OutlinedTextField(
                    value = poemTitle,
                    onValueChange = { poemTitle = it },
                    label = { Text(stringResource(R.string.write_poem_field_title), fontFamily = LocalAppFontFamily.current) },
                    placeholder = { Text(stringResource(R.string.write_poem_title_placeholder), fontFamily = LocalAppFontFamily.current) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                // 2. 朝代与作者输入（无 Leading Icon，Hint：“当代” / “佚名”）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = dynasty,
                        onValueChange = { dynasty = it },
                        label = { Text(stringResource(R.string.write_poem_field_dynasty), fontFamily = LocalAppFontFamily.current) },
                        placeholder = { Text(stringResource(R.string.write_poem_dynasty_placeholder), fontFamily = LocalAppFontFamily.current) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text(stringResource(R.string.write_poem_field_author), fontFamily = LocalAppFontFamily.current) },
                        placeholder = { Text(stringResource(R.string.write_poem_author_placeholder), fontFamily = LocalAppFontFamily.current) },
                        singleLine = true,
                        modifier = Modifier.weight(1.5f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                // 3. 标签选择与搜索区（无 Leading Icon）
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.write_poem_select_tags),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = LocalAppFontFamily.current,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // 搜索框（占位字：“搜索”）
                    OutlinedTextField(
                        value = tagSearchQuery,
                        onValueChange = { tagSearchQuery = it },
                        placeholder = { Text(stringResource(R.string.action_search), fontFamily = LocalAppFontFamily.current) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                        trailingIcon = {
                            if (tagSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { tagSearchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.action_clear), modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )

                    // 完美匹配图片的“已选标签”呈现样式：青色背景 + 右侧小叉
                    if (selectedTags.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.write_poem_selected_tags, selectedTags.size),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = LocalAppFontFamily.current),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                selectedTags.forEach { selectedTag ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF80E5E5),
                                        contentColor = Color(0xFF004D4D),
                                        modifier = Modifier.clickable { selectedTags.remove(selectedTag) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = selectedTag,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontFamily = LocalAppFontFamily.current,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            )
                                            Icon(
                                                Icons.Default.Clear,
                                                contentDescription = stringResource(R.string.action_remove),
                                                modifier = Modifier.size(13.dp),
                                                tint = Color(0xFF004D4D)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    }

                    // 常用标签 / 匹配结果 标题
                    Text(
                        text = if (tagSearchQuery.isBlank()) {
                            stringResource(R.string.write_poem_common_tags)
                        } else {
                            stringResource(R.string.write_poem_matched_tags)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = LocalAppFontFamily.current),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )

                    if (displayedTags.isEmpty()) {
                        Text(
                            text = stringResource(R.string.write_poem_no_matching_tags),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = LocalAppFontFamily.current),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            displayedTags.forEach { tag ->
                                val isSelected = tag in selectedTags
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelected) selectedTags.remove(tag) else selectedTags.add(tag)
                                    },
                                    label = { Text(tag, fontFamily = LocalAppFontFamily.current) },
                                    leadingIcon = if (isSelected) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    shape = RoundedCornerShape(8.dp)
                                )
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = LocalAppFontFamily.current),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. 确认按钮
            Button(
                onClick = {
                    val finalTitle = poemTitle.ifBlank { defaultTitle }
                    val finalDynasty = dynasty.ifBlank { defaultDynasty }
                    val finalAuthor = author.ifBlank { defaultAuthor }
                    onConfirm(finalTitle, finalDynasty, finalAuthor, selectedTags.toList())
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = if (isSaving) {
                        stringResource(R.string.write_poem_saving)
                    } else {
                        stringResource(R.string.write_poem_save)
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = LocalAppFontFamily.current,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WritePoemScreen(
    onBack: () -> Unit,
    onSaved: (poemId: String) -> Unit,
    viewModel: WritePoemViewModel
) {
    val isLoading by viewModel.isLoading.collectAsState()
    val editingPoem by viewModel.editingPoem.collectAsState()
    val metadata by viewModel.metadata.collectAsState()
    val drafts by viewModel.drafts.collectAsState()
    val draftCount by viewModel.draftCount.collectAsState()
    val incompleteContentMessage = stringResource(R.string.write_poem_incomplete_content)
    val incompletePunctuationMessage = stringResource(R.string.write_poem_incomplete_punctuation)

    // 编辑模式下等待原诗数据加载完成
    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val initialTune = remember(editingPoem?.id) {
        editingPoem?.tuneName
            ?.let { ChineseConverter.toSimplified(it) }
            ?.let { normalized ->
                samplePatterns.firstOrNull {
                    it.id == normalized
                }
            }
            ?: samplePatterns[0]
    }
    val initialGridContent = remember(editingPoem?.id, initialTune) {
        editingPoem?.let { parseContentToGrid(parsePattern(initialTune.pattern), it.content) }
    }
    var selectedTune by remember { mutableStateOf(initialTune) }
    var loadVersion by remember { mutableIntStateOf(0) }
    var showTunePicker by remember { mutableStateOf(false) }
    var showDraftSheet by remember { mutableStateOf(false) }
    var showSaveDrawer by remember { mutableStateOf(false) }
    var saveErrorRes by remember { mutableStateOf<Int?>(null) }

    val isSaving by viewModel.isSaving.collectAsState()
    val allTags by viewModel.allTags.collectAsState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is SavePoemEvent.Success -> {
                    showSaveDrawer = false
                    saveErrorRes = null
                    onSaved(event.poemId)
                }
                is SavePoemEvent.Failure -> {
                    saveErrorRes = event.messageRes
                }
            }
        }
    }

    // 解析后的格子结构
    val parsed = remember(selectedTune) { parsePattern(selectedTune.pattern) }
    val cellsByLine = parsed.rows
    var pendingInitialContent by remember { mutableStateOf(initialGridContent) }
    val puncts = remember(selectedTune, pendingInitialContent, loadVersion) {
        parsed.defaultPuncts.mapIndexed { rowIndex, defaultPunct ->
            pendingInitialContent?.puncts?.getOrNull(rowIndex) ?: defaultPunct
        }.toMutableStateList()
    }
    val totalInputSlots = remember(cellsByLine) {
        cellsByLine.flatten().filterIsInstance<GridCell.InputSlot>().size
    }

    val chars = remember(selectedTune, pendingInitialContent, loadVersion) {
        MutableList(totalInputSlots) { index ->
            pendingInitialContent?.chars?.getOrNull(index) ?: ""
        }.toMutableStateList()
    }
    var cursorIndex by remember(selectedTune, pendingInitialContent, loadVersion) { mutableIntStateOf(0) }
    val buildFullText: () -> String = { chars.joinToString("") { it.ifEmpty { "　" } } }
    var poemValue by remember(selectedTune, pendingInitialContent, loadVersion) {
        mutableStateOf(TextFieldValue(buildFullText(), TextRange(1)))
    }
    val latestDraftSnapshot by rememberUpdatedState(
        DraftSnapshot(
            tuneId = selectedTune.id,
            content = buildContentText(parsed, chars, puncts),
            hasContent = chars.any { it.isNotBlank() }
        )
    )

    val handleBack: () -> Unit = {
        val snapshot = latestDraftSnapshot
        viewModel.saveDraftOnPause(snapshot.tuneId, snapshot.content, snapshot.hasContent)
        onBack()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                val snapshot = latestDraftSnapshot
                viewModel.saveDraftOnPause(snapshot.tuneId, snapshot.content, snapshot.hasContent)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            val snapshot = latestDraftSnapshot
            viewModel.saveDraftOnPause(snapshot.tuneId, snapshot.content, snapshot.hasContent)
        }
    }
    val hiddenFocusRequester = remember { FocusRequester() }
    val focusedIndex = cursorIndex.coerceIn(0, (totalInputSlots - 1).coerceAtLeast(0))

    val keyboardController = LocalSoftwareKeyboardController.current
    var showKeyboardTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(showKeyboardTick) {
        if (showKeyboardTick > 0) keyboardController?.show()
    }

    val handleCellClick: (Int) -> Unit = { index ->
        cursorIndex = index.coerceIn(0, (totalInputSlots - 1).coerceAtLeast(0))
        poemValue = TextFieldValue(buildFullText(), TextRange(cursorIndex + 1))
        hiddenFocusRequester.requestFocus()
        showKeyboardTick++
    }

    val commitInput: (TextFieldValue) -> Unit = { newValue ->
        val oldText = buildFullText()
        val delta = newValue.text.length - oldText.length
        if (delta > 0) {
            val start = (cursorIndex + 1).coerceAtMost(newValue.text.length)
            val added = newValue.text
                .substring(start, (start + delta).coerceAtMost(newValue.text.length))
                .filterNot { it.isDisallowedGridInput() }
            var written = 0
            while (written < added.length && cursorIndex + written < totalInputSlots) {
                chars[cursorIndex + written] = added[written].toString()
                written++
            }
            cursorIndex = (cursorIndex + written).coerceAtMost(totalInputSlots - 1)
        } else if (delta < 0) {
            var c = cursorIndex
            val steps = (-delta).coerceAtMost(c + 1)
            repeat(steps) {
                if (c in 0 until totalInputSlots) chars[c] = ""
                c = (c - 1).coerceAtLeast(0)
            }
            cursorIndex = c
        } else {
            cursorIndex = (newValue.selection.end - 1).coerceIn(0, totalInputSlots - 1)
        }
        poemValue = TextFieldValue(buildFullText(), TextRange(cursorIndex + 1))
    }

    val handlePunctSelect: (Int, String) -> Unit = { rowIndex, value ->
        puncts[rowIndex] = value
    }

    val saveContent: (String, String, String, List<String>) -> Unit = { title, dynasty, author, tags ->
        val fullContent = buildContentText(parsed, chars, puncts)
        saveErrorRes = null
        viewModel.savePoem(
            PoemDraft(
                title = title,
                content = fullContent,
                dynasty = dynasty,
                author = author,
                tags = tags,
                tuneName = selectedTune.id
            )
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.imePadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.action_write_poem),
                        fontFamily = LocalAppFontFamily.current,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    if (!viewModel.isEditMode) {
                        IconButton(onClick = { showDraftSheet = true }) {
                            BadgedBox(
                                badge = {
                                    if (draftCount > 0) {
                                        Badge { Text(text = draftCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Drafts,
                                    contentDescription = stringResource(R.string.write_poem_drafts),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    val hasEmptyPunctuation = cellsByLine.indices.any { rowIndex ->
                        cellsByLine[rowIndex].isNotEmpty() && puncts.getOrNull(rowIndex).isNullOrBlank()
                    }
                    when {
                        chars.isEmpty() || chars.any { it.isBlank() } -> {
                            scope.launch {
                                snackbarHostState.showSnackbar(incompleteContentMessage)
                            }
                        }
                        hasEmptyPunctuation -> {
                            scope.launch {
                                snackbarHostState.showSnackbar(incompletePunctuationMessage)
                            }
                        }
                        else -> {
                            saveErrorRes = null
                            showSaveDrawer = true
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Save,
                        contentDescription = stringResource(R.string.write_poem_save),
                        tint = FeihongColor
                    )
                    Text(
                        text = stringResource(R.string.write_poem_save),
                        fontFamily = LocalAppFontFamily.current,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 题材格式选择
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.clickable { showTunePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.write_poem_tune_format_label),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = LocalAppFontFamily.current),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(selectedTune.nameRes),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = LocalAppFontFamily.current,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = stringResource(R.string.write_poem_select_tune),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                // 格子铺编辑器
                PoemGridEditor(
                    cellsByLine = cellsByLine,
                    charList = chars,
                    focusedIndex = focusedIndex,
                    onCellClick = handleCellClick,
                    puncts = puncts,
                    onPunctSelect = handlePunctSelect
                )

                // 隐藏输入框
                BasicTextField(
                    value = poemValue,
                    onValueChange = { newValue ->
                        if (newValue.composition == null) {
                            commitInput(newValue)
                        } else {
                            poemValue = newValue
                        }
                    },
                    modifier = Modifier
                        .size(1.dp)
                        .focusRequester(hiddenFocusRequester),
                    textStyle = TextStyle(fontSize = 20.sp, color = Color.Transparent),
                    cursorBrush = SolidColor(Color.Transparent),
                    singleLine = true
                )

                // 平仄图例
                Text(
                    text = stringResource(R.string.write_poem_metrical_legend),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = LocalAppFontFamily.current),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )

                Spacer(modifier = Modifier.height(60.dp))
            }
        }
    }

    if (showTunePicker) {
        TunePickerSheet(
            tunes = samplePatterns,
            selectedTune = selectedTune,
            onTuneSelected = { tune ->
                if (tune != selectedTune) {
                    viewModel.saveDraftBeforeTuneSwitch(
                        tuneId = selectedTune.id,
                        content = buildContentText(parsed, chars, puncts),
                        hasContent = chars.any { it.isNotBlank() }
                    )
                    pendingInitialContent = null
                    selectedTune = tune
                    loadVersion++
                }
                showTunePicker = false
            },
            onDismiss = { showTunePicker = false }
        )
    }

    if (showDraftSheet) {
        DraftPickerSheet(
            drafts = drafts,
            onDraftSelected = { draft ->
                if (viewModel.activeDraftId.value == draft.id) {
                    // 当前已在编辑该草稿，不重新加载旧快照
                    showDraftSheet = false
                } else {
                    val pattern = samplePatterns.firstOrNull { it.id == draft.tuneId } ?: samplePatterns.first()
                    val gridContent = parseContentToGrid(parsePattern(pattern.pattern), draft.content)
                    val snapshot = latestDraftSnapshot
                    viewModel.switchToDraft(
                        draft = draft,
                        previousTuneId = snapshot.tuneId,
                        previousContent = snapshot.content,
                        previousHasContent = snapshot.hasContent
                    )
                    selectedTune = pattern
                    pendingInitialContent = gridContent
                    loadVersion++
                    showDraftSheet = false
                }
            },
            onDraftDeleted = { draft ->
                viewModel.deleteDraft(draft.id)
            },
            onDismiss = { showDraftSheet = false }
        )
    }

    if (showSaveDrawer) {
        SavePoemBottomSheet(
            databaseTags = allTags,
            initialTitle = metadata.title,
            initialDynasty = metadata.dynasty,
            initialAuthor = metadata.author,
            initialTags = metadata.tags,
            onMetadataChange = viewModel::updateMetadata,
            onDismiss = {
                showSaveDrawer = false
                saveErrorRes = null
            },
            onConfirm = { title, dynasty, author, tags ->
                saveContent(title, dynasty, author, tags)
            },
            isSaving = isSaving,
            errorMessage = saveErrorRes?.let { stringResource(it) }
        )
    }
}

