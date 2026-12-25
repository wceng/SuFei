package dev.wceng.sufei.ui.share

import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.core.content.FileProvider
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import dev.wceng.sufei.data.model.Poem
import dev.wceng.sufei.ui.theme.LocalAppFontFamily
import dev.wceng.sufei.ui.theme.LocalReadingTextStyles
import dev.wceng.sufei.ui.theme.suFeiReadingTextStyles
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

object PoemShareHelper {

    private const val SHARE_DIR = "share"
    private const val MAX_CACHE_AGE_MS = 24 * 60 * 60 * 1000L
    private const val RENDER_DENSITY = 3f
    private const val COMPOSE_TIMEOUT_MS = 3000L

    /**
     * 将专用分享卡片离屏渲染为 PNG，并通过系统分享面板分享。
     * 任意步骤失败时返回 false，由调用方回退到文字分享。
     */
    suspend fun shareCardImage(
        context: Context,
        poem: Poem,
        displayLines: List<String>,
        colorScheme: ColorScheme,
        typography: Typography,
        fontFamily: FontFamily,
        sourceText: String,
        chooserTitle: String
    ): Boolean {
        return try {
            val activity = context.findComponentActivity() ?: return false
            val bitmap = withContext(Dispatchers.Main.immediate) {
                renderShareCardBitmap(
                    activity = activity,
                    poem = poem,
                    displayLines = displayLines,
                    colorScheme = colorScheme,
                    typography = typography,
                    fontFamily = fontFamily,
                    sourceText = sourceText
                )
            } ?: return false

            val file = withContext(Dispatchers.IO) {
                writeShareImage(context, poem.id, bitmap)
            }
            withContext(Dispatchers.Main) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newUri(context.contentResolver, "poem_card", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(chooser)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /**
     * 以纯文本形式分享诗词（兜底方案）。
     */
    fun sharePoemText(
        context: Context,
        poem: Poem,
        displayLines: List<String>,
        chooserTitle: String,
        fromApp: String,
        format: String
    ) {
        try {
            val shareText = format.format(
                poem.title,
                poem.author,
                poem.dynasty,
                displayLines.joinToString("\n"),
                fromApp
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, shareText)
                type = "text/plain"
            }
            context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
        } catch (_: Exception) {
            // 无可用分享应用时忽略
        }
    }

    private suspend fun renderShareCardBitmap(
        activity: ComponentActivity,
        poem: Poem,
        displayLines: List<String>,
        colorScheme: ColorScheme,
        typography: Typography,
        fontFamily: FontFamily,
        sourceText: String
    ): Bitmap? {
        val widthPx = (SHARE_CARD_WIDTH_DP * RENDER_DENSITY).toInt()
        val heightPx = (SHARE_CARD_HEIGHT_DP * RENDER_DENSITY).toInt()
        val container = activity.findViewById<ViewGroup>(android.R.id.content) ?: return null

        val composeView = ComposeView(activity).apply {
            setViewTreeLifecycleOwner(activity)
            setViewTreeViewModelStoreOwner(activity)
            setViewTreeSavedStateRegistryOwner(activity)
            alpha = 0f
            isClickable = false
            isFocusable = false
        }
        var composed = false

        composeView.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(RENDER_DENSITY, 1f),
                LocalAppFontFamily provides fontFamily,
                // 分享图片固定使用 1.0 倍阅读样式，避免受 App 全局字号影响导致排版溢出
                LocalReadingTextStyles provides suFeiReadingTextStyles(fontFamily, 1.0f)
            ) {
                MaterialTheme(
                    colorScheme = colorScheme,
                    typography = typography
                ) {
                    SharePoemCard(
                        poem = poem,
                        displayLines = displayLines,
                        sourceText = sourceText
                    )
                    SideEffect { composed = true }
                }
            }
        }

        container.addView(composeView, ViewGroup.LayoutParams(widthPx, heightPx))
        return try {
            val isComposed = withTimeoutOrNull(COMPOSE_TIMEOUT_MS) {
                while (!composed) {
                    delay(16L)
                }
                true
            } ?: false
            if (!isComposed) return null

            // 等待一次布局帧后再手动测量绘制，确保内容按固定尺寸排版完成
            delay(32L)
            composeView.measure(
                View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
            )
            composeView.layout(0, 0, widthPx, heightPx)

            val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            composeView.draw(canvas)
            bitmap
        } finally {
            container.removeView(composeView)
        }
    }

    private fun writeShareImage(context: Context, poemId: String, bitmap: Bitmap): File {
        val dir = File(context.cacheDir, SHARE_DIR).apply { mkdirs() }
        val now = System.currentTimeMillis()
        // 清理过期的分享缓存
        dir.listFiles()?.forEach { file ->
            if (now - file.lastModified() > MAX_CACHE_AGE_MS) {
                file.delete()
            }
        }
        val safeId = poemId.replace(Regex("[^A-Za-z0-9_-]"), "_").take(64)
        val file = File(dir, "poem_${safeId}.png")
        file.outputStream().use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                error("Compress poem card image failed")
            }
        }
        return file
    }

    private fun Context.findComponentActivity(): ComponentActivity? {
        var current: Context = this
        while (current is ContextWrapper) {
            if (current is ComponentActivity) return current
            current = current.baseContext
        }
        return null
    }
}
