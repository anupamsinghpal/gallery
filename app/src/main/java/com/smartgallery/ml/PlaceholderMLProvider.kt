package com.smartgallery.ml

import android.graphics.Bitmap
import com.smartgallery.data.local.db.entity.Emotion
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * ML Model Provider with pluggable implementations.
 * 
 * Current: Uses FAKE implementations for testing/development.
 * Future:  Swap to TFLite or ONNX implementations.
 * 
 * IMPORTANT: No fake training happens here - only:
 * - Embedding storage in Room
 * - Centroid/kNN clustering
 * - Threshold tuning based on feedback
 * - Calibration layers for age/emotion
 * 
 * TO SWITCH TO REAL MODELS:
 * 1. Implement TFLiteFaceDetector, TFLiteFaceEmbedder, TFLiteAgeEstimator, TFLiteEmotionRecognizer
 * 2. Update constructor to inject real implementations
 * 3. Or create TFLiteMLModelProvider and bind it in MLModule.kt
 */
@Singleton
class PlaceholderMLProvider @Inject constructor(
    private val fakeDetector: FakeFaceDetector,
    private val fakeEmbedder: FakeFaceEmbedder,
    private val fakeAgeEstimator: FakeAgeEstimator,
    private val fakeEmotionRecognizer: FakeEmotionRecognizer,
    private val calibrationManager: CalibrationManager,
) : MLModelProvider {

    // Use underscore prefix to avoid JVM signature clash with interface method getFaceProcessor()
    private val _faceProcessor: FaceProcessor by lazy {
        FakeFaceProcessor(fakeDetector, fakeEmbedder)
    }
    
    // Expose individual interfaces for direct access
    val faceDetector: FaceDetector get() = fakeDetector
    val faceEmbedder: FaceEmbedder get() = fakeEmbedder

    override fun getFaceProcessor(): FaceProcessor = _faceProcessor
    override fun getAgeEstimator(): AgeEstimator = CalibratedAgeEstimator(fakeAgeEstimator, calibrationManager)
    override fun getEmotionRecognizer(): EmotionRecognizer = CalibratedEmotionRecognizer(fakeEmotionRecognizer, calibrationManager)

    override suspend fun initialize() {
        // Fake implementations are always ready
    }

    override fun releaseAll() {
        _faceProcessor.release()
        fakeAgeEstimator.release()
        fakeEmotionRecognizer.release()
    }

    // Fake implementations ARE ready for testing
    override fun isReady(): Boolean = faceDetector.isReady() && faceEmbedder.isReady()
}

/**
 * FAKE AGE ESTIMATOR - FOR DEVELOPMENT ONLY
 * 
 * Generates random but realistic age predictions.
 * Replace with TFLite model (DEX, IMDB-WIKI, or UTKFace trained).
 */
@Singleton
class FakeAgeEstimator @Inject constructor() : AgeEstimator {
    
    override suspend fun estimateAge(faceBitmap: Bitmap): AgePrediction? {
        delay(50) // Simulate processing
        
        // Generate realistic age distribution
        val age = when (Random.nextInt(10)) {
            in 0..2 -> Random.nextInt(5, 18)   // 30% children/teens
            in 3..6 -> Random.nextInt(18, 40)  // 40% young adults
            in 7..8 -> Random.nextInt(40, 60)  // 20% middle age
            else -> Random.nextInt(60, 85)     // 10% seniors
        }.toFloat()
        
        val confidence = Random.nextFloat() * 0.3f + 0.6f // 0.6-0.9
        
        return AgePrediction(
            age = age,
            confidence = confidence,
        )
    }

    override fun setCalibrationOffset(offset: Float) {
        // Handled by CalibratedAgeEstimator wrapper
    }

    override fun getCalibrationOffset(): Float = 0f

    override fun isReady(): Boolean = true
    override fun release() {}
}

