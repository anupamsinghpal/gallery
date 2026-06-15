package com.smartgallery.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartgallery.settings.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(modifier = Modifier.padding(top = 8.dp))

            SectionCard(title = "Appearance") {
                ThemeModeRow(
                    label = "System default",
                    selected = uiState.themeMode == ThemeMode.SYSTEM,
                    onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) },
                )
                ThemeModeRow(
                    label = "Light",
                    selected = uiState.themeMode == ThemeMode.LIGHT,
                    onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                )
                ThemeModeRow(
                    label = "Dark",
                    selected = uiState.themeMode == ThemeMode.DARK,
                    onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                )
            }

            Spacer(modifier = Modifier.padding(top = 12.dp))

            SectionCard(
                title = "Sync & Privacy",
                badge = when {
                    uiState.failedSyncCount > 0 -> SectionBadge(uiState.failedSyncCount, isError = true)
                    uiState.pendingSyncCount > 0 -> SectionBadge(uiState.pendingSyncCount, isError = false)
                    else -> null
                },
            ) {
                SettingsSwitchRow(
                    title = "Enable sync",
                    subtitle = "Keep OFF if you only want on-device processing.",
                    checked = uiState.syncEnabled,
                    onCheckedChange = viewModel::setSyncEnabled,
                )
                SettingsSwitchRow(
                    title = "Sync face feedback",
                    checked = uiState.faceFeedbackSync,
                    enabled = uiState.syncEnabled,
                    onCheckedChange = viewModel::setFaceFeedbackSyncEnabled,
                )
                SettingsSwitchRow(
                    title = "Sync age feedback",
                    checked = uiState.ageFeedbackSync,
                    enabled = uiState.syncEnabled,
                    onCheckedChange = viewModel::setAgeFeedbackSyncEnabled,
                )
                SettingsSwitchRow(
                    title = "Sync emotion feedback",
                    checked = uiState.emotionFeedbackSync,
                    enabled = uiState.syncEnabled,
                    onCheckedChange = viewModel::setEmotionFeedbackSyncEnabled,
                )
                SettingsSwitchRow(
                    title = "Sync embeddings",
                    subtitle = "Only encrypted embeddings should be synced.",
                    checked = uiState.embeddingSync,
                    enabled = uiState.syncEnabled,
                    onCheckedChange = viewModel::setEmbeddingSyncEnabled,
                )
                SettingsSwitchRow(
                    title = "Encrypt embeddings",
                    checked = uiState.encryptEmbeddings,
                    enabled = uiState.syncEnabled,
                    onCheckedChange = viewModel::setEncryptEmbeddings,
                )
            }

            Spacer(modifier = Modifier.padding(top = 16.dp))
        }
    }
}

private data class SectionBadge(val count: Int, val isError: Boolean)

@Composable
private fun SectionCard(
    title: String,
    badge: SectionBadge? = null,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (badge != null) {
                    Badge(
                        containerColor = if (badge.isError)
                            MaterialTheme.colorScheme.error
                        else
                            MaterialTheme.colorScheme.primary,
                    ) {
                        Text(
                            text = badge.count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.padding(top = 8.dp))
            content()
        }
    }
}

@Composable
private fun ThemeModeRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        RadioButton(selected = selected, onClick = onClick)
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}