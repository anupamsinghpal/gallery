package com.smartgallery.presentation.people

import android.content.ContentResolver
import android.content.ContentUris
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgallery.data.local.db.dao.FaceClusterDao
import com.smartgallery.data.local.db.entity.FaceReviewItemEntity
import com.smartgallery.data.local.db.entity.PersonEntity
import com.smartgallery.data.local.mediastore.MediaStoreDataSource
import com.smartgallery.domain.model.MediaType
import com.smartgallery.ml.FaceClusterManager
import com.smartgallery.ml.FaceDetector
import com.smartgallery.ml.FaceEmbedder
import com.smartgallery.ml.MLModelProvider
import com.smartgallery.ml.PlaceholderMLProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class PeopleViewModel @Inject constructor(
    private val faceClusterDao: FaceClusterDao,
    private val faceClusterManager: FaceClusterManager,
    private val mlModelProvider: MLModelProvider,
    private val mediaStoreDataSource: MediaStoreDataSource,
    private val contentResolver: ContentResolver,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PeopleUiState())
    val uiState: StateFlow<PeopleUiState> = _uiState.asStateFlow()
    
    // Expose direct interfaces for face processing
    private val faceDetector: FaceDetector
        get() = (mlModelProvider as? PlaceholderMLProvider)?.faceDetector
            ?: throw IllegalStateException("FaceDetector not available")
    
    private val faceEmbedder: FaceEmbedder
        get() = (mlModelProvider as? PlaceholderMLProvider)?.faceEmbedder
            ?: throw IllegalStateException("FaceEmbedder not available")

    init {
        loadData()
    }

    /**
     * Load all data: persons and pending reviews.
     */
    private fun loadData() {
        viewModelScope.launch {
            // Combine persons flow with review count flow
            combine(
                faceClusterDao.getAllPersons(),
                faceClusterManager.getPendingReviewCount(),
                faceClusterManager.getPendingReviews(),
            ) { personEntities, reviewCount, reviewItems ->
                Triple(personEntities, reviewCount, reviewItems)
            }.collect { (personEntities, reviewCount, reviewItems) ->
                // Build a mediaUri for every person that has a representative face
                val faceIdToUri: Map<Long, String> = personEntities
                    .mapNotNull { it.representativeFaceId }
                    .toSet()
                    .mapNotNull { faceId ->
                        faceClusterDao.getFaceEmbeddingById(faceId)?.let { face ->
                            faceId to ContentUris.withAppendedId(
                                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                                face.mediaId,
                            ).toString()
                        }
                    }
                    .toMap()

                val persons = personEntities.map { entity ->
                    PersonUiModel(
                        id = entity.id,
                        name = entity.name,
                        thumbnailUri = entity.representativeFaceId?.let { faceIdToUri[it] },
                        photoCount = entity.faceCount,
                        confidenceThreshold = entity.confidenceThreshold,
                    )
                }

                _uiState.update { 
                    it.copy(
                        persons = persons,
                        pendingReviewCount = reviewCount,
                        reviewItems = reviewItems.map { item ->
                            ReviewItemUiModel(
                                id = item.id,
                                faceId = item.faceId,
                                mediaId = item.mediaId,
                                suggestedPersonId = item.suggestedPersonId,
                                suggestedPersonName = personEntities.find { p -> p.id == item.suggestedPersonId }?.name,
                                similarityScore = item.similarityScore,
                                faceCropUri = item.faceCropUri,
                            )
                        },
                        isLoading = false,
                    )
                }
            }
        }
    }

    /**
     * Start face scanning process.
     * Scans images, detects faces, extracts embeddings, and clusters.
     */
    fun startFaceScanning() {
        viewModelScope.launch {
            _uiState.update { 
                it.copy(
                    isLoading = true, 
                    isScanningInProgress = true,
                    scanProgress = 0f,
                    scanStatus = "Preparing...",
                    error = null,
                )
            }

            try {
                // Check if ML model is ready
                if (!mlModelProvider.isReady()) {
                    _uiState.update { 
                        it.copy(
                            isLoading = false,
                            isScanningInProgress = false,
                            error = "Face detection model not ready. Please wait...",
                        )
                    }
                    return@launch
                }

                // Get all images
                _uiState.update { it.copy(scanStatus = "Loading images...") }
                val images = mediaStoreDataSource.queryMediaItems(
                    mediaType = MediaType.IMAGE,
                    limit = 500, // Limit for demo
                    offset = 0,
                )
                
                if (images.isEmpty()) {
                    _uiState.update { 
                        it.copy(
                            isLoading = false,
                            isScanningInProgress = false,
                            scanStatus = "No images found",
                        )
                    }
                    return@launch
                }

                var processedCount = 0
                var facesFound = 0
                var clustersCreated = 0

                // Process each image
                for ((index, mediaItem) in images.withIndex()) {
                    _uiState.update { 
                        it.copy(
                            scanProgress = index.toFloat() / images.size,
                            scanStatus = "Scanning ${index + 1}/${images.size}...\n$facesFound faces found",
                        )
                    }

                    try {
                        // Load bitmap
                        val bitmap = loadBitmap(mediaItem.uri) ?: continue
                        
                        // Detect faces
                        val detectedFaces = faceDetector.detectFaces(bitmap)
                        
                        for (face in detectedFaces) {
                            // Crop face region
                            val faceCrop = cropFace(bitmap, face.boundingBox)
                            if (faceCrop == null) continue
                            
                            // Extract embedding
                            val embedding = faceEmbedder.embed(faceCrop)
                            if (embedding == null) {
                                faceCrop.recycle()
                                continue
                            }
                            
                            // Calculate blur score
                            val blurScore = mlModelProvider.getFaceProcessor().calculateBlurScore(faceCrop)
                            
                            // Process and cluster
                            val result = faceClusterManager.processFace(
                                mediaId = mediaItem.id,
                                embedding = embedding,
                                boundingBox = face.boundingBox,
                                confidence = face.confidence,
                                blurScore = blurScore,
                            )
                            
                            facesFound++
                            
                            // If no match and good quality, create new person
                            if (result.matchResult == null && !result.face.isBlurry) {
                                faceClusterManager.createNewPerson(result.face)
                                clustersCreated++
                            }
                            
                            faceCrop.recycle()
                        }
                        
                        bitmap.recycle()
                        
                    } catch (e: Exception) {
                        // Skip problematic images
                        continue
                    }
                    
                    processedCount++
                }

                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        isScanningInProgress = false,
                        scanProgress = 1f,
                        scanStatus = "Done! Found $facesFound faces, created $clustersCreated people",
                    )
                }

            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        isScanningInProgress = false,
                        error = e.message ?: "Face scanning failed",
                    )
                }
            }
        }
    }
    
    /**
     * Load bitmap from URI.
     */
    private suspend fun loadBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            contentResolver.openInputStream(uri)?.use { inputStream ->
                BitmapFactory.decodeStream(inputStream)
            }
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Crop face region from bitmap.
     */
    private fun cropFace(bitmap: Bitmap, rect: android.graphics.Rect): Bitmap? {
        return try {
            // Ensure rect is within bounds
            val left = rect.left.coerceIn(0, bitmap.width - 1)
            val top = rect.top.coerceIn(0, bitmap.height - 1)
            val width = rect.width().coerceIn(1, bitmap.width - left)
            val height = rect.height().coerceIn(1, bitmap.height - top)
            
            Bitmap.createBitmap(bitmap, left, top, width, height)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Select a person to view their photos.
     */
    fun selectPerson(personId: Long) {
        _uiState.update { it.copy(selectedPersonId = personId) }
    }

    /**
     * Clear person selection.
     */
    fun clearSelection() {
        _uiState.update { it.copy(selectedPersonId = null) }
    }

    /**
     * Open review suggestions screen.
     */
    fun openReviewSuggestions() {
        _uiState.update { it.copy(showReviewSuggestions = true) }
    }

    /**
     * Close review suggestions screen.
     */
    fun closeReviewSuggestions() {
        _uiState.update { it.copy(showReviewSuggestions = false) }
    }

    /**
     * Confirm a review item: face belongs to suggested person.
     */
    fun confirmReview(reviewItem: ReviewItemUiModel) {
        viewModelScope.launch {
            faceClusterManager.confirmFaceAssignment(
                faceId = reviewItem.faceId,
                personId = reviewItem.suggestedPersonId,
                similarity = reviewItem.similarityScore,
            )
        }
    }

    /**
     * Reject a review item: face does NOT belong to suggested person.
     */
    fun rejectReview(reviewItem: ReviewItemUiModel) {
        viewModelScope.launch {
            faceClusterManager.rejectFaceAssignment(
                faceId = reviewItem.faceId,
                personId = reviewItem.suggestedPersonId,
                similarity = reviewItem.similarityScore,
            )
        }
    }
    
    /**
     * Create new person from a rejected review face.
     */
    fun createPersonFromReview(reviewItem: ReviewItemUiModel) {
        viewModelScope.launch {
            val face = faceClusterDao.getFaceEmbeddingById(reviewItem.faceId) ?: return@launch
            faceClusterManager.createNewPerson(face)
        }
    }
    
    /**
     * Reassign review face to different person.
     */
    fun reassignReview(reviewItem: ReviewItemUiModel, toPersonId: Long) {
        viewModelScope.launch {
            faceClusterManager.reassignFace(
                faceId = reviewItem.faceId,
                fromPersonId = reviewItem.suggestedPersonId,
                toPersonId = toPersonId,
                similarity = reviewItem.similarityScore,
            )
        }
    }

    /**
     * Rename a person.
     */
    fun renamePerson(personId: Long, name: String) {
        viewModelScope.launch {
            faceClusterDao.updatePersonName(personId, name)
        }
    }

    /**
     * Hide a person from the list.
     */
    fun hidePerson(personId: Long) {
        viewModelScope.launch {
            faceClusterDao.setPersonHidden(personId, true)
        }
    }
    
    /**
     * Clear any error message.
     */
    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun setSearchActive(active: Boolean) {
        _uiState.update { it.copy(isSearchActive = active, searchQuery = if (!active) "" else it.searchQuery) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }
}

data class PeopleUiState(
    val persons: List<PersonUiModel> = emptyList(),
    val reviewItems: List<ReviewItemUiModel> = emptyList(),
    val isLoading: Boolean = false,
    val isScanningInProgress: Boolean = false,
    val scanProgress: Float = 0f,
    val scanStatus: String = "",
    val error: String? = null,
    val selectedPersonId: Long? = null,
    val pendingReviewCount: Int = 0,
    val showReviewSuggestions: Boolean = false,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
) {
    val filteredPersons: List<PersonUiModel>
        get() = if (searchQuery.isBlank()) persons
                else persons.filter { it.name?.contains(searchQuery, ignoreCase = true) == true }
}

/**
 * UI model for review item.
 */
data class ReviewItemUiModel(
    val id: Long,
    val faceId: Long,
    val mediaId: Long,
    val suggestedPersonId: Long,
    val suggestedPersonName: String?,
    val similarityScore: Float,
    val faceCropUri: String?,
)

