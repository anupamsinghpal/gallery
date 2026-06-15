package com.smartgallery.domain.model

import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * A time-proximity group of media items ("Moment").
 *
 * Items within the same moment were captured within the configured gap of each other.
 */
data class TimeGroup(
    val id: String,
    val startTime: LocalDateTime,
    val endTime: LocalDateTime,
    val mediaItems: List<MediaItem>,
) {
    val itemCount: Int get() = mediaItems.size
    val durationMinutes: Long get() = ChronoUnit.MINUTES.between(startTime, endTime).coerceAtLeast(0L)
    val coverItem: MediaItem? get() = mediaItems.firstOrNull()
}

/**
 * Groups [MediaItem]s into time-proximity "Moments" by detecting gaps in capture time.
 *
 * A new moment is started whenever consecutive items (sorted by time) are separated by
 * more than [gapMinutes]. Items without [MediaItem.dateTaken] fall back to [MediaItem.dateAdded].
 */
object TimeGrouping {

    /** Default gap between moments: 1 hour. */
    const val DEFAULT_GAP_MINUTES = 60L

    /** Larger gap used for "day" grouping. */
    const val DAY_GAP_MINUTES = 1440L // 24 hours

    /**
     * Groups [items] into [TimeGroup]s using time proximity.
     *
     * @param items      Media items to group (order does not matter).
     * @param gapMinutes Maximum minutes between consecutive items to be in the same moment.
     * @return List of [TimeGroup]s ordered from newest to oldest.
     */
    fun groupByTimeProximity(
        items: List<MediaItem>,
        gapMinutes: Long = DEFAULT_GAP_MINUTES,
    ): List<TimeGroup> {
        if (items.isEmpty()) return emptyList()

        // Sort descending (newest first) for natural display order
        val sorted = items.sortedByDescending { it.dateTaken ?: it.dateAdded }

        val rawGroups = mutableListOf<MutableList<MediaItem>>()
        var current = mutableListOf(sorted.first())

        for (i in 1 until sorted.size) {
            val prevTime = sorted[i - 1].dateTaken ?: sorted[i - 1].dateAdded
            val currTime = sorted[i].dateTaken ?: sorted[i].dateAdded
            // prevTime >= currTime because list is descending
            val gap = ChronoUnit.MINUTES.between(currTime, prevTime)
            if (gap <= gapMinutes) {
                current.add(sorted[i])
            } else {
                rawGroups.add(current)
                current = mutableListOf(sorted[i])
            }
        }
        rawGroups.add(current)

        return rawGroups.mapIndexed { index, groupItems ->
            val times = groupItems.map { it.dateTaken ?: it.dateAdded }.sorted()
            TimeGroup(
                id = "tg_${times.last()}_$index",
                startTime = times.first(),
                endTime = times.last(),
                mediaItems = groupItems,
            )
        }
    }

    /**
     * Convenience overload that groups by day boundaries.
     */
    fun groupByDay(items: List<MediaItem>): List<TimeGroup> =
        groupByTimeProximity(items, DAY_GAP_MINUTES)
}
