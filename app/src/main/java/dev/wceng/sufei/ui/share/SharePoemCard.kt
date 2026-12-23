package dev.wceng.sufei.ui.share

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wceng.sufei.data.model.Poem
import dev.wceng.sufei.ui.components.PoemCardArtwork
import dev.wceng.sufei.ui.theme.FeihongColor
import dev.wceng.sufei.ui.theme.LocalAppFontFamily

const val SHARE_CARD_WIDTH_DP = 360f
const val SHARE_CARD_HEIGHT_DP = 540f

/**
 * 用于导出分享图片的专用卡片：上方为诗词卡片，下方为来源标识。
 */
@Composable
fun SharePoemCard(
    poem: Poem,
    displayLines: List<String>,
    sourceText: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val fontFamily = LocalAppFontFamily.current
    val cardShape = RoundedCornerShape(28.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(cardShape)
                .background(colorScheme.surface)
                .border(
                    width = 1.dp,
                    color = colorScheme.outlineVariant.copy(alpha = 0.6f),
                    shape = cardShape
                )
        ) {
            PoemCardArtwork(
                poem = poem,
                displayLines = displayLines
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .background(FeihongColor, CircleShape)
            )
            Text(
                text = sourceText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = fontFamily,
                    color = colorScheme.onBackground.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                    letterSpacing = 1.5.sp
                )
            )
        }
    }
}
