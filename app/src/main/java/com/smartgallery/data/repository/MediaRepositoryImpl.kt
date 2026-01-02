package com.smartgallery.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.smartgallery.data.local.mediastore.MediaStoreDataSource
import com.smartgallery.domain.model.MediaItem
import com.smartgallery.domain.model.MediaMetadata
import com.smartgallery.domain.model.MediaType
import com.smartgallery.domain.repository.Album
import com.smartgallery.domain.repository.MediaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaRepositoryImpl @Inject constructor(
    private val mediaStoreDataSource: MediaStoreDataSource,
) : MediaRepository {

    companion object {
        private const val PAGE_SIZE = 50
        private const val PREFETCH_DISTANCE = 20
    }

    override fun getMediaItems(
        mediaType: MediaType,
        bucketId: Long?,
    ): Flow<PagingData<MediaItem>> {
        return Pager(
            config = PagingConfig(
                pageSize = PAGE_SIZE,
                prefetchDistance = PREFETCH_DISTANCE,
                enablePlaceholders = false,
                initialLoadSize = PAGE_SIZE * 2,
            ),
            pagingSourceFactory = {
                MediaStorePagingSource(
                    mediaStoreDataSource = mediaStoreDataSource,
                    mediaType = mediaType,
                    bucketId = bucketId,
                )
            }
        ).flow
    }

    override suspend fun getMediaItem(id: Long): MediaItem? {
        return mediaStoreDataSource.getMediaItemById(id)
    }

    override fun getMediaItemsInBounds(
        minLat: Double,
        maxLat: Double,
        minLng: Double,
        maxLng: Double,
    ): Flow<List<MediaItem>> {
        return getMediaItemsWithLocation().map { items ->
            items.filter { item ->
                item.hasLocation &&
                item.latitude!! in minLat..maxLat &&
                item.longitude!! in minLng..maxLng
            }
        }
    }

    override fun getMediaItemsWithLocation(): Flow<List<MediaItem>> = flow {
        val allItems = mutableListOf<MediaItem>()
        var offset = 0
        val batchSize = 200

        while (true) {
            val batch = mediaStoreDataSource.queryMediaItems(
                mediaType = MediaType.ALL,
                limit = batchSize,
                offset = offset,
            )

            if (batch.isEmpty()) break

            batch.forEach { item ->
                // Check if item already has GPS from MediaStore
                if (item.hasLocation) {
                    allItems.add(item)
                } else if (item.isImage) {
                    // Fall back to EXIF parsing for images without MediaStore GPS
                    try {
                        val metadata = mediaStoreDataSource.readExifMetadata(item)
                        if (metadata.latitude != null && metadata.longitude != null) {
                            allItems.add(
                                item.copy(
                                    latitude = metadata.latitude,
                                    longitude = metadata.longitude,
                                )
                            )
                        }
                    } catch (e: Exception) {
                        // Skip items where EXIF can't be read
                    }
                }
            }

            // Emit partial results for faster UI feedback
            if (allItems.isNotEmpty() && offset == 0) {
                emit(allItems.toList())
            }

            offset += batchSize
        }

        // Emit final complete list
        emit(allItems.toList())
    }

    override fun getMediaItemsGroupedByDate(): Flow<Map<String, List<MediaItem>>> = flow {
        val allItems = mutableListOf<MediaItem>()
        var offset = 0
        val batchSize = 500

        while (true) {
            val batch = mediaStoreDataSource.queryMediaItems(
                mediaType = MediaType.ALL,
                limit = batchSize,
                offset = offset,
            )

            if (batch.isEmpty()) break
            allItems.addAll(batch)
            offset += batchSize
        }

        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        val grouped = allItems.groupBy { item ->
            (item.dateTaken ?: item.dateAdded).format(formatter)
        }

        emit(grouped)
    }

    override suspend fun getMediaMetadata(mediaItem: MediaItem): MediaMetadata {
        return mediaStoreDataSource.readExifMetadata(mediaItem)
    }

    override fun getAlbums(): Flow<List<Album>> {
        return mediaStoreDataSource.getAlbums()
    }

    override suspend fun getMediaCount(mediaType: MediaType): Int {
        return mediaStoreDataSource.getMediaCount(mediaType)
    }

    override suspend fun getAllMediaItems(
        mediaType: MediaType,
        limit: Int,
    ): List<MediaItem> {
        return mediaStoreDataSource.queryMediaItems(
            mediaType = mediaType,
            limit = limit,
            offset = 0,
        )
    }
}

/**
 * PagingSource for MediaStore queries with proper pagination.
 */
class MediaStorePagingSource(
    private val mediaStoreDataSource: MediaStoreDataSource,
    private val mediaType: MediaType,
    private val bucketId: Long?,
) : PagingSource<Int, MediaItem>() {

    override fun getRefreshKey(state: PagingState<Int, MediaItem>): Int? {
        return state.anchorPosition?.let { anchorPosition ->
            val anchorPage = state.closestPageToPosition(anchorPosition)
            anchorPage?.prevKey?.plus(1) ?: anchorPage?.nextKey?.minus(1)
        }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, MediaItem> {
        return try {
            val page = params.key ?: 0
            val offset = page * params.loadSize

            val items = mediaStoreDataSource.queryMediaItems(
                mediaType = mediaType,
                bucketId = bucketId,
                limit = params.loadSize,
                offset = offset,
            )

            LoadResult.Page(
                data = items,
                prevKey = if (page > 0) page - 1 else null,
                nextKey = if (items.size >= params.loadSize) page + 1 else null,
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }
}

