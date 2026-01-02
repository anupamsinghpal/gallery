package com.smartgallery.ml

import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.util.Log
import com.smartgallery.data.local.db.dao.FaceClusterDao
import com.smartgallery.data.local.db.dao.FeedbackDao
import com.smartgallery.data.local.db.entity.FaceClusterFeedbackEntity
import com.smartgallery.data.local.db.entity.FaceEmbeddingEntity
import com.smartgallery.data.local.db.entity.FaceReviewItemEntity
import com.smartgallery.data.local.db.entity.PersonEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

private const val TAG = "FaceClusterManager"

/**
 * Manager for face clustering operations.
 * 
 * This class handles:
 * - Storing face embeddings
 * - Computing similarity between faces (cosine similarity)
 * - Centroid-based clustering into person groups
 * - Creating review items for uncertain matches
 * - Handling user feedback to improve clustering
 * - Managing per-person confidence thresholds
 * 
 * CLUSTERING ALGORITHM:
 * 1. For each new face, compute similarity to all existing cluster centroids
 * 2. If best match >= threshold: auto-assign to that cluster
 * 3. If best match is in "uncertain range": create review item for user
 * 4. If no match above uncertain threshold: leave unclustered (or create new cluster)
 * 
 * NO deep learning training happens on-device - only:
 * - Centroid updates when faces are confirmed
 * - Threshold adjustments based on feedback
 */
