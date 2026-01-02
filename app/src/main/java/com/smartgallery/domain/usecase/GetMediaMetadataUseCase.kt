package com.smartgallery.domain.usecase

import com.smartgallery.domain.model.MediaItem
import com.smartgallery.domain.model.MediaMetadata
import com.smartgallery.domain.repository.MediaRepository
import javax.inject.Inject

/**
 * Use case for retrieving EXIF metadata for a media item.
 */
class GetMediaMetadataUseCase @Inject constructor(
    private val mediaRepository: MediaRepository,
) {
    suspend operator fun invoke(mediaItem: MediaItem): MediaMetadata {
        return mediaRepository.getMediaMetadata(mediaItem)
    }
}

