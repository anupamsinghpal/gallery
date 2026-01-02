package com.smartgallery.data.local.mediastore

import android.content.ContentResolver
import android.content.ContentUris
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.smartgallery.domain.model.MediaItem
import com.smartgallery.domain.model.MediaMetadata
import com.smartgallery.domain.model.MediaType
import com.smartgallery.domain.repository.Album
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Data source for accessing media files via Android MediaStore API.
 */
@Singleton
class MediaStoreDataSource @Inject constructor(
    private val contentResolver: ContentResolver,
) {
    companion object {
        private const val TAG = "MediaStoreDataSource"

        // Base projection for images
        private val IMAGE_PROJECTION_BASE = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_MODIFIED,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.BUCKET_ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
        )

        // Full projection with GPS for API 29+ (GPS columns available)
        @Suppress("DEPRECATION")
        private val IMAGE_PROJECTION_WITH_GPS = IMAGE_PROJECTION_BASE + arrayOf(
            MediaStore.Images.Media.LATITUDE,
            MediaStore.Images.Media.LONGITUDE,
        )

        private val IMAGE_PROJECTION: Array<String>
            get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                IMAGE_PROJECTION_WITH_GPS
            } else {
                IMAGE_PROJECTION_BASE
            }

        private val VIDEO_PROJECTION = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DATE_TAKEN,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
        )

        private const val SORT_ORDER_DESC = "${MediaStore.MediaColumns.DATE_ADDED} DESC"
    }

    /**
     * Query all media items with pagination support.
     */
    suspend fun queryMediaItems(
        mediaType: MediaType,
        bucketId: Long? = null,
        limit: Int = 100,
        offset: Int = 0,
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<MediaItem>()

        when (mediaType) {
            MediaType.ALL -> {
                // Fetch ALL images and videos, then sort and paginate
                val allImages = queryImages(bucketId, limit = Int.MAX_VALUE, offset = 0)
                val allVideos = queryVideos(bucketId, limit = Int.MAX_VALUE, offset = 0)
                val combined = (allImages + allVideos).sortedByDescending { it.dateAdded }
                
                // Apply pagination manually
                items.addAll(combined.drop(offset).take(limit))
            }
            MediaType.IMAGE -> items.addAll(queryImages(bucketId, limit, offset))
            MediaType.VIDEO -> items.addAll(queryVideos(bucketId, limit, offset))
        }

        items
    }

    /**
     * Query images from MediaStore.
     */
    @Suppress("DEPRECATION")
    private fun queryImages(
        bucketId: Long? = null,
        limit: Int = 100,
        offset: Int = 0,
    ): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

        val selection = bucketId?.let { "${MediaStore.Images.Media.BUCKET_ID} = ?" }
        val selectionArgs = bucketId?.let { arrayOf(it.toString()) }

        val sortOrder = SORT_ORDER_DESC

        contentResolver.query(
            uri,
            IMAGE_PROJECTION,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val displayNameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val mimeTypeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
            val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val dateTakenColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val dateModifiedColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)
            val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val widthColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val heightColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
            val bucketIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)
            val bucketNameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            
            // GPS columns - only available on API 29+
            val latitudeColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Images.Media.LATITUDE)
            } else -1
            val longitudeColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Images.Media.LONGITUDE)
            } else -1

            // Skip to offset position
            var currentPosition = 0
            var itemsCollected = 0
            
            while (cursor.moveToNext() && itemsCollected < limit) {
                // Skip items before offset
                if (currentPosition < offset) {
                    currentPosition++
                    continue
                }
                
                val id = cursor.getLong(idColumn)
                val contentUri = ContentUris.withAppendedId(uri, id)

                // Try to get GPS from MediaStore (API 29+)
                var latitude: Double? = null
                var longitude: Double? = null
                
                if (latitudeColumn >= 0 && longitudeColumn >= 0) {
                    val lat = cursor.getDouble(latitudeColumn)
                    val lng = cursor.getDouble(longitudeColumn)
                    // Only use if valid (non-zero)
                    if (lat != 0.0 || lng != 0.0) {
                        latitude = lat
                        longitude = lng
                    }
                }

                items.add(
                    MediaItem(
                        id = id,
                        uri = contentUri,
                        displayName = cursor.getString(displayNameColumn) ?: "Unknown",
                        mimeType = cursor.getString(mimeTypeColumn) ?: "image/*",
                        dateAdded = cursor.getLong(dateAddedColumn).toLocalDateTime(),
                        dateTaken = cursor.getLong(dateTakenColumn).takeIf { it > 0 }?.toLocalDateTimeMillis(),
                        dateModified = cursor.getLong(dateModifiedColumn).toLocalDateTime(),
                        size = cursor.getLong(sizeColumn),
                        width = cursor.getInt(widthColumn),
                        height = cursor.getInt(heightColumn),
                        bucketId = cursor.getLong(bucketIdColumn),
                        bucketDisplayName = cursor.getString(bucketNameColumn),
                        latitude = latitude,
                        longitude = longitude,
                    )
                )
                
                currentPosition++
                itemsCollected++
            }
        }

        return items
    }

    /**
     * Query videos from MediaStore.
     */
    private fun queryVideos(
        bucketId: Long? = null,
        limit: Int = 100,
        offset: Int = 0,
    ): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI

        val selection = bucketId?.let { "${MediaStore.Video.Media.BUCKET_ID} = ?" }
        val selectionArgs = bucketId?.let { arrayOf(it.toString()) }

        val sortOrder = SORT_ORDER_DESC

        contentResolver.query(
            uri,
            VIDEO_PROJECTION,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val displayNameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val mimeTypeColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
            val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val dateTakenColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_TAKEN)
            val dateModifiedColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
            val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val widthColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val heightColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val bucketIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
            val bucketNameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

            // Skip to offset position
            var currentPosition = 0
            var itemsCollected = 0
            
            while (cursor.moveToNext() && itemsCollected < limit) {
                // Skip items before offset
                if (currentPosition < offset) {
                    currentPosition++
                    continue
                }
                
                val id = cursor.getLong(idColumn)
                val contentUri = ContentUris.withAppendedId(uri, id)

                items.add(
                    MediaItem(
                        id = id,
                        uri = contentUri,
                        displayName = cursor.getString(displayNameColumn) ?: "Unknown",
                        mimeType = cursor.getString(mimeTypeColumn) ?: "video/*",
                        dateAdded = cursor.getLong(dateAddedColumn).toLocalDateTime(),
                        dateTaken = cursor.getLong(dateTakenColumn).takeIf { it > 0 }?.toLocalDateTimeMillis(),
                        dateModified = cursor.getLong(dateModifiedColumn).toLocalDateTime(),
                        size = cursor.getLong(sizeColumn),
                        width = cursor.getInt(widthColumn),
                        height = cursor.getInt(heightColumn),
                        duration = cursor.getLong(durationColumn),
                        bucketId = cursor.getLong(bucketIdColumn),
                        bucketDisplayName = cursor.getString(bucketNameColumn),
                    )
                )
                
                currentPosition++
                itemsCollected++
            }
        }

        return items
    }

    /**
     * Get a single media item by ID.
     */
    suspend fun getMediaItemById(id: Long): MediaItem? = withContext(Dispatchers.IO) {
        // Try images first
        queryImages(limit = 1, offset = 0).find { it.id == id }
            ?: queryVideos(limit = 1, offset = 0).find { it.id == id }
    }

    /**
     * Read EXIF metadata from an image.
     */
    suspend fun readExifMetadata(mediaItem: MediaItem): MediaMetadata = withContext(Dispatchers.IO) {
        if (!mediaItem.isImage) {
            return@withContext MediaMetadata(mediaId = mediaItem.id)
        }

        try {
            contentResolver.openInputStream(mediaItem.uri)?.use { inputStream ->
                parseExifFromInputStream(inputStream, mediaItem.id)
            } ?: MediaMetadata(mediaId = mediaItem.id)
        } catch (e: Exception) {
            MediaMetadata(mediaId = mediaItem.id)
        }
    }

    private fun parseExifFromInputStream(inputStream: InputStream, mediaId: Long): MediaMetadata {
        val exif = ExifInterface(inputStream)

        // Try to get GPS coordinates using multiple methods
        val gpsCoords = extractGpsCoordinates(exif)

        return MediaMetadata(
            mediaId = mediaId,
            make = exif.getAttribute(ExifInterface.TAG_MAKE),
            model = exif.getAttribute(ExifInterface.TAG_MODEL),
            iso = exif.getAttribute(ExifInterface.TAG_ISO_SPEED_RATINGS)?.toIntOrNull()
                ?: exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)?.toIntOrNull(),
            exposureTime = formatExposureTime(exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)),
            fNumber = exif.getAttribute(ExifInterface.TAG_F_NUMBER)?.toDoubleOrNull()
                ?: exif.getAttributeDouble(ExifInterface.TAG_APERTURE_VALUE, 0.0).takeIf { it > 0 },
            focalLength = exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH)?.let { parseFocalLength(it) },
            flash = exif.getAttribute(ExifInterface.TAG_FLASH)?.let { it.toIntOrNull()?.and(1) == 1 },
            whiteBalance = exif.getAttribute(ExifInterface.TAG_WHITE_BALANCE)?.let {
                when (it.toIntOrNull()) {
                    0 -> "Auto"
                    1 -> "Manual"
                    else -> null
                }
            },
            orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL),
            latitude = gpsCoords?.first,
            longitude = gpsCoords?.second,
            altitude = exif.getAltitude(0.0).takeIf { it != 0.0 },
            dateTimeOriginal = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL),
        )
    }

    /**
     * Extract GPS coordinates from EXIF using multiple methods.
     * Returns pair of (latitude, longitude) or null if not available.
     */
    private fun extractGpsCoordinates(exif: ExifInterface): Pair<Double, Double>? {
        // Method 1: Use built-in latLong property (most reliable)
        exif.latLong?.let { latLong ->
            if (isValidGps(latLong[0], latLong[1])) {
                Log.d(TAG, "GPS from latLong: ${latLong[0]}, ${latLong[1]}")
                return Pair(latLong[0], latLong[1])
            }
        }

        // Method 2: Parse raw GPS tags manually
        val latValue = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE)
        val latRef = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE_REF)
        val lngValue = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE)
        val lngRef = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF)

        if (latValue != null && latRef != null && lngValue != null && lngRef != null) {
            val lat = parseGpsCoordinate(latValue, latRef)
            val lng = parseGpsCoordinate(lngValue, lngRef)
            
            if (lat != null && lng != null && isValidGps(lat, lng)) {
                Log.d(TAG, "GPS from manual parse: $lat, $lng")
                return Pair(lat, lng)
            }
        }

        return null
    }

    /**
     * Parse GPS coordinate from EXIF format (e.g., "37/1,46/1,29/1" with ref "N" or "S")
     */
    private fun parseGpsCoordinate(value: String, ref: String): Double? {
        if (value.isBlank() || ref.isBlank()) return null

        try {
            // GPS format: "degrees/denom,minutes/denom,seconds/denom"
            val parts = value.split(",")
            if (parts.size != 3) return null

            val degrees = parseRational(parts[0].trim()) ?: return null
            val minutes = parseRational(parts[1].trim()) ?: return null
            val seconds = parseRational(parts[2].trim()) ?: return null

            // Check for invalid zeros (0/1,0/1,0/1 indicates no GPS data)
            if (degrees == 0.0 && minutes == 0.0 && seconds == 0.0) {
                return null
            }

            var coordinate = degrees + minutes / 60.0 + seconds / 3600.0

            // Apply direction reference
            if (ref.equals("S", ignoreCase = true) || ref.equals("W", ignoreCase = true)) {
                coordinate = -coordinate
            }

            return coordinate
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse GPS coordinate: $value, $ref", e)
            return null
        }
    }

    /**
     * Parse a rational number in format "numerator/denominator"
     */
    private fun parseRational(rational: String): Double? {
        return try {
            if (rational.contains("/")) {
                val parts = rational.split("/")
                if (parts.size == 2) {
                    val numerator = parts[0].toDoubleOrNull() ?: return null
                    val denominator = parts[1].toDoubleOrNull() ?: return null
                    if (denominator == 0.0) return null
                    numerator / denominator
                } else null
            } else {
                rational.toDoubleOrNull()
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Check if GPS coordinates are valid (within reasonable bounds)
     */
    private fun isValidGps(lat: Double, lng: Double): Boolean {
        // Valid latitude: -90 to 90
        // Valid longitude: -180 to 180
        // Exclude 0,0 as it's often a placeholder for "no GPS"
        return lat in -90.0..90.0 && 
               lng in -180.0..180.0 && 
               !(lat == 0.0 && lng == 0.0)
    }

    private fun formatExposureTime(exposureTime: String?): String? {
        if (exposureTime == null) return null
        val value = exposureTime.toDoubleOrNull() ?: return exposureTime
        return if (value < 1) {
            "1/${(1 / value).toInt()}s"
        } else {
            "${value}s"
        }
    }

    private fun parseFocalLength(focalLength: String): Double? {
        // Focal length is usually in format "35/1" or "4.25"
        return if (focalLength.contains("/")) {
            val parts = focalLength.split("/")
            if (parts.size == 2) {
                val numerator = parts[0].toDoubleOrNull()
                val denominator = parts[1].toDoubleOrNull()
                if (numerator != null && denominator != null && denominator != 0.0) {
                    numerator / denominator
                } else null
            } else null
        } else {
            focalLength.toDoubleOrNull()
        }
    }

    /**
     * Get all albums (buckets).
     */
    fun getAlbums(): Flow<List<Album>> = flow {
        val albums = mutableMapOf<Long, Album>()

        // Query image albums
        val imageUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val albumProjection = arrayOf(
            MediaStore.Images.Media.BUCKET_ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media._ID,
        )

        contentResolver.query(
            imageUri,
            albumProjection,
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val bucketIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)
            val bucketNameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)

            while (cursor.moveToNext()) {
                val bucketId = cursor.getLong(bucketIdColumn)
                val bucketName = cursor.getString(bucketNameColumn) ?: "Unknown"

                if (!albums.containsKey(bucketId)) {
                    val mediaId = cursor.getLong(idColumn)
                    val coverUri = ContentUris.withAppendedId(imageUri, mediaId).toString()

                    albums[bucketId] = Album(
                        id = bucketId,
                        name = bucketName,
                        coverUri = coverUri,
                        itemCount = 1
                    )
                } else {
                    val existing = albums[bucketId]!!
                    albums[bucketId] = existing.copy(itemCount = existing.itemCount + 1)
                }
            }
        }

        // Query video albums and merge
        val videoUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        contentResolver.query(
            videoUri,
            arrayOf(
                MediaStore.Video.Media.BUCKET_ID,
                MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Video.Media._ID,
            ),
            null,
            null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val bucketIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
            val bucketNameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

            while (cursor.moveToNext()) {
                val bucketId = cursor.getLong(bucketIdColumn)
                val bucketName = cursor.getString(bucketNameColumn) ?: "Unknown"

                if (albums.containsKey(bucketId)) {
                    val existing = albums[bucketId]!!
                    albums[bucketId] = existing.copy(itemCount = existing.itemCount + 1)
                } else {
                    val mediaId = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID))
                    val coverUri = ContentUris.withAppendedId(videoUri, mediaId).toString()

                    albums[bucketId] = Album(
                        id = bucketId,
                        name = bucketName,
                        coverUri = coverUri,
                        itemCount = 1
                    )
                }
            }
        }

        emit(albums.values.sortedByDescending { it.itemCount })
    }.flowOn(Dispatchers.IO)

    /**
     * Get total count of media items.
     */
    suspend fun getMediaCount(mediaType: MediaType): Int = withContext(Dispatchers.IO) {
        var count = 0

        if (mediaType == MediaType.ALL || mediaType == MediaType.IMAGE) {
            contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Images.Media._ID),
                null,
                null,
                null
            )?.use { cursor ->
                count += cursor.count
            }
        }

        if (mediaType == MediaType.ALL || mediaType == MediaType.VIDEO) {
            contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Video.Media._ID),
                null,
                null,
                null
            )?.use { cursor ->
                count += cursor.count
            }
        }

        count
    }

    private fun Long.toLocalDateTime(): LocalDateTime {
        return LocalDateTime.ofInstant(
            Instant.ofEpochSecond(this),
            ZoneId.systemDefault()
        )
    }

    private fun Long.toLocalDateTimeMillis(): LocalDateTime {
        return LocalDateTime.ofInstant(
            Instant.ofEpochMilli(this),
            ZoneId.systemDefault()
        )
    }
}

