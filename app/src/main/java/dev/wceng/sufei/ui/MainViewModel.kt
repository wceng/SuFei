package dev.wceng.sufei.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.wceng.sufei.data.model.CustomFont
import dev.wceng.sufei.data.model.DarkThemeConfig
import dev.wceng.sufei.data.repository.CustomFontRepository
import dev.wceng.sufei.data.repository.ImportRepository
import dev.wceng.sufei.data.repository.ImportState
import dev.wceng.sufei.data.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 应用级状态 ViewModel
 *
 * 集中管理主题、字体、字号等全局偏好以及初始化导入状态，
 * 让 MainActivity 只负责承载 Compose 内容。
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    userPreferencesRepository: UserPreferencesRepository,
    customFontRepository: CustomFontRepository,
    private val importRepository: ImportRepository
) : ViewModel() {

    val uiState: StateFlow<MainUiState> = combine(
        userPreferencesRepository.userPreferences,
        customFontRepository.customFonts,
        importRepository.importState
    ) { prefs, customFonts, importState ->
        MainUiState.Ready(
            darkThemeConfig = prefs.darkThemeConfig,
            useDynamicColor = prefs.useDynamicColor,
            fontFamilyId = prefs.fontFamilyId,
            customFonts = customFonts,
            fontSizeMultiplier = prefs.fontSizeMultiplier,
            importState = importState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState.Loading
    )

    init {
        viewModelScope.launch {
            importRepository.startImportIfNeeded()
        }
    }
}

sealed interface MainUiState {
    data object Loading : MainUiState

    data class Ready(
        val darkThemeConfig: DarkThemeConfig,
        val useDynamicColor: Boolean,
        val fontFamilyId: String,
        val customFonts: List<CustomFont>,
        val fontSizeMultiplier: Float,
        val importState: ImportState
    ) : MainUiState
}
