package com.smartgallery.domain.model

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A group of media items at a similar location.
 */
data class LocationGroup(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val mediaItems: List<MediaItem>,
    val geohash: String,
) {
    val itemCount: Int get() = mediaItems.size
    
    val thumbnailItems: List<MediaItem>
        get() = mediaItems.take(3)
    
    val remainingCount: Int
        get() = (mediaItems.size - 3).coerceAtLeast(0)
    
    val hasMore: Boolean
        get() = mediaItems.size > 3
    
    // Center point for the group
    val centerLatitude: Double
        get() = if (mediaItems.isEmpty()) latitude else mediaItems.mapNotNull { it.latitude }.average()
    
    val centerLongitude: Double
        get() = if (mediaItems.isEmpty()) longitude else mediaItems.mapNotNull { it.longitude }.average()
}

/**
 * Utility for location grouping operations.
 */
object LocationGrouping {
    
    // Default distance threshold in meters
    const val DEFAULT_DISTANCE_THRESHOLD = 150.0 // 150 meters
    
    // Geohash precision (higher = more precise, smaller groups)
    // Precision 6 ≈ ±0.6km, Precision 7 ≈ ±76m
    const val DEFAULT_GEOHASH_PRECISION = 6
    
    /**
     * Group media items by location using geohash.
     */
    fun groupByGeohash(
        items: List<MediaItem>,
        precision: Int = DEFAULT_GEOHASH_PRECISION,
    ): List<LocationGroup> {
        val itemsWithLocation = items.filter { it.hasLocation }
        
        return itemsWithLocation
            .groupBy { item ->
                encodeGeohash(item.latitude!!, item.longitude!!, precision)
            }
            .map { (geohash, groupItems) ->
                val centerLat = groupItems.mapNotNull { it.latitude }.average()
                val centerLng = groupItems.mapNotNull { it.longitude }.average()
                
                LocationGroup(
                    id = geohash,
                    latitude = centerLat,
                    longitude = centerLng,
                    mediaItems = groupItems.sortedByDescending { it.dateTaken ?: it.dateAdded },
                    geohash = geohash,
                )
            }
            .sortedByDescending { it.mediaItems.firstOrNull()?.dateTaken ?: it.mediaItems.firstOrNull()?.dateAdded }
    }
    
    /**
     * Group media items by distance threshold (clustering).
     */
    fun groupByDistance(
        items: List<MediaItem>,
        thresholdMeters: Double = DEFAULT_DISTANCE_THRESHOLD,
    ): List<LocationGroup> {
        val itemsWithLocation = items.filter { it.hasLocation }
            .sortedByDescending { it.dateTaken ?: it.dateAdded }
        
        if (itemsWithLocation.isEmpty()) return emptyList()
        
        val groups = mutableListOf<MutableList<MediaItem>>()
        val groupCenters = mutableListOf<Pair<Double, Double>>()
        
        for (item in itemsWithLocation) {
            val lat = item.latitude!!
            val lng = item.longitude!!
            
            // Find existing group within threshold
            var addedToGroup = false
            for (i in groups.indices) {
                val (centerLat, centerLng) = groupCenters[i]
                val distance = haversineDistance(lat, lng, centerLat, centerLng)
                
                if (distance <= thresholdMeters) {
                    groups[i].add(item)
                    // Update center (simple average)
                    val newCenterLat = groups[i].mapNotNull { it.latitude }.average()
                    val newCenterLng = groups[i].mapNotNull { it.longitude }.average()
                    groupCenters[i] = Pair(newCenterLat, newCenterLng)
                    addedToGroup = true
                    break
                }
            }
            
            // Create new group
            if (!addedToGroup) {
                groups.add(mutableListOf(item))
                groupCenters.add(Pair(lat, lng))
            }
        }
        
        return groups.mapIndexed { index, groupItems ->
            val (centerLat, centerLng) = groupCenters[index]
            val geohash = encodeGeohash(centerLat, centerLng, DEFAULT_GEOHASH_PRECISION)
            
            LocationGroup(
                id = "group_$index",
                latitude = centerLat,
                longitude = centerLng,
                mediaItems = groupItems,
                geohash = geohash,
            )
        }
    }
    
    /**
     * Filter groups within map bounds.
     */
    fun filterByBounds(
        groups: List<LocationGroup>,
        minLat: Double,
        maxLat: Double,
        minLng: Double,
        maxLng: Double,
    ): List<LocationGroup> {
        return groups.filter { group ->
            group.latitude in minLat..maxLat &&
            group.longitude in minLng..maxLng
        }
    }
    
    /**
     * Calculate haversine distance between two coordinates in meters.
     */
    fun haversineDistance(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double,
    ): Double {
        val r = 6371000.0 // Earth's radius in meters
        
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2)
        
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        
        return r * c
    }
    
    /**
     * Simple geohash encoding.
     */
    private fun encodeGeohash(latitude: Double, longitude: Double, precision: Int): String {
        val base32 = "0123456789bcdefghjkmnpqrstuvwxyz"
        
        var minLat = -90.0
        var maxLat = 90.0
        var minLon = -180.0
        var maxLon = 180.0
        
        var isEven = true
        var bit = 0
        var ch = 0
        val geohash = StringBuilder()
        
        while (geohash.length < precision) {
            if (isEven) {
                val mid = (minLon + maxLon) / 2
                if (longitude >= mid) {
                    ch = ch or (1 shl (4 - bit))
                    minLon = mid
                } else {
                    maxLon = mid
                }
            } else {
                val mid = (minLat + maxLat) / 2
                if (latitude >= mid) {
                    ch = ch or (1 shl (4 - bit))
                    minLat = mid
                } else {
                    maxLat = mid
                }
            }
            
            isEven = !isEven
            
            if (bit < 4) {
                bit++
            } else {
                geohash.append(base32[ch])
                bit = 0
                ch = 0
            }
        }
        
        return geohash.toString()
    }
}

