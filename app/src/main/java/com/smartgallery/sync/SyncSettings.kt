package com.smartgallery.sync

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Settings for server sync and privacy preferences.
 * 
 * All sync features are OFF by default and must be explicitly enabled by user.
 */

private val Context.syncDataStore: DataStore<Preferences> by preferencesDataStore(name = "sync_settings")

@Singleton
class SyncSettings @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        // Master sync toggle
        private val KEY_SYNC_ENABLED = booleanPreferencesKey("sync_enabled")

        // Per-feature sync toggles
        private val KEY_FACE_FEEDBACK_SYNC = booleanPreferencesKey("face_feedback_sync")
        private val KEY_AGE_FEEDBACK_SYNC = booleanPreferencesKey("age_feedback_sync")
        private val KEY_EMOTION_FEEDBACK_SYNC = booleanPreferencesKey("emotion_feedback_sync")
        private val KEY_EMBEDDING_SYNC = booleanPreferencesKey("embedding_sync")

        // Encryption preference
        private val KEY_ENCRYPT_EMBEDDINGS = booleanPreferencesKey("encrypt_embeddings")

        // Server URL (for future use)
        private val KEY_SERVER_URL = stringPreferencesKey("server_url")

        // Device auth token placeholder
        private val KEY_DEVICE_TOKEN = stringPreferencesKey("device_token")
    }

    // ========================================================================
    // Master sync toggle
    // ========================================================================

    val isSyncEnabled: Flow<Boolean> = context.syncDataStore.data.map { prefs ->
        prefs[KEY_SYNC_ENABLED] ?: false // OFF by default
    }

    suspend fun setSyncEnabled(enabled: Boolean) {
        context.syncDataStore.edit { prefs ->
            prefs[KEY_SYNC_ENABLED] = enabled
        }
    }

    // ========================================================================
    // Per-feature toggles
    // ========================================================================

    val isFaceFeedbackSyncEnabled: Flow<Boolean> = context.syncDataStore.data.map { prefs ->
        prefs[KEY_FACE_FEEDBACK_SYNC] ?: false
    }

    suspend fun setFaceFeedbackSyncEnabled(enabled: Boolean) {
        context.syncDataStore.edit { prefs ->
            prefs[KEY_FACE_FEEDBACK_SYNC] = enabled
        }
    }

    val isAgeFeedbackSyncEnabled: Flow<Boolean> = context.syncDataStore.data.map { prefs ->
        prefs[KEY_AGE_FEEDBACK_SYNC] ?: false
    }

    suspend fun setAgeFeedbackSyncEnabled(enabled: Boolean) {
        context.syncDataStore.edit { prefs ->
            prefs[KEY_AGE_FEEDBACK_SYNC] = enabled
        }
    }

    val isEmotionFeedbackSyncEnabled: Flow<Boolean> = context.syncDataStore.data.map { prefs ->
        prefs[KEY_EMOTION_FEEDBACK_SYNC] ?: false
    }

    suspend fun setEmotionFeedbackSyncEnabled(enabled: Boolean) {
        context.syncDataStore.edit { prefs ->
            prefs[KEY_EMOTION_FEEDBACK_SYNC] = enabled
        }
    }

    val isEmbeddingSyncEnabled: Flow<Boolean> = context.syncDataStore.data.map { prefs ->
        prefs[KEY_EMBEDDING_SYNC] ?: false
    }

    suspend fun setEmbeddingSyncEnabled(enabled: Boolean) {
        context.syncDataStore.edit { prefs ->
            prefs[KEY_EMBEDDING_SYNC] = enabled
        }
    }

    // ========================================================================
    // Encryption settings
    // ========================================================================

    val encryptEmbeddings: Flow<Boolean> = context.syncDataStore.data.map { prefs ->
        prefs[KEY_ENCRYPT_EMBEDDINGS] ?: true // ON by default for privacy
    }

    suspend fun setEncryptEmbeddings(enabled: Boolean) {
        context.syncDataStore.edit { prefs ->
            prefs[KEY_ENCRYPT_EMBEDDINGS] = enabled
        }
    }

    // ========================================================================
    // Server configuration
    // ========================================================================

    val serverUrl: Flow<String?> = context.syncDataStore.data.map { prefs ->
        prefs[KEY_SERVER_URL]
    }

    suspend fun setServerUrl(url: String?) {
        context.syncDataStore.edit { prefs ->
            if (url != null) {
                prefs[KEY_SERVER_URL] = url
            } else {
                prefs.remove(KEY_SERVER_URL)
            }
        }
    }

    val deviceToken: Flow<String?> = context.syncDataStore.data.map { prefs ->
        prefs[KEY_DEVICE_TOKEN]
    }

    suspend fun setDeviceToken(token: String?) {
        context.syncDataStore.edit { prefs ->
            if (token != null) {
                prefs[KEY_DEVICE_TOKEN] = token
            } else {
                prefs.remove(KEY_DEVICE_TOKEN)
            }
        }
    }

    // ========================================================================
    // Helper to check if any sync is enabled
    // ========================================================================

    val hasAnySyncEnabled: Flow<Boolean> = context.syncDataStore.data.map { prefs ->
        val masterEnabled = prefs[KEY_SYNC_ENABLED] ?: false
        if (!masterEnabled) return@map false

        (prefs[KEY_FACE_FEEDBACK_SYNC] ?: false) ||
        (prefs[KEY_AGE_FEEDBACK_SYNC] ?: false) ||
        (prefs[KEY_EMOTION_FEEDBACK_SYNC] ?: false) ||
        (prefs[KEY_EMBEDDING_SYNC] ?: false)
    }
}

