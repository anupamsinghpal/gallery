package com.smartgallery.presentation.gallery

import com.smartgallery.domain.model.MediaItem
import java.time.LocalDate

/**
 * Sum type used in the gallery grid — either a media thumbnail or a full-width date section header.
 */
sealed interface GalleryListItem {
    /** A media item to display as a thumbnail cell. */
    data class Media(val item: MediaItem) : GalleryListItem

    /**
     * A date section header spanning the full grid row.
     *
     * @param date  The calendar date this section represents.
     * @param label Pre-formatted label (e.g. "Today", "Yesterday", "Mon, 2 Jun 2025").
     */
    data class DateHeader(val date: LocalDate, val label: String) : GalleryListItem
}
