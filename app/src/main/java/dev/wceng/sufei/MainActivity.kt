package dev.wceng.sufei

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dev.wceng.sufei.data.model.DarkThemeConfig
import dev.wceng.sufei.data.repository.ImportState
import dev.wceng.sufei.ui.MainUiState
import dev.wceng.sufei.ui.MainViewModel
import dev.wceng.sufei.ui.SuFeiApp
import dev.wceng.sufei.ui.navigation.Detail
import dev.wceng.sufei.ui.navigation.EntryProviderInstaller
import dev.wceng.sufei.ui.navigation.Explore
import dev.wceng.sufei.ui.navigation.Navigator
import dev.wceng.sufei.ui.screens.splash.SplashContent
import dev.wceng.sufei.ui.theme.SuFeiTheme
import dev.wceng.sufei.widget.DailyPoemWidgetReceiver
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    // 注入 Hilt 管理的全局导航器
    @Inject
    lateinit var navigator: Navigator

    // 注入所有模块注册的导航入口
    @Inject
    lateinit var entryProviderScopes: Set<@JvmSuppressWildcards EntryProviderInstaller>

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            when (val state = uiState) {
                MainUiState.Loading -> {
                    // 偏好尚未加载完成，保持与系统闪屏一致的品牌启动画面
                    SuFeiTheme(dynamicColor = false) {
                        SplashContent(importState = ImportState.Idle)
                    }
                }

                is MainUiState.Ready -> {
                    val darkTheme = when (state.darkThemeConfig) {
                        DarkThemeConfig.FOLLOW_SYSTEM -> isSystemInDarkTheme()
                        DarkThemeConfig.LIGHT -> false
                        DarkThemeConfig.DARK -> true
                    }

                    // 强制亮色/暗色时同步系统栏图标颜色
                    SideEffect {
                        WindowCompat.getInsetsController(window, window.decorView).apply {
                            isAppearanceLightStatusBars = !darkTheme
                            isAppearanceLightNavigationBars = !darkTheme
                        }
                    }

                    SuFeiTheme(
                        darkTheme = darkTheme,
                        dynamicColor = state.useDynamicColor,
                        fontFamilyId = state.fontFamilyId,
                        customFonts = state.customFonts,
                        fontSizeMultiplier = state.fontSizeMultiplier
                    ) {
                        if (state.importState is ImportState.Success) {
                            LaunchedEffect(Unit) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                                    GlanceAppWidgetManager(this@MainActivity)
                                        .setWidgetPreviews(
                                            DailyPoemWidgetReceiver::class,
                                        )
                                }
                            }

                            // 使用注入的单例 navigator，确保全站状态同步
                            SuFeiApp(
                                navigator = navigator,
                                entryProviderScopes = entryProviderScopes
                            )
                        } else {
                            SplashContent(importState = state.importState)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return

        // Widget click 通过 actionStartActivity 传递 poem_id extra，不设置 action
        val poemId = intent.getStringExtra("poem_id")
        if (poemId != null) {
            navigator.goTo(Detail(id = poemId))
            return
        }

        when (intent.action) {
            Intent.ACTION_PROCESS_TEXT -> {
                val query = intent.getStringExtra(Intent.EXTRA_PROCESS_TEXT)
                navigator.goTo(Explore(query = query))
            }

            Intent.ACTION_VIEW -> {
                val data = intent.data
                if (data?.scheme == "sufei" && data.host == "explore") {
                    val query = data.getQueryParameter("query")
                    val tag = data.getQueryParameter("tag")
                    val tune = data.getQueryParameter("tune")
                    val dynasty = data.getQueryParameter("dynasty")
                    navigator.goTo(
                        Explore(
                            query = query,
                            tag = tag,
                            tune = tune,
                            dynasty = dynasty
                        )
                    )
                }
            }
        }
    }
}
