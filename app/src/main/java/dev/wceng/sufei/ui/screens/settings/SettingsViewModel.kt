package dev.wceng.sufei.ui.screens.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.wceng.sufei.data.model.ChineseVariant
import dev.wceng.sufei.data.model.CustomFont
import dev.wceng.sufei.data.model.DarkThemeConfig
import dev.wceng.sufei.data.model.UserPreferences
import dev.wceng.sufei.data.repository.CustomFontRepository
import dev.wceng.sufei.data.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    customFontRepository: CustomFontRepository
) : ViewModel() {

    val userPreferences: StateFlow<UserPreferences> = userPreferencesRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    val customFonts: StateFlow<List<CustomFont>> = customFontRepository.customFonts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setUseDynamicColor(use: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setUseDynamicColor(use)
        }
    }

    fun setDarkThemeConfig(config: DarkThemeConfig) {
        viewModelScope.launch {
            userPreferencesRepository.setDarkThemeConfig(config)
        }
    }

    fun setChineseVariant(variant: ChineseVariant) {
        viewModelScope.launch {
            userPreferencesRepository.setChineseVariant(variant)

            val localeTag = when (variant) {
                ChineseVariant.SIMPLIFIED -> "zh-Hans-CN"
                ChineseVariant.TRADITIONAL_HK -> "zh-Hant-HK"
                ChineseVariant.TRADITIONAL_TW -> "zh-Hant-TW"
            }
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(localeTag))
        }
    }
}
