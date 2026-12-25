package dev.wceng.sufei.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.wceng.sufei.ui.theme.LocalReadingTextStyles
import dev.wceng.sufei.util.extractVerses

/**
 * 诗词正文排版组件
 *
 * 在诗词详情页和设置预览等场景复用：
 * - 按段落（上阕/下阕等）分段展示，段间留出更大空白；
 * - 每句作为完整单元参与 FlowRow 排布，不会在句子中间断行；
 * - 支持高亮当前朗读句；
 * - 字号、字体与行高来自主题提供的 [LocalReadingTextStyles]，自动跟随全局字号倍率。
 *
 * @param content 诗词正文（以换行符分段）
 * @param currentSentenceIndex 当前需要高亮的全局句子索引（0:标题, 1:朝代, 2:作者, 3 起为正文）；为 null 时不高亮
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PoemContent(
    content: String,
    modifier: Modifier = Modifier,
    currentSentenceIndex: Int? = null
) {
    val verseStyle = LocalReadingTextStyles.current.verse
    // 过滤空行，避免空白段落产生多余间距
    val paragraphs = content.split("\n").filter { it.isNotBlank() }
    var globalVerseIndex = 3 // 从 3 开始，因为 0:标题, 1:朝代, 2:作者
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        paragraphs.forEachIndexed { index, paragraph ->
            // 段（阙）之间留出比句内行距更大的空白，形成明显分隔
            if (index > 0) {
                Spacer(modifier = Modifier.height(28.dp))
            }
            FlowRow(
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val verses = extractVerses(paragraph)
                verses.forEach { verse ->
                    val isHighlight = currentSentenceIndex == globalVerseIndex
                    Text(
                        text = verse.trim(),
                        style = verseStyle.copy(
                            fontWeight = if (isHighlight) FontWeight.Normal else verseStyle.fontWeight,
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
