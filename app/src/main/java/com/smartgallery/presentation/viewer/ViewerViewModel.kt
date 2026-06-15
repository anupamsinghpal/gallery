package com.smartgallery.presentation.viewer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgallery.domain.model.MediaItem
import com.smartgallery.domain.model.MediaMetadata
import com.smartgallery.domain.model.MediaType
import com.smartgallery.domain.repository.MediaRepository
import com.smartgallery.domain.usecase.GetMediaMetadataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ViewerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val mediaRepository: MediaRepository,
    private val getMediaMetadataUseCase: GetMediaMetadataUseCase,
) : ViewModel() {

    private val mediaId: Long = savedStateHandle.get<Long>("mediaId") ?: 0L
    private val initialIndex: Int = savedStateHandle.get<Int>("initialIndex") ?: 0
    private val bucketId: Long? = savedStateHandle.get<Long>("bucketId")?.takeIf { it != -1L }

    private val _uiState = MutableStateFlow(ViewerUiState(initialIndex = initialIndex))
    val uiState: StateFlow<ViewerUiState> = _uiState.asStateFlow()

    // Cache for metadata by media ID
    private val metadataCache = mutableMapOf<Long, MediaMetadata>()

    init {
        loadAllMediaItems()
    }

    /**
     * Load all media items for swipe navigation.
     * If bucketId is provided, only load items from that bucket (album).
     */
    private fun loadAllMediaItems() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                // Load media items based on context (all or specific album)
                val items = if (bucketId != null) {
                    // Load items from specific album
                    mediaRepository.getAllMediaItems(
                        mediaType = MediaType.ALL,
                        limit = 1000,
                    ).filter { it.bucketId == bucketId }
                } else {
                    // Load all media items (limited for memory safety)
                    mediaRepository.getAllMediaItems(
                        mediaType = MediaType.ALL,
                        limit = 1000,
                    )
                }
                
                // Find the initial item's position
                val startIndex = items.indexOfFirst { it.id == mediaId }.takeIf { it >= 0 } ?: initialIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
                val currentItem = items.getOrNull(startIndex)

                _uiState.update { 
                    it.copy(
                        mediaItems = items,
                        currentMediaItem = currentItem,
                        currentIndex = startIndex,
                        initialIndex = startIndex,
                        isLoading = false,
                        error = null,
                    )
                }

                // Load metadata for current item
                currentItem?.let { loadMetadataForItem(it) }

            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Failed to load media",
                    )
                }
            }
        }
    }

    /**
     * Called when user swipes to a new page.
     */
    fun onPageChanged(newIndex: Int) {
        val items = _uiState.value.mediaItems
        if (newIndex < 0 || newIndex >= items.size) return
        
        val newItem = items[newIndex]

        _uiState.update { 
            it.copy(
                currentIndex = newIndex,
                currentMediaItem = newItem,
                metadata = metadataCache[newItem.id], // Use cached metadata if available
                isVideoPlaying = false, // Stop video when swiping
                isZoomed = false, // Reset zoom when swiping
            )
        }

        // Load metadata if not cached
        if (!metadataCache.containsKey(newItem.id)) {
            loadMetadataForItem(newItem)
        }

        // Preload adjacent metadata
        preloadAdjacentMetadata(newIndex)
    }

    /**
     * Load metadata for a specific media item.
     */
    private fun loadMetadataForItem(mediaItem: MediaItem) {
        viewModelScope.launch {
            try {
                val metadata = getMediaMetadataUseCase(mediaItem)
                metadataCache[mediaItem.id] = metadata
                
                // Update state if this is still the current item
                if (_uiState.value.currentMediaItem?.id == mediaItem.id) {
                    _uiState.update { it.copy(metadata = metadata) }
                }
            } catch (e: Exception) {
                // Metadata loading failure is non-critical
            }
        }
    }

    /**
     * Preload metadata for adjacent items.
     */
    private fun preloadAdjacentMetadata(currentIndex: Int) {
        val items = _uiState.value.mediaItems
        
        // Preload previous and next items
        listOf(currentIndex - 1, currentIndex + 1).forEach { index ->
            items.getOrNull(index)?.let { item ->
                if (!metadataCache.containsKey(item.id)) {
                    loadMetadataForItem(item)
                }
            }
        }
    }

    fun toggleControlsVisibility() {
        _uiState.update { it.copy(showControls = !it.showControls) }
    }

    fun setBottomSheetExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isBottomSheetExpanded = expanded) }
    }

    fun setVideoPlaying(playing: Boolean) {
        _uiState.update { it.copy(isVideoPlaying = playing) }
    }

    fun setZoomed(zoomed: Boolean) {
        _uiState.update { it.copy(isZoomed = zoomed) }
    }

    fun onMediaDeleted(deletedId: Long) {
        val currentState = _uiState.value
        val updatedItems = currentState.mediaItems.filterNot { it.id == deletedId }

        if (updatedItems.isEmpty()) {
            _uiState.update {
                it.copy(
                    mediaItems = emptyList(),
                    currentMediaItem = null,
                    metadata = null,
                    currentIndex = 0,
                )
            }
            return
        }

        val newIndex = currentState.currentIndex.coerceIn(0, updatedItems.lastIndex)
        val newCurrentItem = updatedItems[newIndex]

        _uiState.update {
            it.copy(
                mediaItems = updatedItems,
                currentMediaItem = newCurrentItem,
                metadata = metadataCache[newCurrentItem.id],
                currentIndex = newIndex,
            )
        }

        if (!metadataCache.containsKey(newCurrentItem.id)) {
            loadMetadataForItem(newCurrentItem)
        }
    }
}

data class ViewerUiState(
    val mediaItems: List<MediaItem> = emptyList(),
    val currentMediaItem: MediaItem? = null,
    val metadata: MediaMetadata? = null,
    val currentIndex: Int = 0,
    val initialIndex: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null,
    val showControls: Boolean = true,
    val isBottomSheetExpanded: Boolean = false,
    val isVideoPlaying: Boolean = false,
    val isZoomed: Boolean = false,
) {
    val totalCount: Int get() = mediaItems.size
    val hasItems: Boolean get() = mediaItems.isNotEmpty()
    val canGoBack: Boolean get() = currentIndex > 0
    val canGoForward: Boolean get() = currentIndex < mediaItems.size - 1
}
