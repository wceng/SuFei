package dev.wceng.sufei.data.repository

import dev.wceng.sufei.data.model.AppFont
import dev.wceng.sufei.data.model.ChineseVariant
import dev.wceng.sufei.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow

/**
 * 用户偏好仓库接口
 */
interface UserPreferencesRepository {
    val userPreferences: Flow<UserPreferences>

    suspend fun toggleFavorite(poemId: String, isFavorite: Boolean)
    suspend fun addUserPoem(poemId: String)
    suspend fun removeUserPoem(poemId: String)
    suspend fun setFontSizeMultiplier(multiplier: Float)
    suspend fun setLineHeightMultiplier(multiplier: Float)
    suspend fun setUseDynamicColor(use: Boolean)
    suspend fun setFontFamily(font: AppFont)
    suspend fun setChineseVariant(variant: ChineseVariant)
    suspend fun updateDailyPoem(poemId: String, timestamp: Long)
}
