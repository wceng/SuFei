package dev.wceng.sufei.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.wceng.sufei.R
import dev.wceng.sufei.data.model.AppFont
import dev.wceng.sufei.data.model.CustomFont
import dev.wceng.sufei.data.model.FontOption
import dev.wceng.sufei.ui.components.SwipeAction
import dev.wceng.sufei.ui.components.SwipeActionsRow
import dev.wceng.sufei.ui.theme.labelRes
import dev.wceng.sufei.ui.theme.toFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingFontScreen(
    onBack: () -> Unit,
    viewModel: ReadingFontViewModel = hiltViewModel()
) {
    val userPreferences by viewModel.userPreferences.collectAsState()
    val customFonts by viewModel.customFonts.collectAsState()

    var openedSwipeId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<CustomFont?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val importSuccessMsg = stringResource(R.string.font_import_success)
    val importFailedMsg = stringResource(R.string.font_import_failed)
    val deleteFallbackMsg = stringResource(R.string.font_delete_fallback_toast)
    val sampleText = stringResource(R.string.font_preview_sample)
    val deleteLabel = stringResource(R.string.action_delete)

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
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (result.isSuccess) importSuccessMsg else importFailedMsg
                    )
                }
            }
        }
    }

    val selectedFontId = userPreferences.fontFamilyId

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_font_family),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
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
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 24.dp)
        ) {
            // 内置字体
            FontSectionTitle(title = stringResource(R.string.font_section_builtin))
            AppFont.entries.forEachIndexed { index, appFont ->
                if (index > 0) {
                    FontRowDivider()
                }
                FontListItem(
                    name = stringResource(appFont.labelRes),
                    fontFamily = appFont.toFontFamily(),
                    sampleText = sampleText,
                    selected = appFont.id == selectedFontId,
                    onSelect = { viewModel.setFontFamilyId(appFont.id) }
                )
            }

            // 已导入字体
            if (customFonts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                FontSectionTitle(title = stringResource(R.string.font_section_custom))
                customFonts.forEachIndexed { index, custom ->
                    if (index > 0) {
                        FontRowDivider()
                    }
                    val customId = FontOption.Custom(custom).id
                    SwipeActionsRow(
                        actions = listOf(
                            SwipeAction(
                                label = deleteLabel,
                                icon = Icons.Default.Delete,
                                onClick = { pendingDelete = custom },
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ),
                        isOpen = openedSwipeId == customId,
                        onOpenChanged = { open ->
                            openedSwipeId = if (open) customId else null
                        }
                    ) {
                        FontListItem(
                            name = custom.displayName,
                            fontFamily = custom.fontFamily,
                            sampleText = sampleText,
                            selected = customId == selectedFontId,
                            onSelect = { viewModel.setFontFamilyId(customId) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedButton(
                onClick = { fontPickerLauncher.launch(fontMimeTypes) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.font_import_action),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.font_import_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }

    pendingDelete?.let { fontToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.font_delete_title)) },
            text = {
                Text(stringResource(R.string.font_delete_message, fontToDelete.displayName))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val fileName = fontToDelete.fileName
                        pendingDelete = null
                        openedSwipeId = null
                        viewModel.deleteFont(fileName) { wasCurrentActive ->
                            if (wasCurrentActive) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(deleteFallbackMsg)
                                }
                            }
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun FontSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun FontRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

@Composable
private fun FontListItem(
    name: String,
    fontFamily: FontFamily,
    sampleText: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onSelect),
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.background
        ),
        leadingContent = {
            RadioButton(
                selected = selected,
                onClick = onSelect
            )
        },
        headlineContent = {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Medium
                )
            )
        },
        supportingContent = {
            Text(
                text = sampleText,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
}

