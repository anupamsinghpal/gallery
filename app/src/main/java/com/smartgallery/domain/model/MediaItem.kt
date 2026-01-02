package com.smartgallery.domain.model

import android.net.Uri
import java.time.LocalDateTime

/**
 * Domain model representing a media item (photo or video) in the gallery.
 */
data class MediaItem(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val dateAdded: LocalDateTime,
    val dateTaken: LocalDateTime?,
    val dateModified: LocalDateTime,
    val size: Long,
    val width: Int,
    val height: Int,
    val duration: Long? = null, // For videos only, in milliseconds
    val bucketId: Long? = null,
    val bucketDisplayName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
) {
    val isVideo: Boolean
        get() = mimeType.startsWith("video/")

    val isImage: Boolean
        get() = mimeType.startsWith("image/")

    val hasLocation: Boolean
        get() = latitude != null && longitude != null && latitude != 0.0 && longitude != 0.0

    val aspectRatio: Float
        get() = if (height > 0) width.toFloat() / height.toFloat() else 1f

    val formattedSize: String
        get() = when {
            size >= 1_073_741_824 -> String.format("%.2f GB", size / 1_073_741_824.0)
            size >= 1_048_576 -> String.format("%.2f MB", size / 1_048_576.0)
            size >= 1024 -> String.format("%.2f KB", size / 1024.0)
            else -> "$size B"
        }

    val formattedDuration: String?
        get() = duration?.let {
            val seconds = it / 1000
            val minutes = seconds / 60
            val hours = minutes / 60
            when {
                hours > 0 -> String.format("%d:%02d:%02d", hours, minutes % 60, seconds % 60)
                else -> String.format("%d:%02d", minutes, seconds % 60)
            }
        }

    val formattedDimensions: String
        get() = "${width} × ${height}"
}

/**
 * EXIF metadata for images.
 */
data class MediaMetadata(
    val mediaId: Long,
    val make: String? = null,
    val model: String? = null,
    val iso: Int? = null,
    val exposureTime: String? = null,
    val fNumber: Double? = null,
    val focalLength: Double? = null,
    val flash: Boolean? = null,
    val whiteBalance: String? = null,
    val orientation: Int? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitude: Double? = null,
    val dateTimeOriginal: String? = null,
) {
    val cameraModel: String?
        get() = when {
            make != null && model != null -> "$make $model"
            model != null -> model
            make != null -> make
            else -> null
        }

    val formattedAperture: String?
        get() = fNumber?.let { "f/${String.format("%.1f", it)}" }

    val formattedFocalLength: String?
        get() = focalLength?.let { "${String.format("%.1f", it)} mm" }

    val formattedExposure: String?
        get() = exposureTime

    val hasExifData: Boolean
        get() = make != null || model != null || iso != null || exposureTime != null ||
                fNumber != null || focalLength != null
}

/**
 * Media type enum for filtering.
 */
enum class MediaType {
    ALL,
    IMAGE,
    VIDEO
}

