package com.smartgallery.di

import android.content.Context
import androidx.room.Room
import com.smartgallery.data.local.db.SmartGalleryDatabase
import com.smartgallery.data.local.db.dao.FaceClusterDao
import com.smartgallery.data.local.db.dao.FeedbackDao
import com.smartgallery.data.local.db.dao.MediaCacheDao
import com.smartgallery.data.local.db.dao.SyncQueueDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): SmartGalleryDatabase {
        return Room.databaseBuilder(
            context,
            SmartGalleryDatabase::class.java,
            SmartGalleryDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    @Singleton
    fun provideMediaCacheDao(database: SmartGalleryDatabase): MediaCacheDao {
        return database.mediaCacheDao()
    }

    @Provides
    @Singleton
    fun provideFaceClusterDao(database: SmartGalleryDatabase): FaceClusterDao {
        return database.faceClusterDao()
    }

    @Provides
    @Singleton
    fun provideFeedbackDao(database: SmartGalleryDatabase): FeedbackDao {
        return database.feedbackDao()
    }

    @Provides
    @Singleton
    fun provideSyncQueueDao(database: SmartGalleryDatabase): SyncQueueDao {
        return database.syncQueueDao()
    }
}

