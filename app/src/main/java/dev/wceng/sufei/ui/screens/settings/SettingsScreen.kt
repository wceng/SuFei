package dev.wceng.sufei.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.wceng.sufei.BuildConfig
import dev.wceng.sufei.R
import dev.wceng.sufei.data.model.ChineseVariant
import dev.wceng.sufei.data.model.CustomFont
import dev.wceng.sufei.data.model.DarkThemeConfig
import dev.wceng.sufei.data.model.FontOption
import dev.wceng.sufei.data.model.UserPreferences
import dev.wceng.sufei.ui.theme.SuFeiTheme
import dev.wceng.sufei.ui.theme.labelRes
import dev.wceng.sufei.util.FeedbackLinkBuilder
import dev.wceng.sufei.util.ProjectLinks
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    onReadingFontClick: () -> Unit,
    onFontSizeClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val userPreferences by viewModel.userPreferences.collectAsState()
    val customFonts by viewModel.customFonts.collectAsState()

    val feedbackNoBrowserMsg = stringResource(R.string.feedback_no_browser)
    val linkClipboardLabel = stringResource(R.string.link_clipboard_label)

    val showMessage: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    val openExternalLink: (String) -> Unit = { url ->
        val uri = Uri.parse(url)
        if (!launchBrowser(context, uri)) {
            copyToClipboard(context, uri.toString(), linkClipboardLabel)
            showMessage(feedbackNoBrowserMsg)
        }
    }

    SettingsContent(
        userPreferences = userPreferences,
        customFonts = customFonts,
        snackbarHostState = snackbarHostState,
        onReadingFontClick = onReadingFontClick,
        onFontSizeClick = onFontSizeClick,
        onDynamicColorToggle = viewModel::setUseDynamicColor,
        onChineseVariantChange = viewModel::setChineseVariant,
        onDarkThemeConfigChange = viewModel::setDarkThemeConfig,
        onGitHubClick = { openExternalLink(ProjectLinks.GITHUB_HOME) },
        onFdroidClick = { openExternalLink(ProjectLinks.FDROID_PAGE) },
        onSubmitIssue = {
            openExternalLink(FeedbackLinkBuilder.buildIssueUri(title = "").toString())
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    userPreferences: UserPreferences,
    customFonts: List<CustomFont>,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onReadingFontClick: () -> Unit,
    onFontSizeClick: () -> Unit,
    onDynamicColorToggle: (Boolean) -> Unit,
    onChineseVariantChange: (ChineseVariant) -> Unit,
    onDarkThemeConfigChange: (DarkThemeConfig) -> Unit,
    onGitHubClick: () -> Unit,
    onFdroidClick: () -> Unit,
    onSubmitIssue: () -> Unit
) {
    var showVariantDialog by rememberSaveable { mutableStateOf(false) }
    var showDarkModeDialog by rememberSaveable { mutableStateOf(false) }

    val currentFontLabel = remember(userPreferences.fontFamilyId, customFonts) {
        if (FontOption.isCustomId(userPreferences.fontFamilyId)) {
            val fileName = FontOption.extractFileName(userPreferences.fontFamilyId)
            customFonts.firstOrNull { it.fileName == fileName }?.displayName
        } else {
            null
        }
    } ?: stringResource(userPreferences.builtInFont.labelRes)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // 阅读偏好组
            SettingsSection(title = stringResource(R.string.settings_section_reading)) {
                SettingsValueRow(
                    label = stringResource(R.string.settings_font_family),
                    value = currentFontLabel,
                    onClick = onReadingFontClick
                )
                SettingsRowDivider()
                SettingsValueRow(
                    label = stringResource(R.string.settings_font_size),
                    value = stringResource(
                        R.string.font_size_percent,
                        (userPreferences.fontSizeMultiplier * 100).roundToInt()
                    ),
                    onClick = onFontSizeClick
                )
                SettingsRowDivider()
                SettingsValueRow(
                    label = stringResource(R.string.settings_chinese_variant),
                    value = userPreferences.chineseVariant.displayName(),
                    onClick = { showVariantDialog = true }
                )
            }

            // 外观组
            Spacer(modifier = Modifier.height(24.dp))
            SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                SettingsValueRow(
                    label = stringResource(R.string.settings_dark_mode),
                    value = userPreferences.darkThemeConfig.displayName(),
                    onClick = { showDarkModeDialog = true }
                )
                SettingsRowDivider()
                SettingsSwitchRow(
                    label = stringResource(R.string.settings_dynamic_color),
                    checked = userPreferences.useDynamicColor,
                    onCheckedChange = onDynamicColorToggle
                )
            }

            // 反馈与建议
            Spacer(modifier = Modifier.height(24.dp))
            SettingsSection(title = stringResource(R.string.settings_section_feedback)) {
                SettingsLinkRow(
                    title = stringResource(R.string.settings_feedback_issue),
                    summary = stringResource(R.string.settings_feedback_issue_summary),
                    onClick = onSubmitIssue
                )
            }

            // 关于
            Spacer(modifier = Modifier.height(24.dp))
            SettingsSection(title = stringResource(R.string.settings_section_about)) {
                SettingsInfoRow(
                    label = stringResource(R.string.settings_version_label),
                    value = BuildConfig.VERSION_NAME
                )
                SettingsRowDivider()
                SettingsLinkRow(
                    title = stringResource(R.string.settings_github),
                    summary = stringResource(R.string.settings_github_summary),
                    onClick = onGitHubClick
                )
                SettingsRowDivider()
                SettingsLinkRow(
                    title = stringResource(R.string.settings_fdroid),
                    summary = stringResource(R.string.settings_fdroid_summary),
                    onClick = onFdroidClick
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showVariantDialog) {
        SettingsSingleChoiceDialog(
            title = stringResource(R.string.settings_chinese_variant),
            options = ChineseVariant.entries,
            selected = userPreferences.chineseVariant,
            optionLabel = { it.displayName() },
            onSelect = {
                onChineseVariantChange(it)
                showVariantDialog = false
            },
            onDismiss = { showVariantDialog = false }
        )
    }

    if (showDarkModeDialog) {
        SettingsSingleChoiceDialog(
            title = stringResource(R.string.settings_dark_mode),
            options = DarkThemeConfig.entries,
            selected = userPreferences.darkThemeConfig,
            optionLabel = { it.displayName() },
            onSelect = {
                onDarkThemeConfigChange(it)
                showDarkModeDialog = false
            },
            onDismiss = { showDarkModeDialog = false }
        )
    }
}

/**
 * 繁简转换选项文案映射（在 UI 层关联字符串资源，避免模型持有资源引用）
 */
@Composable
private fun ChineseVariant.displayName(): String = stringResource(
    when (this) {
        ChineseVariant.SIMPLIFIED -> R.string.variant_simplified
        ChineseVariant.TRADITIONAL_HK -> R.string.variant_traditional_hk
        ChineseVariant.TRADITIONAL_TW -> R.string.variant_traditional_tw
    }
)

/**
 * 暗色模式选项文案映射（在 UI 层关联字符串资源，避免模型持有资源引用）
 */
@Composable
private fun DarkThemeConfig.displayName(): String = stringResource(
    when (this) {
        DarkThemeConfig.FOLLOW_SYSTEM -> R.string.dark_mode_follow_system
        DarkThemeConfig.LIGHT -> R.string.dark_mode_light
        DarkThemeConfig.DARK -> R.string.dark_mode_dark
    }
)

/**
 * 弱化的分组标题 + 同组设置项容器
 */
@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

@Composable
private fun SettingsValueRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsInfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsLinkRow(
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun <T> SettingsSingleChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = option == selected,
                            onClick = { onSelect(option) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = optionLabel(option), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

private fun launchBrowser(context: Context, uri: Uri): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    true
} catch (e: ActivityNotFoundException) {
    false
}

private fun copyToClipboard(context: Context, text: String, label: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(
        ClipData.newPlainText(label, text)
    )
}

@Preview(showBackground = true)
@Composable
fun SettingsContentPreview() {
    SuFeiTheme {
        SettingsContent(
            userPreferences = UserPreferences(),
            customFonts = emptyList(),
            onReadingFontClick = {},
            onFontSizeClick = {},
            onDynamicColorToggle = {},
            onChineseVariantChange = {},
            onDarkThemeConfigChange = {},
            onGitHubClick = {},
            onFdroidClick = {},
            onSubmitIssue = {}
        )
    }
}
