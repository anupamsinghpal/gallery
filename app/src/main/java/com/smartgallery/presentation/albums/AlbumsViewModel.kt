package com.smartgallery.presentation.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgallery.domain.model.MediaType
import com.smartgallery.domain.repository.Album
import com.smartgallery.domain.repository.MediaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlbumsViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlbumsUiState())
    val uiState: StateFlow<AlbumsUiState> = _uiState.asStateFlow()

    init {
        loadAlbums()
    }

    fun loadAlbums() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            mediaRepository.getAlbums()
                .catch { e ->
                    _uiState.update { 
                        it.copy(
                            isLoading = false, 
                            error = e.message ?: "Failed to load albums"
                        ) 
                    }
                }
                .collect { albums ->
                    _uiState.update { 
                        it.copy(
                            albums = albums,
                            isLoading = false,
                            error = null,
                        ) 
                    }
                }
        }
    }

    fun selectAlbum(album: Album) {
        _uiState.update { it.copy(selectedAlbum = album) }
    }

    fun clearSelectedAlbum() {
        _uiState.update { it.copy(selectedAlbum = null) }
    }

    /**
     * Get media items for a specific album.
     */
    suspend fun getAlbumMediaItems(albumId: Long, limit: Int = 1000): List<com.smartgallery.domain.model.MediaItem> {
        return mediaRepository.getAllMediaItems(
            mediaType = MediaType.ALL,
            limit = limit,
        ).filter { it.bucketId == albumId }
    }
}

data class AlbumsUiState(
    val albums: List<Album> = emptyList(),
    val selectedAlbum: Album? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
) {
    val hasAlbums: Boolean get() = albums.isNotEmpty()
}

