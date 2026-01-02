package com.smartgallery.data.local.db.entity

import android.net.Uri
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Cached media item for faster queries and offline access.
 */
@Entity(
    tableName = "media_cache",
    indices = [
        Index(value = ["date_added"]),
        Index(value = ["bucket_id"]),
        Index(value = ["latitude", "longitude"]),
    ]
)
data class MediaCacheEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Long,

    @ColumnInfo(name = "uri")
    val uri: Uri,

    @ColumnInfo(name = "display_name")
    val displayName: String,

    @ColumnInfo(name = "mime_type")
    val mimeType: String,

    @ColumnInfo(name = "date_added")
    val dateAdded: LocalDateTime,

    @ColumnInfo(name = "date_taken")
    val dateTaken: LocalDateTime?,

    @ColumnInfo(name = "date_modified")
    val dateModified: LocalDateTime,

    @ColumnInfo(name = "size")
    val size: Long,

    @ColumnInfo(name = "width")
    val width: Int,

    @ColumnInfo(name = "height")
    val height: Int,

    @ColumnInfo(name = "duration")
    val duration: Long? = null,

    @ColumnInfo(name = "bucket_id")
    val bucketId: Long? = null,

    @ColumnInfo(name = "bucket_display_name")
    val bucketDisplayName: String? = null,

    @ColumnInfo(name = "latitude")
    val latitude: Double? = null,

    @ColumnInfo(name = "longitude")
    val longitude: Double? = null,

    @ColumnInfo(name = "cached_at")
    val cachedAt: LocalDateTime = LocalDateTime.now(),
)