/**
 * FAKE EMOTION RECOGNIZER - FOR DEVELOPMENT ONLY
 * 
 * Generates random emotion predictions.
 * Replace with TFLite model (FER2013, AffectNet trained).
 */
@Singleton
class FakeEmotionRecognizer @Inject constructor() : EmotionRecognizer {
    
    override suspend fun recognizeEmotion(faceBitmap: Bitmap): EmotionPrediction? {
        delay(50) // Simulate processing
        
        // Generate realistic emotion distribution (happiness bias)
        val emotion = when (Random.nextInt(10)) {
            in 0..4 -> EmotionType.HAPPY      // 50%
            in 5..6 -> EmotionType.NEUTRAL    // 20%
            7 -> EmotionType.SURPRISED        // 10%
            8 -> EmotionType.SAD              // 10%
            else -> EmotionType.ANGRY         // 10%
        }
        
        val confidence = Random.nextFloat() * 0.4f + 0.5f // 0.5-0.9
        
        // Generate scores for all emotions (softmax-like)
        val scores = EmotionType.entries.associateWith {
            if (it == emotion) confidence else Random.nextFloat() * (1f - confidence) / EmotionType.entries.size
        }
        
        return EmotionPrediction(
            primaryEmotion = emotion,
            confidence = confidence,
            scores = scores,
        )
    }

    override fun setCalibrationMatrix(confusionMatrix: Map<EmotionType, Map<EmotionType, Float>>) {
        // Handled by CalibratedEmotionRecognizer wrapper
    }

    override fun isReady(): Boolean = true
    override fun release() {}
}

/**
 * Wraps AgeEstimator with calibration layer.
 */
class CalibratedAgeEstimator(
    private val baseEstimator: AgeEstimator,
    private val calibrationManager: CalibrationManager,
) : AgeEstimator {
    
    override suspend fun estimateAge(faceBitmap: Bitmap): AgePrediction? {
        val basePrediction = baseEstimator.estimateAge(faceBitmap) ?: return null
        val calibratedAge = calibrationManager.calibrateAgePrediction(basePrediction.age)
        
        return AgePrediction(
            age = calibratedAge.toFloat(),
            confidence = basePrediction.confidence,
            ageRange = basePrediction.ageRange,
        )
    }
    
    override fun setCalibrationOffset(offset: Float) {
        baseEstimator.setCalibrationOffset(offset)
    }
    
    override fun getCalibrationOffset(): Float {
        return baseEstimator.getCalibrationOffset()
    }
    
    override fun isReady(): Boolean = baseEstimator.isReady()
    override fun release() = baseEstimator.release()
}

/**
 * Wraps EmotionRecognizer with calibration layer.
 */
class CalibratedEmotionRecognizer(
    private val baseRecognizer: EmotionRecognizer,
    private val calibrationManager: CalibrationManager,
) : EmotionRecognizer {
    
    override suspend fun recognizeEmotion(faceBitmap: Bitmap): EmotionPrediction? {
        val basePrediction = baseRecognizer.recognizeEmotion(faceBitmap) ?: return null
        val (calibratedEmotion, calibratedConfidence) = calibrationManager.calibrateEmotionPrediction(
            basePrediction.primaryEmotion.name,
            basePrediction.confidence,
        )
        
        // Find matching EmotionType
        val emotionType = EmotionType.entries.find { it.name == calibratedEmotion } ?: basePrediction.primaryEmotion
        
        return EmotionPrediction(
            primaryEmotion = emotionType,
            confidence = calibratedConfidence,
            scores = basePrediction.scores,
        )
    }
    
    override fun setCalibrationMatrix(confusionMatrix: Map<EmotionType, Map<EmotionType, Float>>) {
        baseRecognizer.setCalibrationMatrix(confusionMatrix)
    }
    
    override fun isReady(): Boolean = baseRecognizer.isReady()
    override fun release() = baseRecognizer.release()
}


