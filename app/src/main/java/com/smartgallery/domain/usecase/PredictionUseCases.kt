package com.smartgallery.domain.usecase

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import com.smartgallery.data.local.db.dao.FaceClusterDao
import com.smartgallery.data.local.db.dao.FeedbackDao
import com.smartgallery.data.local.db.entity.AgePredictionEntity
import com.smartgallery.data.local.db.entity.EmotionPredictionEntity
import com.smartgallery.domain.model.AgePredictionModel
import com.smartgallery.domain.model.EmotionPredictionModel
import com.smartgallery.domain.model.MediaItem
import com.smartgallery.ml.CalibrationManager
import com.smartgallery.ml.MLModelProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Use case for predicting age from detected faces in media.
 * 
 * Note: Currently returns empty list. Will be implemented when face detection is integrated.
 * TODO: Integrate with face detection pipeline
 */
class PredictAgeUseCase @Inject constructor(
    private val mlProvider: MLModelProvider,
    private val faceClusterDao: FaceClusterDao,
    private val feedbackDao: FeedbackDao,
) {
    
    suspend operator fun invoke(mediaItem: MediaItem): List<AgePredictionModel> {
        // TODO: Get faces for this media when face detection is integrated
        // For now, return empty list
        return emptyList()
        
        // Future implementation:
        // val faces = faceClusterDao.getFaceEmbeddingsByMediaId(mediaItem.id).first()
        // ... process faces and generate predictions
    }
}

/**
 * Use case for predicting emotion from detected faces in media.
 * 
 * Note: Currently returns empty list. Will be implemented when face detection is integrated.
 * TODO: Integrate with face detection pipeline
 */
class PredictEmotionUseCase @Inject constructor(
    private val mlProvider: MLModelProvider,
    private val faceClusterDao: FaceClusterDao,
    private val feedbackDao: FeedbackDao,
) {
    
    suspend operator fun invoke(mediaItem: MediaItem): List<EmotionPredictionModel> {
        // TODO: Get faces for this media when face detection is integrated
        // For now, return empty list
        return emptyList()
        
        // Future implementation:
        // val faces = faceClusterDao.getFaceEmbeddingsByMediaId(mediaItem.id).first()
        // ... process faces and generate predictions
    }
}

/**
 * Use case for correcting age predictions.
 */
class CorrectAgePredictionUseCase @Inject constructor(
    private val feedbackDao: FeedbackDao,
    private val calibrationManager: CalibrationManager,
) {
    
    suspend operator fun invoke(predictionId: Long, correctedAge: Int) {
        feedbackDao.correctAgePrediction(predictionId, correctedAge)
        calibrationManager.invalidateCache()
    }
}

/**
 * Use case for confirming age predictions as correct.
 */
class ConfirmAgePredictionUseCase @Inject constructor(
    private val feedbackDao: FeedbackDao,
) {
    
    suspend operator fun invoke(predictionId: Long) {
        feedbackDao.confirmAgePrediction(predictionId)
    }
}

/**
 * Use case for correcting emotion predictions.
 */
class CorrectEmotionPredictionUseCase @Inject constructor(
    private val feedbackDao: FeedbackDao,
    private val calibrationManager: CalibrationManager,
) {
    
    suspend operator fun invoke(predictionId: Long, correctedEmotion: String) {
        feedbackDao.correctEmotionPrediction(predictionId, correctedEmotion)
        calibrationManager.invalidateCache()
    }
}

/**
 * Use case for confirming emotion predictions as correct.
 */
class ConfirmEmotionPredictionUseCase @Inject constructor(
    private val feedbackDao: FeedbackDao,
) {
    
    suspend operator fun invoke(predictionId: Long) {
        feedbackDao.confirmEmotionPrediction(predictionId)
    }
}

/**
 * Use case for getting age predictions for a media item.
 */
class GetAgePredictionsUseCase @Inject constructor(
    private val feedbackDao: FeedbackDao,
) {
    
    operator fun invoke(mediaId: Long): Flow<List<AgePredictionModel>> {
        return feedbackDao.getAgePredictionsForMedia(mediaId).map { entities ->
            entities.map { it.toModel() }
        }
    }
}

/**
 * Use case for getting emotion predictions for a media item.
 */
class GetEmotionPredictionsUseCase @Inject constructor(
    private val feedbackDao: FeedbackDao,
) {
    
    operator fun invoke(mediaId: Long): Flow<List<EmotionPredictionModel>> {
        return feedbackDao.getEmotionPredictionsForMedia(mediaId).map { entities ->
            entities.map { it.toModel() }
        }
    }
}

// Extension functions for entity-to-model conversion
private fun AgePredictionEntity.toModel() = AgePredictionModel(
    id = id,
    faceId = faceId,
    mediaId = mediaId,
    predictedAge = predictedAge,
    confidence = confidence,
    correctedAge = correctedAge,
    isConfirmed = isConfirmed,
)

private fun EmotionPredictionEntity.toModel() = EmotionPredictionModel(
    id = id,
    faceId = faceId,
    mediaId = mediaId,
    predictedEmotion = predictedEmotion,
    confidence = confidence,
    correctedEmotion = correctedEmotion,
    isConfirmed = isConfirmed,
)

