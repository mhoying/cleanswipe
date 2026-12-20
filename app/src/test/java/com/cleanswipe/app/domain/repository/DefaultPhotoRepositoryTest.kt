package com.cleanswipe.app.domain.repository

import com.cleanswipe.app.domain.model.BucketType
import com.cleanswipe.app.domain.model.PhotoBucket
import com.cleanswipe.app.testutil.FakePhotoDataSource
import com.cleanswipe.app.testutil.FakeReviewedPhotoDao
import com.cleanswipe.app.testutil.samplePhoto
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class DefaultPhotoRepositoryTest {

    @Test
    fun buildBuckets_ordersScreenshotsAllPhotosAndMonthsDescending() {
        val dao = FakeReviewedPhotoDao()
        val repo = DefaultPhotoRepository(FakePhotoDataSource(), dao)

        val photos = listOf(
            samplePhoto(1, sizeBytes = 500, isScreenshot = true, yearMonth = YearMonth.of(2026, 12)),
            samplePhoto(2, sizeBytes = 1000, isScreenshot = false, yearMonth = YearMonth.of(2026, 12)),
            samplePhoto(3, sizeBytes = 2000, isScreenshot = false, yearMonth = YearMonth.of(2026, 10))
        )

        val buckets = repo.buildBuckets(photos, reviewedIds = setOf(2L))

        assertEquals(4, buckets.size)
        assertEquals(BucketType.SCREENSHOTS, buckets[0].type)
        assertEquals(1, buckets[0].totalCount)
        assertEquals(1, buckets[0].unreviewedCount)

        assertEquals(BucketType.ALL_PHOTOS, buckets[1].type)
        assertEquals(3, buckets[1].totalCount)
        assertEquals(1, buckets[1].reviewedCount)
        assertEquals(2, buckets[1].unreviewedCount)
        assertEquals(3500L, buckets[1].totalBytes)

        assertEquals("2026-12", buckets[2].key)
        assertEquals(2, buckets[2].totalCount)
        assertEquals(1, buckets[2].unreviewedCount)

        assertEquals("2026-10", buckets[3].key)
        assertEquals(1, buckets[3].totalCount)
        assertEquals(1, buckets[3].unreviewedCount)
    }

    @Test
    fun buildBuckets_omitsScreenshotsWhenNonePresent() {
        val repo = DefaultPhotoRepository(FakePhotoDataSource(), FakeReviewedPhotoDao())
        val photos = listOf(samplePhoto(1, isScreenshot = false, yearMonth = YearMonth.of(2026, 11)))

        val buckets = repo.buildBuckets(photos, reviewedIds = emptySet())
        assertEquals(2, buckets.size)
        assertTrue(buckets.none { it.type == BucketType.SCREENSHOTS })
    }

    @Test
    fun filterUnreviewedForBucket_filtersCorrectlyAndExcludesReviewed() {
        val repo = DefaultPhotoRepository(FakePhotoDataSource(), FakeReviewedPhotoDao())
        val photos = listOf(
            samplePhoto(1, isScreenshot = true, yearMonth = YearMonth.of(2026, 12)),
            samplePhoto(2, isScreenshot = true, yearMonth = YearMonth.of(2026, 12)),
            samplePhoto(3, isScreenshot = false, yearMonth = YearMonth.of(2026, 11))
        )

        val screenshots = repo.filterUnreviewedForBucket(photos, PhotoBucket.KEY_SCREENSHOTS, setOf(1L))
        assertEquals(listOf(2L), screenshots.map { it.id })

        val nov = repo.filterUnreviewedForBucket(photos, "2026-11", setOf(1L))
        assertEquals(listOf(3L), nov.map { it.id })

        val all = repo.filterUnreviewedForBucket(photos, PhotoBucket.KEY_ALL_PHOTOS, setOf(1L, 3L))
        assertEquals(listOf(2L), all.map { it.id })
    }

    @Test
    fun markAndClearHistory_updatesDaoState() = runTest {
        val dao = FakeReviewedPhotoDao()
        val repo = DefaultPhotoRepository(FakePhotoDataSource(), dao)
        val p1 = samplePhoto(1)
        val p2 = samplePhoto(2)

        repo.markKept(p1, "2026-12")
        repo.markKept(p2, "2026-11")
        assertEquals(setOf(1L, 2L), repo.getReviewedIds())

        repo.clearBucketHistory("2026-12")
        assertEquals(setOf(2L), repo.getReviewedIds())

        repo.clearAllHistory()
        assertTrue(repo.getReviewedIds().isEmpty())
    }
}
