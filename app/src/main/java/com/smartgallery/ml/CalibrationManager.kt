package com.smartgallery.ml

import com.smartgallery.data.local.db.dao.FeedbackDao
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Manages calibration for age and emotion predictions based on user feedback.
 * 
 * Age Calibration:
 * - Simple offset adjustment: calibratedAge = predictedAge + userBias
 * - userBias = average(correctedAge - predictedAge) across all corrections
 * - Future: Linear regression for more sophisticated calibration
 * 
 * Emotion Calibration:
 * - Confusion matrix adjustment: P(true|predicted) based on user corrections
 * - Applies Bayesian adjustment to confidence scores
 * 
 * NO TRAINING HAPPENS HERE - only statistical adjustments based on feedback.
 */
@Singleton
class CalibrationManager @Inject constructor(
    private val feedbackDao: FeedbackDao,
) {
    
    // Cache calibration values (recomputed periodically)
    private var cachedAgeBias: Float? = null
    private var cachedEmotionConfusionMatrix: Map<String, Map<String, Float>> = emptyMap()
    
    /**
     * Get current age calibration offset.
     * Positive means model predicts too young, negative means too old.
     */
    suspend fun getAgeCalibrationOffset(): Float {
        cachedAgeBias?.let { return it }
        
        val bias = feedbackDao.getAverageAgeBias() ?: 0f
        cachedAgeBias = bias
        return bias
    }
    
    /**
     * Apply age calibration to a prediction.
     */
    suspend fun calibrateAgePrediction(predictedAge: Float): Int {
        val offset = getAgeCalibrationOffset()
        val calibratedAge = predictedAge + offset
        return calibratedAge.roundToInt().coerceIn(0, 120)
    }
    
    /**
     * Get emotion confusion matrix.
     * Returns: Map<PredictedEmotion, Map<TrueEmotion, Probability>>
     */
    suspend fun getEmotionConfusionMatrix(): Map<String, Map<String, Float>> {
        if (cachedEmotionConfusionMatrix.isNotEmpty()) {
            return cachedEmotionConfusionMatrix
        }
        
        val confusionData = feedbackDao.getEmotionConfusionMatrix()
        if (confusionData.isEmpty()) {
            return emptyMap()
        }
        
        // Build confusion matrix: predicted -> (corrected -> probability)
        val matrix = mutableMapOf<String, MutableMap<String, Float>>()
        val counts = mutableMapOf<String, Int>()
        
        for (entry in confusionData) {
            counts[entry.predictedEmotion] = (counts[entry.predictedEmotion] ?: 0) + entry.count
            
            val emotionMap = matrix.getOrPut(entry.predictedEmotion) { mutableMapOf() }
            emotionMap[entry.correctedEmotion] = entry.count.toFloat()
        }
        
        // Normalize to probabilities
        for ((predicted, emotionMap) in matrix) {
            val total = counts[predicted]?.toFloat() ?: 1f
            for ((corrected, count) in emotionMap) {
                emotionMap[corrected] = count / total
            }
        }
        
        cachedEmotionConfusionMatrix = matrix
        return matrix
    }
    
    /**
     * Apply Bayesian calibration to emotion prediction.
     * Adjusts confidence based on historical confusion patterns.
     */
    suspend fun calibrateEmotionPrediction(
        predictedEmotion: String,
        confidence: Float,
    ): Pair<String, Float> {
        val confusionMatrix = getEmotionConfusionMatrix()
        
        // If no calibration data, return original
        if (confusionMatrix.isEmpty()) {
            return predictedEmotion to confidence
        }
        
        // Get confusion row for this predicted emotion
        val confusionRow = confusionMatrix[predictedEmotion]
        if (confusionRow == null || confusionRow.isEmpty()) {
            return predictedEmotion to confidence
        }
        
        // Find most likely true emotion based on confusion matrix
        val mostLikelyTrue = confusionRow.maxByOrNull { it.value }
        if (mostLikelyTrue == null) {
            return predictedEmotion to confidence
        }
        
        // Adjust confidence: multiply by P(true|predicted)
        val adjustedConfidence = (confidence * mostLikelyTrue.value).coerceIn(0f, 1f)
        
        return mostLikelyTrue.key to adjustedConfidence
    }
    
    /**
     * Invalidate cache when new feedback is added.
     */
    fun invalidateCache() {
        cachedAgeBias = null
        cachedEmotionConfusionMatrix = emptyMap()
    }
    
    /**
     * Get calibration stats for UI display.
     */
    suspend fun getCalibrationStats(): CalibrationStats {
        val ageBias = getAgeCalibrationOffset()
        val emotionMatrix = getEmotionConfusionMatrix()
        val totalEmotionCorrections = emotionMatrix.values.sumOf { it.values.sumOf { count -> count.toInt() } }
        
        return CalibrationStats(
            ageBias = ageBias,
            emotionCorrectionsCount = totalEmotionCorrections,
            hasAgeCalibration = ageBias != 0f,
            hasEmotionCalibration = emotionMatrix.isNotEmpty(),
        )
    }
}

data class CalibrationStats(
    val ageBias: Float,
    val emotionCorrectionsCount: Int,
    val hasAgeCalibration: Boolean,
    val hasEmotionCalibration: Boolean,
)

