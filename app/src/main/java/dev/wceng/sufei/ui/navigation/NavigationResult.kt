package dev.wceng.sufei.ui.navigation

/** 页面返回时携带给上一页面的导航结果 */
sealed interface NavigationResult {
    data class PoemSaved(
        val poemId: String,
        val isEdit: Boolean
    ) : NavigationResult
}
