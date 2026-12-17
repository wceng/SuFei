package dev.wceng.sufei.widget

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.background
import dev.wceng.sufei.R
import dev.wceng.sufei.ui.theme.FeihongColor

val LocalFeihongColor = staticCompositionLocalOf { FeihongColor }

@Composable
fun widgetBackgroundModifier(): GlanceModifier {
    return if (Build.VERSION.SDK_INT >= 31) {
        GlanceModifier.background(GlanceTheme.colors.background)
    } else {
        GlanceModifier.background(ImageProvider(R.drawable.widget_bg))
    }
}
