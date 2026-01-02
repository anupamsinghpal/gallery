package com.smartgallery.ml

import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.RectF

/**
 * Pluggable ML abstraction layer for on-device inference.
 * 
 * This interface defines the contract for all ML operations in the app.
 * Implementations can use TensorFlow Lite, ONNX Runtime, or other frameworks.
 * 
 * Current status: Scaffolding with FakeDetector/FakeEmbedder implementations.
 * Real models to be added later (TFLite BlazeFace, FaceNet/ArcFace).
 * 
 * SWITCH POINT FOR ML BACKENDS:
 * - For TensorFlow Lite: Implement TFLiteFaceDetector, TFLiteFaceEmbedder
 * - For ONNX Runtime:    Implement OnnxFaceDetector, OnnxFaceEmbedder
 * - Bind in MLModule.kt using @Binds annotations
 */

// ============================================================================
// Face Detection Interface
// ============================================================================

/**
 * Interface for face detection.
 * 
 * IMPLEMENTATION GUIDE:
 * - TFLite: Use BlazeFace model (blazeface_short_range.tflite)
 * - ONNX:   Use RetinaFace or similar model
 * 
 * To swap implementation:
 * 1. Create class implementing FaceDetector
 * 2. Update MLModule.kt to bind your implementation
 */
interface FaceDetector {
    /**
     * Detect faces in an image.
     * 
     * @param bitmap Input image (should be at least 256x256 for best results)
     * @return List of detected face rectangles with confidence scores
     */
    suspend fun detectFaces(bitmap: Bitmap): List<DetectedFaceResult>
    
    /**
     * Check if the detector model is loaded and ready.
     */
    fun isReady(): Boolean
    
    /**
     * Release model resources.
     */
    fun release()
}

/**
 * Result from face detection.
 */
data class DetectedFaceResult(
    val boundingBox: Rect,          // Face bounding box in image coordinates
    val confidence: Float,           // Detection confidence [0, 1]
    val landmarks: List<FaceLandmark>? = null,
)

// ============================================================================
// Face Embedding Interface
// ============================================================================

/**
 * Interface for face embedding extraction.
 * 
 * IMPLEMENTATION GUIDE:
 * - TFLite: Use FaceNet (512-dim) or ArcFace (128-dim) model
 * - ONNX:   Use similar models converted to ONNX format
 * 
 * To swap implementation:
 * 1. Create class implementing FaceEmbedder
 * 2. Update MLModule.kt to bind your implementation
 */
interface FaceEmbedder {
    /**
     * Extract face embedding from a cropped face image.
     * 
     * @param faceBitmap Cropped face image (should be 112x112 or 160x160)
     * @return Embedding vector (128 or 512 dimensions) or null if failed
     */
    suspend fun embed(faceBitmap: Bitmap): FloatArray?
    
    /**
     * Get the embedding dimension (128 for ArcFace, 512 for FaceNet).
     */
    fun getEmbeddingDimension(): Int
    
    /**
     * Check if the embedder model is loaded and ready.
     */
    fun isReady(): Boolean
    
    /**
     * Release model resources.
     */
    fun release()
}

// ============================================================================
// Combined Face Processor (Legacy Interface - delegates to above)
// ============================================================================

/**
 * Detected face with bounding box and landmarks.
 */
data class DetectedFace(
    val boundingBox: RectF,
    val confidence: Float,
    val landmarks: List<FaceLandmark>? = null,
    val blurScore: Float = 0f, // 0 = clear, 1 = very blurry
)

data class FaceLandmark(
    val type: LandmarkType,
    val x: Float,
    val y: Float,
)

enum class LandmarkType {
    LEFT_EYE,
    RIGHT_EYE,
    NOSE_TIP,
    MOUTH_LEFT,
    MOUTH_RIGHT,
}

/**
 * Face embedding result with the embedding vector.
 */
data class FaceEmbedding(
    val embedding: FloatArray,
    val quality: Float, // Embedding quality score
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as FaceEmbedding
        if (!embedding.contentEquals(other.embedding)) return false
        return true
    }

    override fun hashCode(): Int = embedding.contentHashCode()
}

/**
 * Interface for combined face processing (detection + embedding).
 * This wraps FaceDetector + FaceEmbedder for convenience.
 */
interface FaceProcessor {
    /**
     * Detect faces in an image.
     */
    suspend fun detectFaces(bitmap: Bitmap): List<DetectedFace>

    /**
     * Extract face embedding from a cropped face image.
     */
    suspend fun extractEmbedding(faceBitmap: Bitmap): FaceEmbedding?

    /**
     * Calculate blur score for a face region.
     */
    suspend fun calculateBlurScore(faceBitmap: Bitmap): Float

    /**
     * Check if the processor is ready (model loaded).
     */
    fun isReady(): Boolean

    /**
     * Release resources.
     */
    fun release()
}

// ============================================================================
// Age Estimation
// ============================================================================

/**
 * Age prediction result.
 */
data class AgePrediction(
    val age: Float,
    val confidence: Float,
    val ageRange: IntRange? = null, // e.g., 25..30
)

/**
 * Interface for age estimation.
 */
interface AgeEstimator {
    /**
     * Estimate age from a face image.
     */
    suspend fun estimateAge(faceBitmap: Bitmap): AgePrediction?

    /**
     * Apply calibration offset based on user feedback.
     */
    fun setCalibrationOffset(offset: Float)

    /**
     * Get current calibration offset.
     */
    fun getCalibrationOffset(): Float

    fun isReady(): Boolean
    fun release()
}

// ============================================================================
// Emotion Recognition
// ============================================================================

/**
 * Predicted emotion with confidence scores.
 */
data class EmotionPrediction(
    val primaryEmotion: EmotionType,
    val confidence: Float,
    val scores: Map<EmotionType, Float>,
)

enum class EmotionType {
    HAPPY,
    SAD,
    ANGRY,
    SURPRISED,
    NEUTRAL,
    FEAR,
    DISGUST,
}

/**
 * Interface for emotion recognition.
 */
interface EmotionRecognizer {
    /**
     * Recognize emotion from a face image.
     */
    suspend fun recognizeEmotion(faceBitmap: Bitmap): EmotionPrediction?

    /**
     * Apply calibration adjustments based on user feedback.
     * Uses a confusion matrix to adjust predictions.
     */
    fun setCalibrationMatrix(confusionMatrix: Map<EmotionType, Map<EmotionType, Float>>)

    fun isReady(): Boolean
    fun release()
}

// ============================================================================
// Model Provider
// ============================================================================

/**
 * Provider for ML model instances.
 * Manages model lifecycle and provides pluggable implementations.
 */
interface MLModelProvider {
    /**
     * Get face processor instance.
     */
    fun getFaceProcessor(): FaceProcessor

    /**
     * Get age estimator instance.
     */
    fun getAgeEstimator(): AgeEstimator

    /**
     * Get emotion recognizer instance.
     */
    fun getEmotionRecognizer(): EmotionRecognizer

    /**
     * Initialize all models (can be called on app startup).
     */
    suspend fun initialize()

    /**
     * Release all model resources.
     */
    fun releaseAll()

    /**
     * Check if models are loaded and ready.
     */
    fun isReady(): Boolean
}

