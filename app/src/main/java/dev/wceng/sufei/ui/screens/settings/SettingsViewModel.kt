package dev.wceng.sufei.ui.screens.settings

import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.wceng.sufei.data.model.AppFont
import dev.wceng.sufei.data.model.ChineseVariant
import dev.wceng.sufei.data.model.CustomFont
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
    private val customFontRepository: CustomFontRepository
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

    fun setFontSizeMultiplier(multiplier: Float) {
        viewModelScope.launch {
            userPreferencesRepository.setFontSizeMultiplier(multiplier)
        }
    }

    fun setLineHeightMultiplier(multiplier: Float) {
        viewModelScope.launch {
            userPreferencesRepository.setLineHeightMultiplier(multiplier)
        }
    }

    fun setUseDynamicColor(use: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setUseDynamicColor(use)
        }
    }

    fun setFontFamilyId(id: String) {
        viewModelScope.launch {
            userPreferencesRepository.setFontFamilyId(id)
        }
    }

    fun importFont(uri: Uri, onResult: (Result<CustomFont>) -> Unit) {
        viewModelScope.launch {
            val result = customFontRepository.importFont(uri)
            if (result.isSuccess) {
                val customFont = result.getOrNull()
                if (customFont != null) {
                    userPreferencesRepository.setFontFamilyId("custom:${customFont.fileName}")
                }
            }
            onResult(result)
        }
    }

    fun deleteFont(fileName: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val currentPrefs = userPreferences.value
            val isCurrentActive = currentPrefs.fontFamilyId == "custom:$fileName"
            val deleted = customFontRepository.deleteFont(fileName)
            if (deleted && isCurrentActive) {
                userPreferencesRepository.setFontFamilyId(AppFont.NOTO_SERIF_SC.id)
            }
            onResult(isCurrentActive)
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