@Singleton
class FaceClusterManager @Inject constructor(
    private val faceClusterDao: FaceClusterDao,
    private val feedbackDao: FeedbackDao,
) {
    companion object {
        const val DEFAULT_SIMILARITY_THRESHOLD = 0.6f
        const val MIN_SIMILARITY_THRESHOLD = 0.4f
        const val MAX_SIMILARITY_THRESHOLD = 0.85f
        const val UNCERTAIN_THRESHOLD_RANGE = 0.15f // Show for review if within this range of threshold
        const val MIN_CLUSTER_SIMILARITY = 0.45f    // Below this, don't even suggest
    }

    /**
     * Calculate cosine similarity between two embedding vectors.
     * Returns value in range [-1, 1], where 1 = identical.
     */
    fun cosineSimilarity(embedding1: FloatArray, embedding2: FloatArray): Float {
        require(embedding1.size == embedding2.size) { 
            "Embeddings must have same dimensions: ${embedding1.size} vs ${embedding2.size}" 
        }

        var dotProduct = 0f
        var norm1 = 0f
        var norm2 = 0f

        for (i in embedding1.indices) {
            dotProduct += embedding1[i] * embedding2[i]
            norm1 += embedding1[i] * embedding1[i]
            norm2 += embedding2[i] * embedding2[i]
        }

        val denominator = sqrt(norm1) * sqrt(norm2)
        return if (denominator > 0) dotProduct / denominator else 0f
    }

    /**
     * Find the best matching person cluster for a face embedding.
     */
    suspend fun findMatchingPerson(embedding: FloatArray): MatchResult? {
        val persons = faceClusterDao.getAllPersonsSync()
        if (persons.isEmpty()) return null

        var bestMatch: PersonEntity? = null
        var bestSimilarity = 0f

        for (person in persons) {
            val similarity = cosineSimilarity(embedding, person.centroidEmbedding)
            if (similarity > bestSimilarity) {
                bestSimilarity = similarity
                bestMatch = person
            }
        }

        // Ignore matches below minimum threshold
        if (bestSimilarity < MIN_CLUSTER_SIMILARITY) return null

        return bestMatch?.let { person ->
            val threshold = person.confidenceThreshold
            val isUncertain = bestSimilarity >= (threshold - UNCERTAIN_THRESHOLD_RANGE) &&
                    bestSimilarity < threshold

            MatchResult(
                person = person,
                similarity = bestSimilarity,
                isConfident = bestSimilarity >= threshold,
                isUncertain = isUncertain,
            )
        }
    }

    /**
     * Process a detected face: store embedding and handle clustering.
     * 
     * @return Pair of (FaceEmbeddingEntity, MatchResult?) 
     */
    suspend fun processFace(
        mediaId: Long,
        embedding: FloatArray,
        boundingBox: Rect,
        confidence: Float,
        blurScore: Float,
        faceCropUri: String? = null,
    ): ProcessFaceResult {
        val boundingBoxStr = "${boundingBox.left},${boundingBox.top},${boundingBox.width()},${boundingBox.height()}"
        
        // Find matching person
        val matchResult = findMatchingPerson(embedding)
        
        // Determine person assignment
        val personId = matchResult?.takeIf { it.isConfident }?.person?.id
        
        // Create face embedding entity
        val faceEntity = FaceEmbeddingEntity(
            mediaId = mediaId,
            embedding = embedding,
            boundingBox = boundingBoxStr,
            confidence = confidence,
            personId = personId,
            isBlurry = blurScore > 0.3f,
            blurScore = blurScore,
        )
        
        val faceId = faceClusterDao.insertFaceEmbedding(faceEntity)
        val savedFace = faceEntity.copy(id = faceId)
        
        // If confident match, update person centroid
        if (matchResult?.isConfident == true) {
            Log.d(TAG, "Auto-assigned face $faceId to person ${matchResult.person.id} (similarity=${matchResult.similarity})")
            updatePersonCentroid(matchResult.person.id)
        }
        
        // If uncertain match, create review item
        if (matchResult?.isUncertain == true) {
            Log.d(TAG, "Creating review item for face $faceId (similarity=${matchResult.similarity})")
            createReviewItem(savedFace, matchResult, boundingBoxStr, faceCropUri)
        }
        
        return ProcessFaceResult(
            face = savedFace,
            matchResult = matchResult,
            wasAutoAssigned = matchResult?.isConfident == true,
            needsReview = matchResult?.isUncertain == true,
        )
    }

    /**
     * Create a review item for uncertain match.
     */
    private suspend fun createReviewItem(
        face: FaceEmbeddingEntity,
        matchResult: MatchResult,
        boundingBox: String,
        faceCropUri: String?,
    ) {
        // Check if review item already exists
        val existing = faceClusterDao.getReviewItemByFaceId(face.id)
        if (existing != null) return
        
        val reviewItem = FaceReviewItemEntity(
            faceId = face.id,
            mediaId = face.mediaId,
            suggestedPersonId = matchResult.person.id,
            similarityScore = matchResult.similarity,
            status = "PENDING",
            faceCropUri = faceCropUri,
            boundingBox = boundingBox,
        )
        
        faceClusterDao.insertReviewItem(reviewItem)
    }

    /**
     * Store a new face embedding and attempt to cluster it.
     * (Legacy method for compatibility)
     */
    suspend fun storeFaceEmbedding(
        mediaId: Long,
        embedding: FloatArray,
        boundingBox: String,
        confidence: Float,
        isBlurry: Boolean,
        blurScore: Float?,
    ): FaceEmbeddingEntity {
        val matchResult = findMatchingPerson(embedding)

        val entity = FaceEmbeddingEntity(
            mediaId = mediaId,
            embedding = embedding,
            boundingBox = boundingBox,
            confidence = confidence,
            personId = matchResult?.takeIf { it.isConfident }?.person?.id,
            isBlurry = isBlurry,
            blurScore = blurScore,
        )

        val id = faceClusterDao.insertFaceEmbedding(entity)
        val savedEntity = entity.copy(id = id)
        
        // Create review item if uncertain
        if (matchResult?.isUncertain == true) {
            createReviewItem(savedEntity, matchResult, boundingBox, null)
        }
        
        return savedEntity
    }

    /**
     * Create a new person cluster from a face.
     */
    suspend fun createNewPerson(
        faceEmbedding: FaceEmbeddingEntity,
        name: String? = null,
    ): PersonEntity {
        val person = PersonEntity(
            name = name,
            centroidEmbedding = faceEmbedding.embedding,
            faceCount = 1,
            representativeFaceId = faceEmbedding.id,
            confidenceThreshold = DEFAULT_SIMILARITY_THRESHOLD,
        )

        val personId = faceClusterDao.insertPerson(person)

        // Assign face to new person
        faceClusterDao.assignFaceToPerson(faceEmbedding.id, personId)
        
        // Remove any review item for this face
        faceClusterDao.deleteReviewItemByFaceId(faceEmbedding.id)

        Log.d(TAG, "Created new person $personId with face ${faceEmbedding.id}")
        return person.copy(id = personId)
    }

    /**
     * Handle user confirmation that a face belongs to a person.
     * Updates centroid and potentially adjusts threshold.
     */
    suspend fun confirmFaceAssignment(
        faceId: Long,
        personId: Long,
        similarity: Float?,
    ) {
        // Record feedback
        feedbackDao.insertFaceClusterFeedback(
            FaceClusterFeedbackEntity(
                faceId = faceId,
                personId = personId,
                suggestedPersonId = personId,
                action = "CONFIRM",
                similarityScore = similarity,
            )
        )

        // Assign face to person
        faceClusterDao.assignFaceToPerson(faceId, personId)
        
        // Remove review item
        faceClusterDao.deleteReviewItemByFaceId(faceId)

        // Update person centroid
        updatePersonCentroid(personId)
        
        // If similarity was below threshold but user confirmed, adjust threshold down
        val person = faceClusterDao.getPersonById(personId)
        if (similarity != null && person != null && similarity < person.confidenceThreshold) {
            adjustPersonThreshold(personId, similarity, isCorrect = true)
        }
        
        Log.d(TAG, "Confirmed face $faceId belongs to person $personId")
    }

    /**
     * Handle user rejection of a face assignment.
     */
    suspend fun rejectFaceAssignment(
        faceId: Long,
        personId: Long,
        similarity: Float?,
    ) {
        // Record feedback
        feedbackDao.insertFaceClusterFeedback(
            FaceClusterFeedbackEntity(
                faceId = faceId,
                personId = personId,
                suggestedPersonId = null,
                action = "REJECT",
                similarityScore = similarity,
            )
        )

        // Unassign face (if it was assigned)
        faceClusterDao.unassignFace(faceId)
        
        // Remove review item
        faceClusterDao.deleteReviewItemByFaceId(faceId)

        // Increase threshold for this person to reduce false positives
        similarity?.let {
            adjustPersonThreshold(personId, it, isCorrect = false)
        }
        
        Log.d(TAG, "Rejected face $faceId from person $personId")
    }

    /**
     * Reassign a face to a different person.
     */
    suspend fun reassignFace(
        faceId: Long,
        fromPersonId: Long,
        toPersonId: Long,
        similarity: Float?,
    ) {
        // Record feedback
        feedbackDao.insertFaceClusterFeedback(
            FaceClusterFeedbackEntity(
                faceId = faceId,
                personId = fromPersonId,
                suggestedPersonId = toPersonId,
                action = "REASSIGN",
                similarityScore = similarity,
            )
        )

        // Reassign
        faceClusterDao.assignFaceToPerson(faceId, toPersonId)
        
        // Remove review item
        faceClusterDao.deleteReviewItemByFaceId(faceId)

        // Update both centroids
        updatePersonCentroid(fromPersonId)
        updatePersonCentroid(toPersonId)
        
        Log.d(TAG, "Reassigned face $faceId from person $fromPersonId to $toPersonId")
    }

    /**
     * Update person centroid based on all assigned faces.
     * Uses weighted average with optional L2 normalization.
     */
    suspend fun updatePersonCentroid(personId: Long) {
        val faces = faceClusterDao.getFaceEmbeddingsByPersonIdSync(personId)
        if (faces.isEmpty()) {
            // No faces left, delete person
            faceClusterDao.deletePerson(personId)
            return
        }

        val embeddingSize = faces.first().embedding.size
        val newCentroid = FloatArray(embeddingSize)

        // Average all embeddings (could weight by confidence)
        for (face in faces) {
            for (i in newCentroid.indices) {
                newCentroid[i] += face.embedding[i]
            }
        }
        for (i in newCentroid.indices) {
            newCentroid[i] /= faces.size
        }

        // L2 normalize
        val norm = sqrt(newCentroid.map { it * it }.sum())
        if (norm > 0) {
            for (i in newCentroid.indices) {
                newCentroid[i] /= norm
            }
        }

        faceClusterDao.updatePersonCentroid(personId, newCentroid)
        faceClusterDao.updatePersonFaceCount(personId, faces.size)
        
        // Update representative face (choose highest confidence non-blurry)
        val bestFace = faces
            .filter { !it.isBlurry }
            .maxByOrNull { it.confidence }
            ?: faces.first()
        faceClusterDao.updateRepresentativeFace(personId, bestFace.id)
    }

    /**
     * Adjust person-specific threshold based on feedback.
     */
    private suspend fun adjustPersonThreshold(
        personId: Long,
        similarity: Float,
        isCorrect: Boolean,
    ) {
        val person = faceClusterDao.getPersonById(personId) ?: return
        val currentThreshold = person.confidenceThreshold

        // If we rejected a face that was near threshold, increase threshold
        // If we confirmed a face that was below threshold, decrease threshold
        val adjustment = if (isCorrect) -0.02f else 0.03f
        val newThreshold = (currentThreshold + adjustment)
            .coerceIn(MIN_SIMILARITY_THRESHOLD, MAX_SIMILARITY_THRESHOLD)

        faceClusterDao.updatePersonThreshold(personId, newThreshold)
        Log.d(TAG, "Adjusted threshold for person $personId: $currentThreshold -> $newThreshold")
    }

    /**
     * Get pending review items.
     */
    fun getPendingReviews(): Flow<List<FaceReviewItemEntity>> {
        return faceClusterDao.getPendingReviewItems()
    }
    
    /**
     * Get pending review count.
     */
    fun getPendingReviewCount(): Flow<Int> {
        return faceClusterDao.getPendingReviewCount()
    }

    /**
     * Get faces that need user review (unclustered).
     */
    fun getUnclusteredFaces(): Flow<List<FaceEmbeddingEntity>> {
        return faceClusterDao.getUnclusteredFaces()
    }
    
    /**
     * Run clustering on all unclustered faces.
     * Creates review items for uncertain matches.
     */
    suspend fun reclusterUnassignedFaces() {
        val unclustered = faceClusterDao.getUnclusteredFacesSync()
        Log.d(TAG, "Reclustering ${unclustered.size} unclustered faces")
        
        for (face in unclustered) {
            val matchResult = findMatchingPerson(face.embedding)
            
            if (matchResult != null) {
                if (matchResult.isConfident) {
                    // Auto-assign
                    faceClusterDao.assignFaceToPerson(face.id, matchResult.person.id)
                    updatePersonCentroid(matchResult.person.id)
                } else if (matchResult.isUncertain) {
                    // Create review item
                    createReviewItem(face, matchResult, face.boundingBox, null)
                }
            }
        }
    }
}

/**
 * Result of matching a face to existing person clusters.
 */
data class MatchResult(
    val person: PersonEntity,
    val similarity: Float,
    val isConfident: Boolean,    // Above threshold, can auto-assign
    val isUncertain: Boolean,    // Near threshold, needs review
)

/**
 * Result of processing a face.
 */
data class ProcessFaceResult(
    val face: FaceEmbeddingEntity,
    val matchResult: MatchResult?,
    val wasAutoAssigned: Boolean,
    val needsReview: Boolean,
)

