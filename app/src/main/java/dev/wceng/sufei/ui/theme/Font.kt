package dev.wceng.sufei.ui.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import dev.wceng.sufei.R
import dev.wceng.sufei.data.model.AppFont
import dev.wceng.sufei.data.model.CustomFont
import dev.wceng.sufei.data.model.FontOption

/**
 * 自定义思源宋体 (Noto Serif SC) 字体族
 * 确保在所有设备上提供一致的衬线体阅读体验
 */
val NotoSerifSC = FontFamily(
    Font(R.font.noto_serif_sc_light, FontWeight.Light),
    Font(R.font.noto_serif_sc_regular, FontWeight.Normal),
    Font(R.font.noto_serif_sc_bold, FontWeight.Bold)
)

fun AppFont.toFontFamily(): FontFamily = when (this) {
    AppFont.NOTO_SERIF_SC -> NotoSerifSC
    AppFont.SYSTEM_DEFAULT -> FontFamily.Default
    AppFont.SYSTEM_SERIF -> FontFamily.Serif
}

@get:StringRes
val AppFont.labelRes: Int
    get() = when (this) {
        AppFont.NOTO_SERIF_SC -> R.string.font_noto_serif_sc
        AppFont.SYSTEM_DEFAULT -> R.string.font_system_default
        AppFont.SYSTEM_SERIF -> R.string.font_system_serif
    }

fun resolveFontFamily(
    fontFamilyId: String,
    customFonts: List<CustomFont>
): FontFamily {
    if (FontOption.isCustomId(fontFamilyId)) {
        val fileName = FontOption.extractFileName(fontFamilyId)
        if (fileName != null) {
            val custom = customFonts.firstOrNull { it.fileName == fileName }
            if (custom != null) {
                return custom.fontFamily
            }
        }
    }
    return AppFont.fromId(fontFamilyId).toFontFamily()
}

val LocalAppFontFamily = staticCompositionLocalOf { NotoSerifSC }

val LocalReadingTextStyles = staticCompositionLocalOf { suFeiReadingTextStyles() }

val LocalEditorTextStyles = staticCompositionLocalOf { suFeiEditorTextStyles() }
