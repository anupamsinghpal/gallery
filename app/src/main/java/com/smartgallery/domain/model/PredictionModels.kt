package com.smartgallery.domain.model

/**
 * Domain model for age/emotion prediction with user correction.
 */
data class AgePredictionModel(
    val id: Long = 0,
    val faceId: Long,
    val mediaId: Long,
    val predictedAge: Float,
    val confidence: Float,
    val correctedAge: Int? = null,
    val isConfirmed: Boolean = false,
) {
    val displayAge: Int get() = correctedAge ?: predictedAge.toInt()
    val wasCorrected: Boolean get() = correctedAge != null
}

data class EmotionPredictionModel(
    val id: Long = 0,
    val faceId: Long,
    val mediaId: Long,
    val predictedEmotion: String,
    val confidence: Float,
    val correctedEmotion: String? = null,
    val isConfirmed: Boolean = false,
) {
    val displayEmotion: String get() = correctedEmotion ?: predictedEmotion
    val wasCorrected: Boolean get() = correctedEmotion != null
}

