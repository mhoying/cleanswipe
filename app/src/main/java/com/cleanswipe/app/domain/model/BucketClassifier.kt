package com.cleanswipe.app.domain.model

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object BucketClassifier {

    const val DEFAULT_TRASH_BATCH_SIZE = 150

    fun isScreenshot(relativePath: String?, bucketDisplayName: String?): Boolean {
        val path = relativePath.orEmpty()
        val bucket = bucketDisplayName.orEmpty()
        return path.contains("screenshots", ignoreCase = true) ||
            bucket.equals("screenshots", ignoreCase = true)
    }

    fun resolveTimestampMs(dateTakenMs: Long, dateAddedSec: Long): Long {
        return when {
            dateTakenMs > 0L -> dateTakenMs
            dateAddedSec > 0L -> dateAddedSec * 1000L
            else -> 0L
        }
    }

    fun toYearMonth(
        timestampMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): YearMonth {
        val safeMs = if (timestampMs > 0L) timestampMs else 0L
        return Instant.ofEpochMilli(safeMs).atZone(zoneId).let {
            YearMonth.of(it.year, it.month)
        }
    }

    fun formatMonthTitle(yearMonth: YearMonth, locale: Locale = Locale.getDefault()): String =
        yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun <T> chunkForTrashRequest(
        items: List<T>,
        maxBatchSize: Int = DEFAULT_TRASH_BATCH_SIZE
    ): List<List<T>> {
        require(maxBatchSize > 0) { "maxBatchSize must be positive" }
        if (items.isEmpty()) return emptyList()
        return items.chunked(maxBatchSize)
    }
}
