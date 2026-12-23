package dev.wceng.sufei.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wceng.sufei.data.model.Poem
import dev.wceng.sufei.ui.theme.FeihongColor
import dev.wceng.sufei.ui.theme.LocalAppFontFamily

/**
 * 诗词卡片视觉内容（主页卡片与分享图片共用）
 */
@Composable
fun PoemCardArtwork(
    poem: Poem,
    displayLines: List<String>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左侧：标题与诗人
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.wrapContentWidth()
        ) {
            MultiColumnVerticalText(
                text = poem.title,
                spacing = 3.dp,
                columnSpacing = 12.dp,
                maxCharsPerColumn = 8,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = LocalAppFontFamily.current,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 24.sp
                )
            )

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .width(androidx.compose.foundation.layout.IntrinsicSize.Min)
                    .border(0.8.dp, FeihongColor)
                    .padding(horizontal = 3.dp, vertical = 5.dp)
            ) {
                VerticalText(
                    text = poem.author,
                    spacing = 2.dp,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = LocalAppFontFamily.current,
                        color = FeihongColor,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    )
                )
            }
        }

        // 右侧：诗词正文
        Row(
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            displayLines.asReversed().forEachIndexed { index, line ->
                VerticalText(
                    text = line,
                    spacing = 6.dp,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = LocalAppFontFamily.current,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 36.sp,
                        letterSpacing = 1.5.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                        fontSize = 22.sp
                    )
                )
                if (index < displayLines.size - 1) {
                    Spacer(modifier = Modifier.width(24.dp))
                }
            }
        }
    }
}

/**
 * 竖排文本组件
 */
@Composable
fun VerticalText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    spacing: Dp = 4.dp
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        text.forEach { char ->
            val isPunctuation =
                char == '，' || char == '。' || char == '；' || char == '！' || char == '？'
            Text(
                text = char.toString(),
                style = if (isPunctuation) style.copy(fontSize = style.fontSize * 0.9f) else style,
                modifier = if (isPunctuation) {
                    Modifier.offset(x = 3.dp, y = (-3).dp)
                } else {
                    Modifier
                }
            )
        }
    }
}

/**
 * 多列竖排文本
 */
@Composable
fun MultiColumnVerticalText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    spacing: Dp = 4.dp,
    columnSpacing: Dp = 12.dp,
    maxCharsPerColumn: Int = 8
) {
    val columns = text.chunked(maxCharsPerColumn)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(columnSpacing),
        verticalAlignment = Alignment.Top
    ) {
        columns.asReversed().forEach { columnText ->
            VerticalText(
                text = columnText,
                style = style,
                spacing = spacing
            )
        }
    }
}
