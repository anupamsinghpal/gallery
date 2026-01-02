package com.smartgallery.domain.repository

import androidx.paging.PagingData
import com.smartgallery.domain.model.MediaItem
import com.smartgallery.domain.model.MediaMetadata
import com.smartgallery.domain.model.MediaType
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for accessing media items.
 * This abstraction allows for different implementations (MediaStore, database cache, etc.)
 */
interface MediaRepository {

    /**
     * Get all media items as a paged flow.
     */
    fun getMediaItems(
        mediaType: MediaType = MediaType.ALL,
        bucketId: Long? = null,
    ): Flow<PagingData<MediaItem>>

    /**
     * Get a single media item by ID.
     */
    suspend fun getMediaItem(id: Long): MediaItem?

    /**
     * Get media items within a geographic bounding box.
     */
    fun getMediaItemsInBounds(
        minLat: Double,
        maxLat: Double,
        minLng: Double,
        maxLng: Double,
    ): Flow<List<MediaItem>>

    /**
     * Get all media items with location data.
     */
    fun getMediaItemsWithLocation(): Flow<List<MediaItem>>

    /**
     * Get media items grouped by date.
     */
    fun getMediaItemsGroupedByDate(): Flow<Map<String, List<MediaItem>>>

    /**
     * Get EXIF metadata for a media item.
     */
    suspend fun getMediaMetadata(mediaItem: MediaItem): MediaMetadata

    /**
     * Get all album/bucket names.
     */
    fun getAlbums(): Flow<List<Album>>

    /**
     * Get total count of media items.
     */
    suspend fun getMediaCount(mediaType: MediaType = MediaType.ALL): Int

    /**
     * Get all media items as a simple list (for viewer swipe).
     * Limited to prevent memory issues.
     */
    suspend fun getAllMediaItems(
        mediaType: MediaType = MediaType.ALL,
        limit: Int = 1000,
    ): List<MediaItem>
}

/**
 * Represents an album/bucket of media items.
 */
data class Album(
    val id: Long,
    val name: String,
    val coverUri: String?,
    val itemCount: Int,
)

