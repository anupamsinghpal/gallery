package com.smartgallery.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Face embedding extracted from an image.
 * Stores the 128/512-dimensional face embedding vector for clustering.
 */
@Entity(
    tableName = "face_embeddings",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["media_id"]),
        Index(value = ["person_id"]),
    ]
)
data class FaceEmbeddingEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "media_id")
    val mediaId: Long,

    @ColumnInfo(name = "embedding")
    val embedding: FloatArray,

    @ColumnInfo(name = "bounding_box")
    val boundingBox: String, // "x,y,width,height" format

    @ColumnInfo(name = "confidence")
    val confidence: Float,

    @ColumnInfo(name = "person_id")
    val personId: Long? = null,

    @ColumnInfo(name = "is_blurry")
    val isBlurry: Boolean = false,

    @ColumnInfo(name = "blur_score")
    val blurScore: Float? = null,

    @ColumnInfo(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now(),
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as FaceEmbeddingEntity
        if (id != other.id) return false
        if (mediaId != other.mediaId) return false
        if (!embedding.contentEquals(other.embedding)) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + mediaId.hashCode()
        result = 31 * result + embedding.contentHashCode()
        return result
    }
}

/**
 * A person cluster identified from face embeddings.
 */
@Entity(
    tableName = "persons",
    indices = [Index(value = ["name"])]
)
data class PersonEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "name")
    val name: String? = null,

    @ColumnInfo(name = "centroid_embedding")
    val centroidEmbedding: FloatArray,

    @ColumnInfo(name = "face_count")
    val faceCount: Int = 0,

    @ColumnInfo(name = "representative_face_id")
    val representativeFaceId: Long? = null,

    @ColumnInfo(name = "confidence_threshold")
    val confidenceThreshold: Float = 0.6f,

    @ColumnInfo(name = "is_hidden")
    val isHidden: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now(),
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as PersonEntity
        if (id != other.id) return false
        if (!centroidEmbedding.contentEquals(other.centroidEmbedding)) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + centroidEmbedding.contentHashCode()
        return result
    }
}

/**
 * User feedback on face clustering decisions.
 * Used to improve future clustering accuracy.
 */
@Entity(
    tableName = "face_cluster_feedback",
    indices = [
        Index(value = ["face_id"]),
        Index(value = ["person_id"]),
    ]
)
data class FaceClusterFeedbackEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "face_id")
    val faceId: Long,

    @ColumnInfo(name = "person_id")
    val personId: Long,

    @ColumnInfo(name = "suggested_person_id")
    val suggestedPersonId: Long?,

    @ColumnInfo(name = "action")
    val action: String, // "CONFIRM", "REJECT", "REASSIGN"

    @ColumnInfo(name = "similarity_score")
    val similarityScore: Float?,

    @ColumnInfo(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @ColumnInfo(name = "synced")
    val synced: Boolean = false,
)

/**
 * Pending review items for uncertain face matches.
 * Created when a face has similarity near the threshold (uncertain match).
 */
@Entity(
    tableName = "face_review_items",
    foreignKeys = [
        ForeignKey(
            entity = FaceEmbeddingEntity::class,
            parentColumns = ["id"],
            childColumns = ["face_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["suggested_person_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["face_id"], unique = true),
        Index(value = ["suggested_person_id"]),
        Index(value = ["status"]),
        Index(value = ["created_at"]),
    ]
)
data class FaceReviewItemEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "face_id")
    val faceId: Long,

    @ColumnInfo(name = "media_id")
    val mediaId: Long,

    @ColumnInfo(name = "suggested_person_id")
    val suggestedPersonId: Long,

    @ColumnInfo(name = "similarity_score")
    val similarityScore: Float,

    @ColumnInfo(name = "status")
    val status: String = "PENDING", // PENDING, CONFIRMED, REJECTED, SKIPPED

    @ColumnInfo(name = "face_crop_uri")
    val faceCropUri: String? = null, // URI to cropped face image for display

    @ColumnInfo(name = "bounding_box")
    val boundingBox: String, // "x,y,width,height" format

    @ColumnInfo(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @ColumnInfo(name = "reviewed_at")
    val reviewedAt: LocalDateTime? = null,
)

