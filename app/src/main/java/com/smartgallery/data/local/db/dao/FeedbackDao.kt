package com.smartgallery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.smartgallery.data.local.db.entity.AgePredictionEntity
import com.smartgallery.data.local.db.entity.EmotionPredictionEntity
import com.smartgallery.data.local.db.entity.FaceClusterFeedbackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FeedbackDao {

    // Face Cluster Feedback
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFaceClusterFeedback(feedback: FaceClusterFeedbackEntity): Long

    @Query("SELECT * FROM face_cluster_feedback WHERE synced = 0")
    fun getUnsyncedFaceClusterFeedback(): Flow<List<FaceClusterFeedbackEntity>>

    @Query("UPDATE face_cluster_feedback SET synced = 1 WHERE id = :id")
    suspend fun markFaceClusterFeedbackSynced(id: Long)

    @Query("SELECT * FROM face_cluster_feedback WHERE face_id = :faceId ORDER BY created_at DESC LIMIT 1")
    suspend fun getLatestFeedbackForFace(faceId: Long): FaceClusterFeedbackEntity?

    // Age Predictions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAgePrediction(prediction: AgePredictionEntity): Long

    @Update
    suspend fun updateAgePrediction(prediction: AgePredictionEntity)

    @Query("SELECT * FROM age_predictions WHERE face_id = :faceId")
    suspend fun getAgePredictionForFace(faceId: Long): AgePredictionEntity?

    @Query("SELECT * FROM age_predictions WHERE media_id = :mediaId")
    fun getAgePredictionsForMedia(mediaId: Long): Flow<List<AgePredictionEntity>>

    @Query("UPDATE age_predictions SET corrected_age = :age, is_confirmed = 1, updated_at = datetime('now'), synced = 0 WHERE id = :predictionId")
    suspend fun correctAgePrediction(predictionId: Long, age: Int)

    @Query("UPDATE age_predictions SET is_confirmed = 1, updated_at = datetime('now'), synced = 0 WHERE id = :predictionId")
    suspend fun confirmAgePrediction(predictionId: Long)

    @Query("SELECT * FROM age_predictions WHERE synced = 0 AND (is_confirmed = 1 OR corrected_age IS NOT NULL)")
    fun getUnsyncedAgeFeedback(): Flow<List<AgePredictionEntity>>

    @Query("UPDATE age_predictions SET synced = 1 WHERE id = :id")
    suspend fun markAgePredictionSynced(id: Long)

    // Emotion Predictions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmotionPrediction(prediction: EmotionPredictionEntity): Long

    @Update
    suspend fun updateEmotionPrediction(prediction: EmotionPredictionEntity)

    @Query("SELECT * FROM emotion_predictions WHERE face_id = :faceId ORDER BY created_at DESC LIMIT 1")
    suspend fun getEmotionPredictionForFace(faceId: Long): EmotionPredictionEntity?

    @Query("SELECT * FROM emotion_predictions WHERE media_id = :mediaId")
    fun getEmotionPredictionsForMedia(mediaId: Long): Flow<List<EmotionPredictionEntity>>

    @Query("UPDATE emotion_predictions SET corrected_emotion = :emotion, is_confirmed = 1, updated_at = datetime('now'), synced = 0 WHERE id = :predictionId")
    suspend fun correctEmotionPrediction(predictionId: Long, emotion: String)

    @Query("UPDATE emotion_predictions SET is_confirmed = 1, updated_at = datetime('now'), synced = 0 WHERE id = :predictionId")
    suspend fun confirmEmotionPrediction(predictionId: Long)

    @Query("SELECT * FROM emotion_predictions WHERE synced = 0 AND (is_confirmed = 1 OR corrected_emotion IS NOT NULL)")
    fun getUnsyncedEmotionFeedback(): Flow<List<EmotionPredictionEntity>>

    @Query("UPDATE emotion_predictions SET synced = 1 WHERE id = :id")
    suspend fun markEmotionPredictionSynced(id: Long)

    // Calibration data queries
    @Query("""
        SELECT AVG(corrected_age - predicted_age) 
        FROM age_predictions 
        WHERE corrected_age IS NOT NULL
    """)
    suspend fun getAverageAgeBias(): Float?

    @Query("""
        SELECT predicted_emotion AS predictedEmotion, 
               corrected_emotion AS correctedEmotion, 
               COUNT(*) AS count 
        FROM emotion_predictions 
        WHERE corrected_emotion IS NOT NULL 
        GROUP BY predicted_emotion, corrected_emotion
    """)
    suspend fun getEmotionConfusionMatrix(): List<EmotionConfusionEntry>
}

data class EmotionConfusionEntry(
    val predictedEmotion: String,
    val correctedEmotion: String,
    val count: Int,
)

