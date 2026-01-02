package com.smartgallery.presentation.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.smartgallery.domain.model.MediaItem
import com.smartgallery.domain.model.MediaType
import com.smartgallery.domain.usecase.GetMediaItemsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val getMediaItemsUseCase: GetMediaItemsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GalleryUiState())
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val mediaItems: Flow<PagingData<MediaItem>> = _uiState
        .flatMapLatest { state ->
            getMediaItemsUseCase(
                mediaType = state.mediaTypeFilter,
                bucketId = state.selectedBucketId,
            )
        }
        .cachedIn(viewModelScope)

    fun setMediaTypeFilter(mediaType: MediaType) {
        _uiState.update { it.copy(mediaTypeFilter = mediaType) }
    }

    fun setSelectedBucket(bucketId: Long?) {
        _uiState.update { it.copy(selectedBucketId = bucketId) }
    }

    fun setGridColumns(columns: Int) {
        _uiState.update { it.copy(gridColumns = columns.coerceIn(2, 6)) }
    }

    fun toggleSelectionMode() {
        _uiState.update { 
            it.copy(
                isSelectionMode = !it.isSelectionMode,
                selectedItems = if (it.isSelectionMode) emptySet() else it.selectedItems
            )
        }
    }

    fun toggleItemSelection(mediaId: Long) {
        _uiState.update { state ->
            val newSelection = if (mediaId in state.selectedItems) {
                state.selectedItems - mediaId
            } else {
                state.selectedItems + mediaId
            }
            state.copy(selectedItems = newSelection)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedItems = emptySet(), isSelectionMode = false) }
    }

    fun selectAll(items: List<MediaItem>) {
        _uiState.update { 
            it.copy(selectedItems = items.map { item -> item.id }.toSet())
        }
    }
}

data class GalleryUiState(
    val mediaTypeFilter: MediaType = MediaType.ALL,
    val selectedBucketId: Long? = null,
    val gridColumns: Int = 4,
    val isSelectionMode: Boolean = false,
    val selectedItems: Set<Long> = emptySet(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

