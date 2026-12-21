package dev.wceng.sufei.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import dev.wceng.sufei.data.model.FontOption
import dev.wceng.sufei.data.model.UserPreferences
import dev.wceng.sufei.ui.theme.SuFeiTheme
import dev.wceng.sufei.ui.theme.labelRes
import dev.wceng.sufei.util.FeedbackLinkBuilder
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val userPreferences by viewModel.userPreferences.collectAsState()
    val customFonts by viewModel.customFonts.collectAsState()
    var showIssueDialog by rememberSaveable { mutableStateOf(false) }
    var draftIssueTitle by rememberSaveable { mutableStateOf("") }
    var draftIssueContent by rememberSaveable { mutableStateOf("") }

    val fontImportSuccessMsg = stringResource(R.string.font_import_success)
    val fontImportFailedMsg = stringResource(R.string.font_import_failed)
    val fontDeleteFallbackMsg = stringResource(R.string.font_delete_fallback_toast)
    val feedbackLongContentCopiedMsg = stringResource(R.string.feedback_long_content_copied)
    val feedbackNoBrowserMsg = stringResource(R.string.feedback_no_browser)

    val showMessage: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    val fontMimeTypes = remember {
        arrayOf(
            "font/*",
            "font/ttf",
            "font/otf",
            "font/sfnt",
            "application/x-font-ttf",
            "application/x-font-otf",
            "application/x-font-opentype"
        )
    }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFont(uri) { result ->
                if (result.isSuccess) {
                    showMessage(fontImportSuccessMsg)
                } else {
                    showMessage(fontImportFailedMsg)
                }
            }
        }
    }

    SettingsContent(
        userPreferences = userPreferences,
        customFonts = customFonts,
        snackbarHostState = snackbarHostState,
        onFontSizeChange = viewModel::setFontSizeMultiplier,
        onLineHeightChange = viewModel::setLineHeightMultiplier,
        onDynamicColorToggle = viewModel::setUseDynamicColor,
        onSelectFontId = viewModel::setFontFamilyId,
        onImportFontClick = { fontPickerLauncher.launch(fontMimeTypes) },
        onDeleteCustomFont = { custom ->
            viewModel.deleteFont(custom.fileName) { wasCurrentActive ->
                if (wasCurrentActive) {
                    showMessage(fontDeleteFallbackMsg)
                }
            }
        },
        onChineseVariantChange = viewModel::setChineseVariant,
        onSubmitIssue = { showIssueDialog = true }
    )

    if (showIssueDialog) {
        IssueFeedbackDialog(
            title = draftIssueTitle,
            content = draftIssueContent,
            onTitleChange = { draftIssueTitle = it },
            onContentChange = { draftIssueContent = it },
            onDismiss = { showIssueDialog = false },
            onSubmit = { title, content ->
                showIssueDialog = false
                openGitHubIssue(
                    context = context,
                    title = title,
                    content = content,
                    onShowSnackbar = showMessage,
                    longContentCopiedMsg = feedbackLongContentCopiedMsg,
                    noBrowserMsg = feedbackNoBrowserMsg
                )
                draftIssueTitle = ""
                draftIssueContent = ""
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    userPreferences: UserPreferences,
    customFonts: List<CustomFont>,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onFontSizeChange: (Float) -> Unit,
    onLineHeightChange: (Float) -> Unit,
    onDynamicColorToggle: (Boolean) -> Unit,
    onSelectFontId: (String) -> Unit,
    onImportFontClick: () -> Unit,
    onDeleteCustomFont: (CustomFont) -> Unit,
    onChineseVariantChange: (ChineseVariant) -> Unit,
    onSubmitIssue: () -> Unit
) {
    var showFontDialog by rememberSaveable { mutableStateOf(false) }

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
                        stringResource(R.string.settings_title), 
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
                .padding(16.dp)
        ) {
            // 阅读偏好组
            SettingsSectionTitle(title = stringResource(R.string.settings_section_reading), icon = Icons.Default.TextFormat)

            SettingsValueItem(
                label = stringResource(R.string.settings_font_family),
                value = currentFontLabel,
                onClick = { showFontDialog = true }
            )
            
            SettingsSliderItem(
                label = stringResource(R.string.settings_font_size),
                value = userPreferences.fontSizeMultiplier,
                onValueChange = onFontSizeChange,
                valueRange = 0.8f..1.5f
            )

            SettingsSliderItem(
                label = stringResource(R.string.settings_line_height),
                value = userPreferences.lineHeightMultiplier,
                onValueChange = onLineHeightChange,
                valueRange = 1.0f..2.5f
            )

            SettingsSelectionItem(
                label = stringResource(R.string.settings_chinese_variant),
                options = ChineseVariant.entries,
                selectedOption = userPreferences.chineseVariant,
                onOptionSelected = onChineseVariantChange,
                optionLabel = { stringResource(it.labelRes) }
            )

            // 外观组
            Spacer(modifier = Modifier.height(24.dp))
            SettingsSectionTitle(title = stringResource(R.string.settings_section_appearance), icon = Icons.Default.Palette)

            SettingsSwitchItem(
                label = stringResource(R.string.settings_dynamic_color),
                checked = userPreferences.useDynamicColor,
                onCheckedChange = onDynamicColorToggle
            )

            // 反馈与建议
            Spacer(modifier = Modifier.height(24.dp))
            SettingsSectionTitle(
                title = stringResource(R.string.settings_section_feedback),
                icon = Icons.Default.Feedback
            )

            SettingsClickItem(
                title = stringResource(R.string.settings_feedback_issue),
                summary = stringResource(R.string.settings_feedback_issue_summary),
                onClick = onSubmitIssue
            )
            
            // 更多信息
            Spacer(modifier = Modifier.height(48.dp))
            Text(
                text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
        }
    }

    if (showFontDialog) {
        FontFamilyDialog(
            selectedFontId = userPreferences.fontFamilyId,
            customFonts = customFonts,
            onSelectFontId = onSelectFontId,
            onImportClick = {
                showFontDialog = false
                onImportFontClick()
            },
            onDeleteFont = onDeleteCustomFont,
            onDismiss = { showFontDialog = false }
        )
    }
}

@Composable
private fun SettingsSectionTitle(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun SettingsClickItem(
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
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
private fun SettingsSliderItem(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>
) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun SettingsSwitchItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsValueItem(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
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
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun <T> SettingsSelectionItem(
    label: String,
    options: List<T>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    optionLabel: @Composable (T) -> String
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .clickable { expanded = true },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        
        Box {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = optionLabel(selectedOption),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(optionLabel(option)) },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

private fun openGitHubIssue(
    context: Context,
    title: String,
    content: String,
    onShowSnackbar: (String) -> Unit,
    longContentCopiedMsg: String,
    noBrowserMsg: String
) {
    val issueUri = FeedbackLinkBuilder.buildIssueUri(title, content)
    if (FeedbackLinkBuilder.isUrlTooLong(issueUri)) {
        val fallbackUri = FeedbackLinkBuilder.buildIssueUri(title)
        if (launchBrowser(context, fallbackUri)) {
            copyToClipboard(context, content)
            onShowSnackbar(longContentCopiedMsg)
        } else {
            copyToClipboard(context, fallbackUri.toString())
            onShowSnackbar(noBrowserMsg)
        }
        return
    }

    if (!launchBrowser(context, issueUri)) {
        copyToClipboard(context, issueUri.toString())
        onShowSnackbar(noBrowserMsg)
    }
}

private fun launchBrowser(context: Context, uri: Uri): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    true
} catch (e: ActivityNotFoundException) {
    false
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(
        ClipData.newPlainText(context.getString(R.string.feedback_clipboard_label), text)
    )
}

@Preview(showBackground = true)
@Composable
fun SettingsContentPreview() {
    SuFeiTheme {
        SettingsContent(
            userPreferences = UserPreferences(),
            customFonts = emptyList(),
            onFontSizeChange = {},
            onLineHeightChange = {},
            onDynamicColorToggle = {},
            onSelectFontId = {},
            onImportFontClick = {},
            onDeleteCustomFont = {},
            onChineseVariantChange = {},
            onSubmitIssue = {}
        )
    }
}
