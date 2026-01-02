package com.smartgallery.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Age prediction with user correction support.
 */
@Entity(
    tableName = "age_predictions",
    indices = [
        Index(value = ["face_id"], unique = true),
        Index(value = ["media_id"]),
    ]
)
data class AgePredictionEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "face_id")
    val faceId: Long,

    @ColumnInfo(name = "media_id")
    val mediaId: Long,

    @ColumnInfo(name = "predicted_age")
    val predictedAge: Float,

    @ColumnInfo(name = "confidence")
    val confidence: Float,

    @ColumnInfo(name = "corrected_age")
    val correctedAge: Int? = null,

    @ColumnInfo(name = "is_confirmed")
    val isConfirmed: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now(),

    @ColumnInfo(name = "synced")
    val synced: Boolean = false,
)

/**
 * Emotion prediction with user correction support.
 */
@Entity(
    tableName = "emotion_predictions",
    indices = [
        Index(value = ["face_id"]),
        Index(value = ["media_id"]),
    ]
)
data class EmotionPredictionEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "face_id")
    val faceId: Long,

    @ColumnInfo(name = "media_id")
    val mediaId: Long,

    @ColumnInfo(name = "predicted_emotion")
    val predictedEmotion: String, // "HAPPY", "SAD", "ANGRY", "SURPRISED", "NEUTRAL", "FEAR", "DISGUST"

    @ColumnInfo(name = "confidence")
    val confidence: Float,

    @ColumnInfo(name = "emotion_scores")
    val emotionScores: String?, // JSON: {"HAPPY": 0.8, "SAD": 0.1, ...}

    @ColumnInfo(name = "corrected_emotion")
    val correctedEmotion: String? = null,

    @ColumnInfo(name = "is_confirmed")
    val isConfirmed: Boolean = false,

    @ColumnInfo(name = "frame_timestamp")
    val frameTimestamp: Long? = null, // For video frames

    @ColumnInfo(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now(),

    @ColumnInfo(name = "synced")
    val synced: Boolean = false,
)

/**
 * Supported emotions for emotion recognition.
 */
enum class Emotion {
    HAPPY,
    SAD,
    ANGRY,
    SURPRISED,
    NEUTRAL,
    FEAR,
    DISGUST,
}

