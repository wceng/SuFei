package dev.wceng.sufei.data.model

import androidx.compose.ui.text.font.FontFamily
import java.io.File

/**
 * 用户自定义导入的字体文件模型
 */
data class CustomFont(
    val fileName: String,
    val displayName: String,
    val file: File,
    val fontFamily: FontFamily
)

/**
 * 统一的字体选项模型（兼具内置字体与自定义导入字体）
 */
sealed interface FontOption {
    val id: String

    data class BuiltIn(val appFont: AppFont) : FontOption {
        override val id: String = appFont.id
    }

    data class Custom(val customFont: CustomFont) : FontOption {
        override val id: String = "custom:${customFont.fileName}"
    }

    companion object {
        const val CUSTOM_PREFIX = "custom:"

        fun isCustomId(id: String?): Boolean {
            return !id.isNullOrBlank() && id.startsWith(CUSTOM_PREFIX)
        }

        fun extractFileName(id: String?): String? {
            if (!isCustomId(id)) return null
            return id?.removePrefix(CUSTOM_PREFIX)
        }
    }
}
