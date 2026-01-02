package com.smartgallery.data.local.db.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.smartgallery.data.local.db.entity.MediaCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaCacheDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MediaCacheEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MediaCacheEntity)

    @Update
    suspend fun update(item: MediaCacheEntity)

    @Query("SELECT * FROM media_cache ORDER BY date_added DESC")
    fun getAllPaged(): PagingSource<Int, MediaCacheEntity>

    @Query("SELECT * FROM media_cache WHERE mime_type LIKE 'image/%' ORDER BY date_added DESC")
    fun getImagesPaged(): PagingSource<Int, MediaCacheEntity>

    @Query("SELECT * FROM media_cache WHERE mime_type LIKE 'video/%' ORDER BY date_added DESC")
    fun getVideosPaged(): PagingSource<Int, MediaCacheEntity>

    @Query("SELECT * FROM media_cache WHERE bucket_id = :bucketId ORDER BY date_added DESC")
    fun getByBucketPaged(bucketId: Long): PagingSource<Int, MediaCacheEntity>

    @Query("SELECT * FROM media_cache WHERE id = :id")
    suspend fun getById(id: Long): MediaCacheEntity?

    @Query("SELECT * FROM media_cache WHERE latitude IS NOT NULL AND longitude IS NOT NULL")
    fun getAllWithLocation(): Flow<List<MediaCacheEntity>>

    @Query("""
        SELECT * FROM media_cache 
        WHERE latitude BETWEEN :minLat AND :maxLat 
        AND longitude BETWEEN :minLng AND :maxLng
        ORDER BY date_taken DESC
    """)
    fun getInBounds(
        minLat: Double,
        maxLat: Double,
        minLng: Double,
        maxLng: Double
    ): Flow<List<MediaCacheEntity>>

    @Query("SELECT COUNT(*) FROM media_cache")
    suspend fun getCount(): Int

    @Query("SELECT COUNT(*) FROM media_cache WHERE mime_type LIKE 'image/%'")
    suspend fun getImageCount(): Int

    @Query("SELECT COUNT(*) FROM media_cache WHERE mime_type LIKE 'video/%'")
    suspend fun getVideoCount(): Int

    @Query("DELETE FROM media_cache WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM media_cache")
    suspend fun deleteAll()

    @Query("SELECT * FROM media_cache ORDER BY date_added DESC")
    fun getAllFlow(): Flow<List<MediaCacheEntity>>
}

