package com.smartgallery.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.smartgallery.data.local.db.converter.Converters
import com.smartgallery.data.local.db.dao.MediaCacheDao
import com.smartgallery.data.local.db.dao.FaceClusterDao
import com.smartgallery.data.local.db.dao.FeedbackDao
import com.smartgallery.data.local.db.dao.SyncQueueDao
import com.smartgallery.data.local.db.entity.MediaCacheEntity
import com.smartgallery.data.local.db.entity.FaceEmbeddingEntity
import com.smartgallery.data.local.db.entity.PersonEntity
import com.smartgallery.data.local.db.entity.FaceClusterFeedbackEntity
import com.smartgallery.data.local.db.entity.FaceReviewItemEntity
import com.smartgallery.data.local.db.entity.AgePredictionEntity
import com.smartgallery.data.local.db.entity.EmotionPredictionEntity
import com.smartgallery.data.local.db.entity.SyncQueueEntity

/**
 * Room database for Smart Gallery.
 * 
 * Tables:
 * - media_cache: Cached media item metadata for faster queries
 * - face_embeddings: Face embeddings extracted from photos
 * - persons: Person clusters identified from faces
 * - face_cluster_feedback: User feedback on face clustering
 * - face_review_items: Pending review items for uncertain matches
 * - age_predictions: Age predictions with user corrections
 * - emotion_predictions: Emotion predictions with user corrections
 * - sync_queue: Pending sync operations for future server integration
 */
@Database(
    entities = [
        MediaCacheEntity::class,
        FaceEmbeddingEntity::class,
        PersonEntity::class,
        FaceClusterFeedbackEntity::class,
        FaceReviewItemEntity::class,
        AgePredictionEntity::class,
        EmotionPredictionEntity::class,
        SyncQueueEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class SmartGalleryDatabase : RoomDatabase() {
    abstract fun mediaCacheDao(): MediaCacheDao
    abstract fun faceClusterDao(): FaceClusterDao
    abstract fun feedbackDao(): FeedbackDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        const val DATABASE_NAME = "smart_gallery_db"
    }
}

