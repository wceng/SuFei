package dev.wceng.sufei.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 素扉 (SuFei) 全局字体配置
 * 默认使用内置的 NotoSerifSC (思源宋体)，可通过主题参数切换为其他字体。
 * 完整配置 Material 3 的 15 个字阶，确保全局所有 UI 组件（如底部导航栏、卡片、标签广场、对话框等）统一应用所选字体与全局字号倍率。
 */
fun suFeiTypography(
    fontFamily: FontFamily = NotoSerifSC,
    fontSizeMultiplier: Float = 1.0f
): Typography {
    val base = Typography(
        // Display 级别（大标题/启动屏）
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Light,
            fontSize = 57.sp,
            lineHeight = 64.sp,
            letterSpacing = (-0.25).sp
        ),
        displayMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Light,
            fontSize = 45.sp,
            lineHeight = 52.sp,
            letterSpacing = 0.sp
        ),
        displaySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 20.sp,
            lineHeight = 36.sp,
            letterSpacing = 0.sp
        ),

        // Headline 级别（诗词标题/次级标题）
        headlineLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 40.sp,
            letterSpacing = 0.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 26.sp,
            letterSpacing = 0.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.sp
        ),

        // Title 级别（卡片标题/栏目标题/对话框标题）
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.1.sp
        ),
        titleSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp
        ),

        // Body 级别（标准正文/作者信息/列表正文）
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.5.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.25.sp
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.4.sp
        ),

        // Label 级别（底部导航栏/按钮/标签/Chip/角标）
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.5.sp
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.5.sp
        )
    )

    if (fontSizeMultiplier == 1.0f) return base

    return Typography(
        displayLarge = base.displayLarge.scaledBy(fontSizeMultiplier),
        displayMedium = base.displayMedium.scaledBy(fontSizeMultiplier),
        displaySmall = base.displaySmall.scaledBy(fontSizeMultiplier),
        headlineLarge = base.headlineLarge.scaledBy(fontSizeMultiplier),
        headlineMedium = base.headlineMedium.scaledBy(fontSizeMultiplier),
        headlineSmall = base.headlineSmall.scaledBy(fontSizeMultiplier),
        titleLarge = base.titleLarge.scaledBy(fontSizeMultiplier),
        titleMedium = base.titleMedium.scaledBy(fontSizeMultiplier),
        titleSmall = base.titleSmall.scaledBy(fontSizeMultiplier),
        bodyLarge = base.bodyLarge.scaledBy(fontSizeMultiplier),
        bodyMedium = base.bodyMedium.scaledBy(fontSizeMultiplier),
        bodySmall = base.bodySmall.scaledBy(fontSizeMultiplier),
        labelLarge = base.labelLarge.scaledBy(fontSizeMultiplier),
        labelMedium = base.labelMedium.scaledBy(fontSizeMultiplier),
        labelSmall = base.labelSmall.scaledBy(fontSizeMultiplier)
    )
}

private fun TextStyle.scaledBy(multiplier: Float): TextStyle = copy(
    fontSize = fontSize * multiplier,
    lineHeight = lineHeight * multiplier
)

/**
 * 阅读场景专用文字样式（诗词正文、标题、作者、注释等）
 *
 * 与通用 UI 的 [Typography] 分开维护，由主题统一按全局字号倍率生成，
 * 避免各阅读页面重复手动乘倍率。
 */
@Immutable
data class ReadingTextStyles(
    val title: TextStyle,
    val author: TextStyle,
    val verse: TextStyle,
    val interpretationTitle: TextStyle,
    val interpretationBody: TextStyle,
    val cardTitle: TextStyle,
    val cardAuthor: TextStyle,
    val cardVerse: TextStyle
)

fun suFeiReadingTextStyles(
    fontFamily: FontFamily = NotoSerifSC,
    fontSizeMultiplier: Float = 1.0f
): ReadingTextStyles = ReadingTextStyles(
    title = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (20 * fontSizeMultiplier).sp,
        lineHeight = (26 * fontSizeMultiplier).sp,
        letterSpacing = 2.sp
    ),
    author = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (14 * fontSizeMultiplier).sp,
        lineHeight = (22 * fontSizeMultiplier).sp,
        letterSpacing = 0.5.sp
    ),
    verse = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Light,
        fontSize = (18 * fontSizeMultiplier).sp,
        lineHeight = (32 * fontSizeMultiplier).sp,
        letterSpacing = 2.sp
    ),
    interpretationTitle = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (16 * fontSizeMultiplier).sp,
        lineHeight = (24 * fontSizeMultiplier).sp,
        letterSpacing = 0.1.sp
    ),
    interpretationBody = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (14 * fontSizeMultiplier).sp,
        lineHeight = (24 * fontSizeMultiplier).sp,
        letterSpacing = 0.5.sp
    ),
    cardTitle = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (24 * fontSizeMultiplier).sp,
        lineHeight = (36 * fontSizeMultiplier).sp,
        letterSpacing = 0.sp
    ),
    cardAuthor = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (12 * fontSizeMultiplier).sp,
        lineHeight = (20 * fontSizeMultiplier).sp,
        letterSpacing = 0.25.sp
    ),
    cardVerse = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (22 * fontSizeMultiplier).sp,
        lineHeight = (36 * fontSizeMultiplier).sp,
        letterSpacing = 1.5.sp
    )
)

/**
 * 写诗页面格子编辑器专用文字样式
 *
 * 由主题按全局字号倍率生成，确保用户输入的诗词内容字号随设置变化。
 */
@Immutable
data class EditorTextStyles(
    val cell: TextStyle,
    val punctuation: TextStyle,
    val punctMenuItem: TextStyle,
    val pattern: TextStyle
)

fun suFeiEditorTextStyles(
    fontFamily: FontFamily = NotoSerifSC,
    fontSizeMultiplier: Float = 1.0f
): EditorTextStyles = EditorTextStyles(
    cell = TextStyle(
        fontFamily = fontFamily,
        fontSize = (20 * fontSizeMultiplier).sp
    ),
    punctuation = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (18 * fontSizeMultiplier).sp
    ),
    punctMenuItem = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (16 * fontSizeMultiplier).sp
    ),
    pattern = TextStyle(
        fontFamily = fontFamily,
        fontSize = (10 * fontSizeMultiplier).sp
    )
)
