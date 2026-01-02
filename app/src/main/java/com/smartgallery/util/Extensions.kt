package com.smartgallery.util

import android.content.Context
import android.widget.Toast
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Extension functions and utilities for the Smart Gallery app.
 */

// Date formatting extensions
fun LocalDateTime.toRelativeTimeString(): String {
    val now = LocalDateTime.now()
    val days = ChronoUnit.DAYS.between(this, now)

    return when {
        days == 0L -> "Today"
        days == 1L -> "Yesterday"
        days < 7 -> "$days days ago"
        days < 30 -> "${days / 7} weeks ago"
        days < 365 -> "${days / 30} months ago"
        else -> "${days / 365} years ago"
    }
}

fun LocalDateTime.toFormattedDate(pattern: String = "MMM d, yyyy"): String {
    return this.format(DateTimeFormatter.ofPattern(pattern))
}

fun LocalDateTime.toFormattedDateTime(pattern: String = "MMM d, yyyy • h:mm a"): String {
    return this.format(DateTimeFormatter.ofPattern(pattern))
}

// Context extensions
fun Context.showToast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, message, duration).show()
}

// File size formatting
fun Long.toFormattedFileSize(): String {
    return when {
        this >= 1_073_741_824 -> String.format("%.2f GB", this / 1_073_741_824.0)
        this >= 1_048_576 -> String.format("%.2f MB", this / 1_048_576.0)
        this >= 1024 -> String.format("%.2f KB", this / 1024.0)
        else -> "$this B"
    }
}

// Duration formatting
fun Long.toFormattedDuration(): String {
    val seconds = this / 1000
    val minutes = seconds / 60
    val hours = minutes / 60

    return when {
        hours > 0 -> String.format("%d:%02d:%02d", hours, minutes % 60, seconds % 60)
        else -> String.format("%d:%02d", minutes, seconds % 60)
    }
}

// Math extensions
fun Float.lerp(start: Float, stop: Float): Float {
    return start + this * (stop - start)
}

fun Float.clamp(min: Float, max: Float): Float {
    return this.coerceIn(min, max)
}

// String extensions
fun String.truncate(maxLength: Int, suffix: String = "..."): String {
    return if (this.length > maxLength) {
        this.take(maxLength - suffix.length) + suffix
    } else {
        this
    }
}

