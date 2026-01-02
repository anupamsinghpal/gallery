package com.smartgallery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.smartgallery.data.local.db.entity.FaceEmbeddingEntity
import com.smartgallery.data.local.db.entity.FaceReviewItemEntity
import com.smartgallery.data.local.db.entity.PersonEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FaceClusterDao {

    // ========================================================================
    // Face Embeddings
    // ========================================================================
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFaceEmbedding(embedding: FaceEmbeddingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFaceEmbeddings(embeddings: List<FaceEmbeddingEntity>)

    @Update
    suspend fun updateFaceEmbedding(embedding: FaceEmbeddingEntity)

    @Query("SELECT * FROM face_embeddings WHERE id = :id")
    suspend fun getFaceEmbeddingById(id: Long): FaceEmbeddingEntity?

    @Query("SELECT * FROM face_embeddings WHERE media_id = :mediaId")
    fun getFaceEmbeddingsByMediaId(mediaId: Long): Flow<List<FaceEmbeddingEntity>>

    @Query("SELECT * FROM face_embeddings WHERE person_id = :personId")
    fun getFaceEmbeddingsByPersonId(personId: Long): Flow<List<FaceEmbeddingEntity>>

    @Query("SELECT * FROM face_embeddings WHERE person_id IS NULL")
    fun getUnclusteredFaces(): Flow<List<FaceEmbeddingEntity>>
    
    @Query("SELECT * FROM face_embeddings WHERE person_id IS NULL")
    suspend fun getUnclusteredFacesSync(): List<FaceEmbeddingEntity>

    @Query("SELECT COUNT(*) FROM face_embeddings WHERE media_id = :mediaId")
    suspend fun getFaceCountForMedia(mediaId: Long): Int
    
    @Query("SELECT COUNT(*) FROM face_embeddings")
    suspend fun getTotalFaceCount(): Int

    @Query("UPDATE face_embeddings SET person_id = :personId, updated_at = datetime('now') WHERE id = :faceId")
    suspend fun assignFaceToPerson(faceId: Long, personId: Long)

    @Query("UPDATE face_embeddings SET person_id = NULL, updated_at = datetime('now') WHERE id = :faceId")
    suspend fun unassignFace(faceId: Long)
    
    @Query("DELETE FROM face_embeddings WHERE media_id = :mediaId")
    suspend fun deleteFacesByMediaId(mediaId: Long)

    // ========================================================================
    // Persons (Clusters)
    // ========================================================================
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPerson(person: PersonEntity): Long

    @Update
    suspend fun updatePerson(person: PersonEntity)

    @Query("SELECT * FROM persons WHERE id = :id")
    suspend fun getPersonById(id: Long): PersonEntity?

    @Query("SELECT * FROM persons WHERE is_hidden = 0 ORDER BY face_count DESC")
    fun getAllPersons(): Flow<List<PersonEntity>>
    
    @Query("SELECT * FROM persons WHERE is_hidden = 0 ORDER BY face_count DESC")
    suspend fun getAllPersonsSync(): List<PersonEntity>
    
    @Query("SELECT COUNT(*) FROM persons WHERE is_hidden = 0")
    suspend fun getPersonCount(): Int

    @Query("SELECT * FROM persons WHERE name LIKE '%' || :query || '%'")
    fun searchPersons(query: String): Flow<List<PersonEntity>>

    @Query("UPDATE persons SET name = :name, updated_at = datetime('now') WHERE id = :personId")
    suspend fun updatePersonName(personId: Long, name: String)

    @Query("UPDATE persons SET is_hidden = :isHidden, updated_at = datetime('now') WHERE id = :personId")
    suspend fun setPersonHidden(personId: Long, isHidden: Boolean)

    @Query("UPDATE persons SET centroid_embedding = :embedding, updated_at = datetime('now') WHERE id = :personId")
    suspend fun updatePersonCentroid(personId: Long, embedding: FloatArray)

    @Query("UPDATE persons SET face_count = :count, updated_at = datetime('now') WHERE id = :personId")
    suspend fun updatePersonFaceCount(personId: Long, count: Int)

    @Query("UPDATE persons SET confidence_threshold = :threshold, updated_at = datetime('now') WHERE id = :personId")
    suspend fun updatePersonThreshold(personId: Long, threshold: Float)
    
    @Query("UPDATE persons SET representative_face_id = :faceId, updated_at = datetime('now') WHERE id = :personId")
    suspend fun updateRepresentativeFace(personId: Long, faceId: Long)

    @Query("DELETE FROM persons WHERE id = :id")
    suspend fun deletePerson(id: Long)

    @Transaction
    suspend fun mergePerson(fromPersonId: Long, toPersonId: Long) {
        // Move all faces to target person
        val fromFaces = getFaceEmbeddingsByPersonIdSync(fromPersonId)
        fromFaces.forEach { face ->
            assignFaceToPerson(face.id, toPersonId)
        }
        // Update face count
        val newCount = getFaceEmbeddingsByPersonIdSync(toPersonId).size
        updatePersonFaceCount(toPersonId, newCount)
        // Delete source person
        deletePerson(fromPersonId)
    }

    @Query("SELECT * FROM face_embeddings WHERE person_id = :personId")
    suspend fun getFaceEmbeddingsByPersonIdSync(personId: Long): List<FaceEmbeddingEntity>
    
    // ========================================================================
    // Face Review Items (Uncertain Matches)
    // ========================================================================
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewItem(item: FaceReviewItemEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewItems(items: List<FaceReviewItemEntity>)
    
    @Update
    suspend fun updateReviewItem(item: FaceReviewItemEntity)
    
    @Query("SELECT * FROM face_review_items WHERE id = :id")
    suspend fun getReviewItemById(id: Long): FaceReviewItemEntity?
    
    @Query("SELECT * FROM face_review_items WHERE face_id = :faceId")
    suspend fun getReviewItemByFaceId(faceId: Long): FaceReviewItemEntity?
    
    @Query("SELECT * FROM face_review_items WHERE status = 'PENDING' ORDER BY similarity_score DESC")
    fun getPendingReviewItems(): Flow<List<FaceReviewItemEntity>>
    
    @Query("SELECT * FROM face_review_items WHERE status = 'PENDING' ORDER BY similarity_score DESC")
    suspend fun getPendingReviewItemsSync(): List<FaceReviewItemEntity>
    
    @Query("SELECT * FROM face_review_items WHERE status = 'PENDING' AND suggested_person_id = :personId ORDER BY similarity_score DESC")
    fun getPendingReviewItemsForPerson(personId: Long): Flow<List<FaceReviewItemEntity>>
    
    @Query("SELECT COUNT(*) FROM face_review_items WHERE status = 'PENDING'")
    fun getPendingReviewCount(): Flow<Int>
    
    @Query("SELECT COUNT(*) FROM face_review_items WHERE status = 'PENDING'")
    suspend fun getPendingReviewCountSync(): Int
    
    @Query("UPDATE face_review_items SET status = :status, reviewed_at = datetime('now') WHERE id = :itemId")
    suspend fun updateReviewStatus(itemId: Long, status: String)
    
    @Query("DELETE FROM face_review_items WHERE face_id = :faceId")
    suspend fun deleteReviewItemByFaceId(faceId: Long)
    
    @Query("DELETE FROM face_review_items WHERE status != 'PENDING'")
    suspend fun cleanupReviewedItems()
    
    /**
     * Complete review: confirm face belongs to suggested person.
     */
    @Transaction
    suspend fun confirmReview(reviewItemId: Long) {
        val item = getReviewItemById(reviewItemId) ?: return
        
        // Assign face to the suggested person
        assignFaceToPerson(item.faceId, item.suggestedPersonId)
        
        // Mark review as confirmed
        updateReviewStatus(reviewItemId, "CONFIRMED")
    }
    
    /**
     * Complete review: reject suggested assignment.
     */
    @Transaction
    suspend fun rejectReview(reviewItemId: Long) {
        // Just mark as rejected, face stays unassigned
        updateReviewStatus(reviewItemId, "REJECTED")
    }
    
    /**
     * Reassign face to a different person during review.
     */
    @Transaction
    suspend fun reassignFromReview(reviewItemId: Long, newPersonId: Long) {
        val item = getReviewItemById(reviewItemId) ?: return
        
        // Assign face to the new person
        assignFaceToPerson(item.faceId, newPersonId)
        
        // Mark review as confirmed (but reassigned)
        updateReviewStatus(reviewItemId, "CONFIRMED")
    }
}

