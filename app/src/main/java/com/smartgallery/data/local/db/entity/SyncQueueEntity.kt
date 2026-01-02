package com.smartgallery.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Sync queue for future server integration.
 * Stores pending sync operations with retry logic.
 */
@Entity(
    tableName = "sync_queue",
    indices = [
        Index(value = ["status"]),
        Index(value = ["sync_type"]),
        Index(value = ["created_at"]),
    ]
)
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "sync_type")
    val syncType: String, // "FACE_FEEDBACK", "AGE_FEEDBACK", "EMOTION_FEEDBACK", "EMBEDDING_UPLOAD"

    @ColumnInfo(name = "payload")
    val payload: String, // JSON payload to send

    @ColumnInfo(name = "status")
    val status: String = SyncStatus.PENDING.name,

    @ColumnInfo(name = "retry_count")
    val retryCount: Int = 0,

    @ColumnInfo(name = "max_retries")
    val maxRetries: Int = 3,

    @ColumnInfo(name = "last_error")
    val lastError: String? = null,

    @ColumnInfo(name = "next_retry_at")
    val nextRetryAt: LocalDateTime? = null,

    @ColumnInfo(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now(),

    @ColumnInfo(name = "completed_at")
    val completedAt: LocalDateTime? = null,
)

enum class SyncStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    FAILED,
    CANCELLED,
}

enum class SyncType {
    FACE_FEEDBACK,
    AGE_FEEDBACK,
    EMOTION_FEEDBACK,
    EMBEDDING_UPLOAD,
    MODEL_DOWNLOAD,
}

