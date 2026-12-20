package dev.wceng.sufei.data.repository

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.wceng.sufei.data.model.CustomFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomFontRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val fontsDir: File
        get() = File(context.filesDir, "custom_fonts").apply { if (!exists()) mkdirs() }

    private val _customFonts = MutableStateFlow<List<CustomFont>>(emptyList())
    val customFonts: StateFlow<List<CustomFont>> = _customFonts.asStateFlow()

    init {
        reloadCustomFonts()
    }

    fun reloadCustomFonts() {
        val files = fontsDir.listFiles { file ->
            file.isFile && (file.extension.equals("ttf", ignoreCase = true) || file.extension.equals("otf", ignoreCase = true))
        } ?: emptyArray()

        val list = files.mapNotNull { file ->
            createCustomFontFromFile(file)
        }.sortedBy { it.displayName }

        _customFonts.value = list
    }

    fun getCustomFontByFileName(fileName: String): CustomFont? {
        val file = File(fontsDir, fileName)
        if (!file.exists()) return null
        return createCustomFontFromFile(file)
    }

    suspend fun importFont(uri: Uri): Result<CustomFont> = withContext(Dispatchers.IO) {
        runCatching {
            val contentResolver = context.contentResolver
            val originalName = queryFileName(contentResolver, uri) ?: "imported_font.ttf"
            val safeName = sanitizeFileName(originalName)

            val tempFile = File(fontsDir, "temp_${System.currentTimeMillis()}.tmp")
            try {
                contentResolver.openInputStream(uri)?.use { inputStream ->
                    tempFile.outputStream().use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                } ?: throw IllegalArgumentException("Cannot open font stream")

                // 校验 1：文件头魔数二进制检查
                if (!isValidFontFileHeader(tempFile)) {
                    throw IllegalArgumentException("Invalid font file header")
                }

                // 校验 2：系统 Typeface 解析检查，避免非字体文件静默回退到 Typeface.DEFAULT
                val nativeTypeface = try {
                    Typeface.createFromFile(tempFile)
                } catch (_: Exception) {
                    null
                }
                if (nativeTypeface == null || nativeTypeface == Typeface.DEFAULT || nativeTypeface.equals(Typeface.DEFAULT)) {
                    throw IllegalArgumentException("Invalid font file format")
                }

                val destFile = File(fontsDir, safeName)
                if (destFile.exists()) {
                    destFile.delete()
                }
                if (!tempFile.renameTo(destFile)) {
                    tempFile.copyTo(destFile, overwrite = true)
                    tempFile.delete()
                }

                val customFont = createCustomFontFromFile(destFile)
                    ?: throw IllegalArgumentException("Failed to load imported font")

                reloadCustomFonts()
                customFont
            } finally {
                if (tempFile.exists()) {
                    tempFile.delete()
                }
            }
        }
    }

    suspend fun deleteFont(fileName: String): Boolean = withContext(Dispatchers.IO) {
        val file = File(fontsDir, fileName)
        val deleted = if (file.exists()) file.delete() else false
        if (deleted) {
            reloadCustomFonts()
        }
        deleted
    }

    private fun createCustomFontFromFile(file: File): CustomFont? {
        return try {
            if (!isValidFontFileHeader(file)) return null
            val nativeTypeface = Typeface.createFromFile(file) ?: return null
            if (nativeTypeface == Typeface.DEFAULT || nativeTypeface.equals(Typeface.DEFAULT)) return null

            val fontFamily = FontFamily(Font(file))
            val displayName = file.nameWithoutExtension
            CustomFont(
                fileName = file.name,
                displayName = displayName,
                file = file,
                fontFamily = fontFamily
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun queryFileName(contentResolver: android.content.ContentResolver, uri: Uri): String? {
        if (uri.scheme == "content") {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index != -1) {
                        return cursor.getString(index)
                    }
                }
            }
        }
        return uri.path?.let { File(it).name }
    }

    private fun sanitizeFileName(name: String): String {
        val clean = name.replace(Regex("[^a-zA-Z0-9_.-]"), "_")
        val ext = if (clean.endsWith(".otf", ignoreCase = true)) ".otf" else ".ttf"
        val base = clean.substringBeforeLast(".").ifBlank { "custom_font" }
        return "$base$ext"
    }
}

/**
 * 检查字体文件魔数标头是否为有效的 OpenType/TrueType 格式：
 * - 0x00 0x01 0x00 0x00 (TrueType v1)
 * - 0x00 0x02 0x00 0x00 (TrueType v2)
 * - "true" (0x74727565, Apple TrueType)
 * - "OTTO" (0x4F54544F, OpenType CFF)
 * - "ttcf" (0x74746366, TrueType Collection)
 * - "wOFF" / "wOF2" (0x774F4646 / 0x774F4632)
 */
internal fun isValidFontFileHeader(file: File): Boolean {
    if (!file.exists() || file.length() < 12) return false
    val header = ByteArray(4)
    return try {
        file.inputStream().use { input ->
            if (input.read(header) < 4) return false
        }
        val b0 = header[0].toInt() and 0xFF
        val b1 = header[1].toInt() and 0xFF
        val b2 = header[2].toInt() and 0xFF
        val b3 = header[3].toInt() and 0xFF

        // 0x00010000 / 0x00020000
        if (b0 == 0x00 && (b1 == 0x01 || b1 == 0x02) && b2 == 0x00 && b3 == 0x00) return true
        // "true" (0x74727565)
        if (b0 == 0x74 && b1 == 0x72 && b2 == 0x75 && b3 == 0x65) return true
        // "OTTO" (0x4F54544F)
        if (b0 == 0x4F && b1 == 0x54 && b2 == 0x54 && b3 == 0x4F) return true
        // "ttcf" (0x74746366)
        if (b0 == 0x74 && b1 == 0x74 && b2 == 0x63 && b3 == 0x66) return true
        // "wOFF" / "wOF2"
        if (b0 == 0x77 && b1 == 0x4F && b2 == 0x46 && (b3 == 0x46 || b3 == 0x32)) return true

        false
    } catch (_: Exception) {
        false
    }
}
