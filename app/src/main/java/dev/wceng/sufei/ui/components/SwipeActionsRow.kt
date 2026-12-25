package dev.wceng.sufei.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.wceng.sufei.ui.theme.SuFeiTheme
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** 滑动操作行的两个吸附位置 */
private enum class SwipeValue { Closed, Open }

/**
 * 单个滑动操作项
 *
 * @param label 按钮文字
 * @param icon 按钮图标
 * @param onClick 点击回调（调用后操作行会自动收起）
 * @param containerColor 背景色，默认使用 surfaceContainerHighest
 * @param contentColor 图标与文字颜色，默认使用 onSurfaceVariant
 */
data class SwipeAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val containerColor: Color? = null,
    val contentColor: Color? = null
)

/**
 * 可向左滑动露出右侧操作按钮的行组件。
 *
 * 基于 [AnchoredDraggableState]，松手后会吸附到「关闭」或「完全展开」两个位置，
 * 不会像 SwipeToDismissBox 那样滑走后消失。
 *
 * 用法：
 * ```
 * SwipeActionsRow(
 *     actions = listOf(SwipeAction("编辑", Icons.Default.Edit, onClick = { ... })),
 *     isOpen = openedId == item.id,
 *     onOpenChanged = { open -> openedId = if (open) item.id else null }
 * ) {
 *     ItemCard(...)
 * }
 * ```
 *
 * 列表场景下把 [isOpen] 与 [onOpenChanged] 提升到列表层即可保证同时只有一行展开。
 *
 * @param actions 右侧操作按钮，按从左到右顺序排列
 * @param modifier 作用于最外层容器
 * @param isOpen 是否展开（受控状态）
 * @param onOpenChanged 拖动吸附或操作后自动收起时回调
 * @param actionWidth 每个操作按钮的宽度
 * @param enabled 是否允许滑动
 * @param shape 外层裁剪形状，用于让内容与操作区一起呈现圆角
 * @param content 行主体内容
 */
@Composable
fun SwipeActionsRow(
    actions: List<SwipeAction>,
    modifier: Modifier = Modifier,
    isOpen: Boolean = false,
    onOpenChanged: (Boolean) -> Unit = {},
    actionWidth: Dp = 76.dp,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    content: @Composable () -> Unit
) {
    val state = remember { AnchoredDraggableState(SwipeValue.Closed) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val totalActionsWidth = with(density) { actionWidth.toPx() } * actions.size
    val currentOnOpenChanged by rememberUpdatedState(onOpenChanged)

    val flingBehavior = AnchoredDraggableDefaults.flingBehavior(
        state = state,
        positionalThreshold = { distance -> distance * 0.35f }
    )

    // 根据操作区总宽度更新吸附锚点，并响应外部 isOpen 变化
    LaunchedEffect(isOpen, actions.size, totalActionsWidth, layoutDirection) {
        if (actions.isEmpty()) {
            if (!state.offset.isNaN() && state.offset != 0f) {
                state.snapTo(SwipeValue.Closed)
            }
            return@LaunchedEffect
        }
        val openOffset = if (layoutDirection == LayoutDirection.Ltr) {
            -totalActionsWidth
        } else {
            totalActionsWidth
        }
        val target = if (isOpen) SwipeValue.Open else SwipeValue.Closed
        state.updateAnchors(
            DraggableAnchors {
                SwipeValue.Closed at 0f
                SwipeValue.Open at openOffset
            },
            newTarget = target
        )
        if (state.currentValue != target || state.targetValue != target) {
            state.animateTo(target)
        }
    }

    // 拖动吸附结束后通知外部当前展开状态
    LaunchedEffect(state) {
        var lastValue = state.settledValue
        snapshotFlow { state.settledValue }.collect { value ->
            if (value != lastValue) {
                lastValue = value
                currentOnOpenChanged(value == SwipeValue.Open)
            }
        }
    }

    // 仅当内容被移开时才渲染并允许点击操作按钮
    val isRevealed by remember {
        derivedStateOf {
            val offset = state.offset
            !offset.isNaN() && offset != 0f
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (actions.isNotEmpty() && enabled) {
                    Modifier.anchoredDraggable(
                        state = state,
                        orientation = Orientation.Horizontal,
                        flingBehavior = flingBehavior
                    )
                } else {
                    Modifier
                }
            )
    ) {
        if (isRevealed) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    // 仅绘制被内容让出的区域，避免操作区透过半透明内容显现
                    .drawWithContent {
                        val offset = state.offset
                        val reveal = if (offset.isNaN()) {
                            0f
                        } else {
                            abs(offset).coerceIn(0f, totalActionsWidth)
                        }
                        clipRect(
                            left = size.width - reveal,
                            top = 0f,
                            right = size.width,
                            bottom = size.height
                        ) {
                            this@drawWithContent.drawContent()
                        }
                    },
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                actions.forEach { action ->
                    SwipeActionButton(
                        action = action,
                        width = actionWidth,
                        onClick = {
                            action.onClick()
                            scope.launch { state.animateTo(SwipeValue.Closed) }
                        }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset {
                    val offset = state.offset
                    IntOffset(
                        x = if (offset.isNaN()) 0 else offset.roundToInt(),
                        y = 0
                    )
                }
        ) {
            content()
        }
    }
}

@Composable
private fun SwipeActionButton(
    action: SwipeAction,
    width: Dp,
    onClick: () -> Unit
) {
    val containerColor = action.containerColor
        ?: MaterialTheme.colorScheme.surfaceContainerHighest
    val contentColor = action.contentColor
        ?: MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = action.icon,
            contentDescription = null,
            tint = contentColor
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = action.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun SwipeActionsRowPreview() {
    SuFeiTheme {
        val actions = listOf(
            SwipeAction(
                label = "编辑",
                icon = Icons.Default.Edit,
                onClick = {},
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            SwipeAction(
                label = "收藏",
                icon = Icons.Default.Favorite,
                onClick = {},
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            SwipeAction(
                label = "删除",
                icon = Icons.Default.Delete,
                onClick = {},
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 收起状态
            SwipeActionsRow(
                actions = actions,
                shape = RoundedCornerShape(12.dp)
            ) {
                PreviewPoemCard(
                    title = "春晓",
                    subtitle = "唐 · 孟浩然",
                    excerpt = "春眠不觉晓，处处闻啼鸟。"
                )
            }

            // 展开状态（预览中直接展示右侧操作区）
            SwipeActionsRow(
                actions = actions,
                isOpen = true,
                shape = RoundedCornerShape(12.dp)
            ) {
                PreviewPoemCard(
                    title = "静夜思",
                    subtitle = "唐 · 李白",
                    excerpt = "床前明月光，疑是地上霜。"
                )
            }
        }
    }
}

@Composable
private fun PreviewPoemCard(
    title: String,
    subtitle: String,
    excerpt: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.padding(vertical = 4.dp)
            )
            Text(
                text = excerpt,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
