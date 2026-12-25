package dev.wceng.sufei.ui.screens.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wceng.sufei.R
import dev.wceng.sufei.data.repository.ImportState
import dev.wceng.sufei.ui.theme.SuFeiTheme

@Composable
fun SplashContent(importState: ImportState) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // App 名称 (Logo)
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = 8.sp
                )
            )

            Spacer(modifier = Modifier.height(64.dp))

            // 导入状态展示
            when (importState) {
                is ImportState.Importing -> {
                    val message = when {
                        importState.progress < 0.33f -> stringResource(R.string.splash_loading_1)
                        importState.progress < 0.66f -> stringResource(R.string.splash_loading_2)
                        else -> stringResource(R.string.splash_loading_3)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(200.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { importState.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                        )
                    }
                }
                is ImportState.Error -> {
                    val errorMessage = if (!importState.detail.isNullOrBlank()) {
                        stringResource(R.string.splash_import_failed_detail, importState.detail)
                    } else {
                        stringResource(R.string.splash_import_failed)
                    }
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                else -> {}
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SplashContentPreview() {
    SuFeiTheme {
        SplashContent(
            importState = ImportState.Importing(0.45f)
        )
    }
}
