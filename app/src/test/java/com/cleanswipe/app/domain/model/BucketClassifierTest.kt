package com.cleanswipe.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth
import java.time.ZoneOffset

class BucketClassifierTest {

    @Test
    fun isScreenshot_detectsStandardPathsAndBucketNames() {
        assertTrue(BucketClassifier.isScreenshot("Pictures/Screenshots/", "Screenshots"))
        assertTrue(BucketClassifier.isScreenshot("DCIM/Screenshots/", "Camera"))
        assertTrue(BucketClassifier.isScreenshot("Pictures/MyScreenshots/", "Other"))
        assertTrue(BucketClassifier.isScreenshot("DCIM/Other/", "screenshots"))
        assertFalse(BucketClassifier.isScreenshot("DCIM/Camera/", "Camera"))
        assertFalse(BucketClassifier.isScreenshot(null, null))
    }

    @Test
    fun resolveTimestampMs_prefersDateTakenAndFallsBackToDateAdded() {
        assertEquals(1_700_000_000_000L, BucketClassifier.resolveTimestampMs(1_700_000_000_000L, 1_600_000_000L))
        assertEquals(1_600_000_000_000L, BucketClassifier.resolveTimestampMs(0L, 1_600_000_000L))
        assertEquals(0L, BucketClassifier.resolveTimestampMs(0L, 0L))
    }

    @Test
    fun toYearMonth_convertsEpochMillisAccurately() {
        // 2026-12-15T00:00:00Z
        val dec2026Ms = 1_797_292_800_000L
        assertEquals(YearMonth.of(2026, 12), BucketClassifier.toYearMonth(dec2026Ms, ZoneOffset.UTC))
    }

    @Test
    fun formatBytes_formatsAllRanges() {
        assertEquals("0 B", BucketClassifier.formatBytes(0L))
        assertEquals("0 B", BucketClassifier.formatBytes(-50L))
        assertEquals("512 B", BucketClassifier.formatBytes(512L))
        assertEquals("1 KB", BucketClassifier.formatBytes(1024L))
        assertEquals("1.5 MB", BucketClassifier.formatBytes((1.5 * 1024 * 1024).toLong()))
        assertEquals("2.50 GB", BucketClassifier.formatBytes((2.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun chunkForTrashRequest_handlesBoundarySizes() {
        assertTrue(BucketClassifier.chunkForTrashRequest(emptyList<Int>()).isEmpty())

        val single = BucketClassifier.chunkForTrashRequest(listOf(1))
        assertEquals(1, single.size)
        assertEquals(listOf(1), single.first())

        val exact = BucketClassifier.chunkForTrashRequest((1..150).toList(), maxBatchSize = 150)
        assertEquals(1, exact.size)
        assertEquals(150, exact[0].size)

        val overByOne = BucketClassifier.chunkForTrashRequest((1..151).toList(), maxBatchSize = 150)
        assertEquals(2, overByOne.size)
        assertEquals(150, overByOne[0].size)
        assertEquals(1, overByOne[1].size)

        val large = BucketClassifier.chunkForTrashRequest((1..400).toList(), maxBatchSize = 150)
        assertEquals(listOf(150, 150, 100), large.map { it.size })
    }

    @Test(expected = IllegalArgumentException::class)
    fun chunkForTrashRequest_rejectsNonPositiveBatchSize() {
        BucketClassifier.chunkForTrashRequest(listOf(1, 2), maxBatchSize = 0)
    }
}
