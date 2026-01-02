package com.smartgallery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.smartgallery.data.local.db.entity.SyncQueueEntity
import com.smartgallery.data.local.db.entity.SyncStatus
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

@Dao
interface SyncQueueDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(syncJob: SyncQueueEntity): Long

    @Update
    suspend fun update(syncJob: SyncQueueEntity)

    @Query("SELECT * FROM sync_queue WHERE id = :id")
    suspend fun getById(id: Long): SyncQueueEntity?

    @Query("SELECT * FROM sync_queue WHERE status = :status ORDER BY created_at ASC")
    fun getByStatus(status: String): Flow<List<SyncQueueEntity>>

    @Query("""
        SELECT * FROM sync_queue 
        WHERE status = 'PENDING' 
        AND (next_retry_at IS NULL OR next_retry_at <= :now)
        ORDER BY created_at ASC
        LIMIT :limit
    """)
    suspend fun getPendingJobs(now: LocalDateTime, limit: Int = 10): List<SyncQueueEntity>

    @Query("UPDATE sync_queue SET status = :status, updated_at = datetime('now') WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("""
        UPDATE sync_queue 
        SET status = 'FAILED', 
            retry_count = retry_count + 1, 
            last_error = :error,
            next_retry_at = :nextRetry,
            updated_at = datetime('now')
        WHERE id = :id
    """)
    suspend fun markFailed(id: Long, error: String, nextRetry: LocalDateTime?)

    @Query("""
        UPDATE sync_queue 
        SET status = 'COMPLETED', 
            completed_at = datetime('now'),
            updated_at = datetime('now')
        WHERE id = :id
    """)
    suspend fun markCompleted(id: Long)

    @Query("DELETE FROM sync_queue WHERE status = 'COMPLETED' AND completed_at < :before")
    suspend fun deleteCompletedBefore(before: LocalDateTime)

    @Query("DELETE FROM sync_queue WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COUNT(*) FROM sync_queue WHERE status = 'PENDING'")
    fun getPendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE status = 'FAILED' AND retry_count >= max_retries")
    fun getFailedCount(): Flow<Int>
}

