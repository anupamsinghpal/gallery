package com.smartgallery.presentation.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgallery.domain.model.LocationGroup
import com.smartgallery.domain.model.LocationGrouping
import com.smartgallery.domain.model.MediaItem
import com.smartgallery.domain.repository.MediaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MapViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    // All location groups (unfiltered)
    private var allGroups: List<LocationGroup> = emptyList()

    init {
        loadMediaWithLocation()
    }

    /**
     * Load all media items with GPS data.
     */
    private fun loadMediaWithLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                mediaRepository.getMediaItemsWithLocation().collect { items ->
                    // Group items by location
                    allGroups = LocationGrouping.groupByDistance(
                        items = items,
                        thresholdMeters = 150.0,
                    )

                    _uiState.update { state ->
                        state.copy(
                            allMediaItems = items,
                            locationGroups = allGroups,
                            visibleGroups = allGroups, // Initially show all
                            isLoading = false,
                        )
                    }

                    // Set initial camera position to first group
                    allGroups.firstOrNull()?.let { firstGroup ->
                        _uiState.update { state ->
                            if (state.cameraLatitude == 0.0 && state.cameraLongitude == 0.0) {
                                state.copy(
                                    cameraLatitude = firstGroup.latitude,
                                    cameraLongitude = firstGroup.longitude,
                                    cameraZoom = 12f,
                                )
                            } else {
                                state
                            }
                        }
                    }
                }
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
     * Update visible bounds when map camera moves.
     */
    fun onBoundsChanged(
        minLat: Double,
        maxLat: Double,
        minLng: Double,
        maxLng: Double,
        zoom: Float,
    ) {
        _uiState.update { state ->
            val filteredGroups = LocationGrouping.filterByBounds(
                groups = allGroups,
                minLat = minLat,
                maxLat = maxLat,
                minLng = minLng,
                maxLng = maxLng,
            )

            // Calculate total visible items
            val visibleItemCount = filteredGroups.sumOf { it.itemCount }

            state.copy(
                visibleGroups = filteredGroups,
                visibleItemCount = visibleItemCount,
                cameraZoom = zoom,
                showClusterMode = visibleItemCount > 10 && zoom < 14f,
            )
        }
    }

    /**
     * Update camera position.
     */
    fun onCameraPositionChanged(latitude: Double, longitude: Double, zoom: Float) {
        _uiState.update { 
            it.copy(
                cameraLatitude = latitude,
                cameraLongitude = longitude,
                cameraZoom = zoom,
            )
        }
    }

    /**
     * Select a location group.
     */
    fun selectGroup(group: LocationGroup) {
        _uiState.update { 
            it.copy(
                selectedGroup = group,
                cameraLatitude = group.centerLatitude,
                cameraLongitude = group.centerLongitude,
                cameraZoom = 15f, // Zoom in on selected group
            )
        }
    }

    /**
     * Clear group selection.
     */
    fun clearSelection() {
        _uiState.update { it.copy(selectedGroup = null) }
    }

    /**
     * Toggle bottom sheet visibility.
     */
    fun setBottomSheetExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isBottomSheetExpanded = expanded) }
    }

    /**
     * Set sheet to peek (partially visible) or hidden.
     */
    fun setSheetPeek(peek: Boolean) {
        _uiState.update { it.copy(isSheetPeeking = peek) }
    }
}

data class MapUiState(
    val allMediaItems: List<MediaItem> = emptyList(),
    val locationGroups: List<LocationGroup> = emptyList(),
    val visibleGroups: List<LocationGroup> = emptyList(),
    val visibleItemCount: Int = 0,
    val selectedGroup: LocationGroup? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val cameraLatitude: Double = 0.0,
    val cameraLongitude: Double = 0.0,
    val cameraZoom: Float = 10f,
    val showClusterMode: Boolean = false,
    val isBottomSheetExpanded: Boolean = true,
    val isSheetPeeking: Boolean = true,
)

