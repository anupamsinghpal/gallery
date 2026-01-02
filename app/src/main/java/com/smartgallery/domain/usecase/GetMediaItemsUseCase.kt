package com.smartgallery.domain.usecase

import androidx.paging.PagingData
import com.smartgallery.domain.model.MediaItem
import com.smartgallery.domain.model.MediaType
import com.smartgallery.domain.repository.MediaRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Use case for retrieving paginated media items from the gallery.
 */
class GetMediaItemsUseCase @Inject constructor(
    private val mediaRepository: MediaRepository,
) {
    operator fun invoke(
        mediaType: MediaType = MediaType.ALL,
        bucketId: Long? = null,
    ): Flow<PagingData<MediaItem>> {
        return mediaRepository.getMediaItems(mediaType, bucketId)
    }
}

/**
 * Use case for retrieving a single media item by ID.
 */
class GetMediaItemUseCase @Inject constructor(
    private val mediaRepository: MediaRepository,
) {
    suspend operator fun invoke(id: Long): MediaItem? {
        return mediaRepository.getMediaItem(id)
    }
}

/**
 * Use case for retrieving media items grouped by date.
 */
class GetMediaByDateUseCase @Inject constructor(
    private val mediaRepository: MediaRepository,
) {
    operator fun invoke(): Flow<Map<String, List<MediaItem>>> {
        return mediaRepository.getMediaItemsGroupedByDate()
    }
}

/**
 * Use case for retrieving media items with location data.
 */
class GetMediaWithLocationUseCase @Inject constructor(
    private val mediaRepository: MediaRepository,
) {
    operator fun invoke(): Flow<List<MediaItem>> {
        return mediaRepository.getMediaItemsWithLocation()
    }
}

