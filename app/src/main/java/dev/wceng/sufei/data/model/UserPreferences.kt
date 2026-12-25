package dev.wceng.sufei.data.model

/**
 * 用户偏好模型 (业务层使用)
 */
data class UserPreferences(
    val favorites: Map<String, Long> = emptyMap(),
    val userPoems: Map<String, Long> = emptyMap(),
    val fontSizeMultiplier: Float = 1.0f,
    val lineHeightMultiplier: Float = 1.0f,
    val useDynamicColor: Boolean = true,
    val fontFamilyId: String = AppFont.NOTO_SERIF_SC.id,
    val dailyPoemId: String = "",
    val lastUpdateMillis: Long = 0L,
    val chineseVariant: ChineseVariant = ChineseVariant.SIMPLIFIED,
    val darkThemeConfig: DarkThemeConfig = DarkThemeConfig.FOLLOW_SYSTEM,
    val pinnedWidgetPoems: Map<Int, String> = emptyMap()
) {
    val builtInFont: AppFont get() = AppFont.fromId(fontFamilyId)
}

enum class ChineseVariant {
    SIMPLIFIED,
    TRADITIONAL_HK,
    TRADITIONAL_TW
}
