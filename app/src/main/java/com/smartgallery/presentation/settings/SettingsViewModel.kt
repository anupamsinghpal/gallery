package com.smartgallery.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgallery.settings.AppSettings
import com.smartgallery.settings.ThemeMode
import com.smartgallery.sync.SyncSettings
import com.smartgallery.data.local.db.dao.SyncQueueDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val appSettings: AppSettings,
    private val syncSettings: SyncSettings,
    private val syncQueueDao: SyncQueueDao,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        observeSettings()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            combine(
                appSettings.themeMode,
                syncSettings.isSyncEnabled,
                syncSettings.isFaceFeedbackSyncEnabled,
                syncSettings.isAgeFeedbackSyncEnabled,
                syncSettings.isEmotionFeedbackSyncEnabled,
                syncSettings.isEmbeddingSyncEnabled,
                syncSettings.encryptEmbeddings,
                syncQueueDao.getPendingCount(),
                syncQueueDao.getFailedCount(),
            ) { values ->
                SettingsUiState(
                    themeMode = values[0] as ThemeMode,
                    syncEnabled = values[1] as Boolean,
                    faceFeedbackSync = values[2] as Boolean,
                    ageFeedbackSync = values[3] as Boolean,
                    emotionFeedbackSync = values[4] as Boolean,
                    embeddingSync = values[5] as Boolean,
                    encryptEmbeddings = values[6] as Boolean,
                    pendingSyncCount = values[7] as Int,
                    failedSyncCount = values[8] as Int,
                )
            }.collect { latest ->
                _uiState.update { latest }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            appSettings.setThemeMode(mode)
        }
    }

    fun setSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            syncSettings.setSyncEnabled(enabled)
        }
    }

    fun setFaceFeedbackSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            syncSettings.setFaceFeedbackSyncEnabled(enabled)
        }
    }

    fun setAgeFeedbackSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            syncSettings.setAgeFeedbackSyncEnabled(enabled)
        }
    }

    fun setEmotionFeedbackSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            syncSettings.setEmotionFeedbackSyncEnabled(enabled)
        }
    }

    fun setEmbeddingSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            syncSettings.setEmbeddingSyncEnabled(enabled)
        }
    }

    fun setEncryptEmbeddings(enabled: Boolean) {
        viewModelScope.launch {
            syncSettings.setEncryptEmbeddings(enabled)
        }
    }
}

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val syncEnabled: Boolean = false,
    val faceFeedbackSync: Boolean = false,
    val ageFeedbackSync: Boolean = false,
    val emotionFeedbackSync: Boolean = false,
    val embeddingSync: Boolean = false,
    val encryptEmbeddings: Boolean = true,
    val pendingSyncCount: Int = 0,
    val failedSyncCount: Int = 0,
)