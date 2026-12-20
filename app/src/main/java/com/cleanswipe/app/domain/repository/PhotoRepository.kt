package com.cleanswipe.app.domain.repository

import com.cleanswipe.app.data.local.ReviewedPhotoDao
import com.cleanswipe.app.data.local.ReviewedPhotoEntity
import com.cleanswipe.app.data.mediastore.PhotoDataSource
import com.cleanswipe.app.domain.model.BucketClassifier
import com.cleanswipe.app.domain.model.BucketType
import com.cleanswipe.app.domain.model.PhotoBucket
import com.cleanswipe.app.domain.model.PhotoItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface PhotoRepository {
    suspend fun loadAllPhotos(): List<PhotoItem>
    fun observeReviewedIds(): Flow<Set<Long>>
    suspend fun getReviewedIds(): Set<Long>
    suspend fun markKept(photo: PhotoItem, bucketKey: String)
    suspend fun unmarkKept(photoId: Long)
    suspend fun clearBucketHistory(bucketKey: String)
    suspend fun clearAllHistory()
    fun buildBuckets(photos: List<PhotoItem>, reviewedIds: Set<Long>): List<PhotoBucket>
    fun filterUnreviewedForBucket(
        photos: List<PhotoItem>,
        bucketKey: String,
        reviewedIds: Set<Long>
    ): List<PhotoItem>
}

class DefaultPhotoRepository(
    private val photoDataSource: PhotoDataSource,
    private val reviewedPhotoDao: ReviewedPhotoDao,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) : PhotoRepository {

    override suspend fun loadAllPhotos(): List<PhotoItem> = photoDataSource.loadAllPhotos()

    override fun observeReviewedIds(): Flow<Set<Long>> =
        reviewedPhotoDao.observeReviewedIds().map { it.toSet() }

    override suspend fun getReviewedIds(): Set<Long> =
        reviewedPhotoDao.getReviewedIds().toSet()

    override suspend fun markKept(photo: PhotoItem, bucketKey: String) {
        reviewedPhotoDao.markKept(
            ReviewedPhotoEntity(
                mediaStoreId = photo.id,
                reviewedAtEpochMs = clockMs(),
                bucketKey = bucketKey
            )
        )
    }

    override suspend fun unmarkKept(photoId: Long) {
        reviewedPhotoDao.unmarkKept(photoId)
    }

    override suspend fun clearBucketHistory(bucketKey: String) {
        reviewedPhotoDao.clearBucket(bucketKey)
    }

    override suspend fun clearAllHistory() {
        reviewedPhotoDao.clearAll()
    }

    override fun buildBuckets(photos: List<PhotoItem>, reviewedIds: Set<Long>): List<PhotoBucket> {
        if (photos.isEmpty()) return emptyList()

        val result = mutableListOf<PhotoBucket>()

        val screenshots = photos.filter { it.isScreenshot }
        if (screenshots.isNotEmpty()) {
            val reviewedCount = screenshots.count { it.id in reviewedIds }
            result.add(
                PhotoBucket(
                    key = PhotoBucket.KEY_SCREENSHOTS,
                    title = "Screenshots",
                    subtitle = "Quick clutter cleanup",
                    type = BucketType.SCREENSHOTS,
                    totalCount = screenshots.size,
                    reviewedCount = reviewedCount,
                    unreviewedCount = screenshots.size - reviewedCount,
                    totalBytes = screenshots.sumOf { it.sizeBytes },
                    coverUri = screenshots.firstOrNull { it.id !in reviewedIds }?.contentUri
                        ?: screenshots.first().contentUri
                )
            )
        }

        val allReviewed = photos.count { it.id in reviewedIds }
        result.add(
            PhotoBucket(
                key = PhotoBucket.KEY_ALL_PHOTOS,
                title = "All Photos",
                subtitle = "Entire gallery, newest first",
                type = BucketType.ALL_PHOTOS,
                totalCount = photos.size,
                reviewedCount = allReviewed,
                unreviewedCount = photos.size - allReviewed,
                totalBytes = photos.sumOf { it.sizeBytes },
                coverUri = photos.firstOrNull { it.id !in reviewedIds }?.contentUri
                    ?: photos.first().contentUri
            )
        )

        val byMonth = photos.groupBy { it.yearMonth }
            .entries
            .sortedByDescending { it.key }

        for ((yearMonth, monthPhotos) in byMonth) {
            val reviewedCount = monthPhotos.count { it.id in reviewedIds }
            result.add(
                PhotoBucket(
                    key = yearMonth.toString(),
                    title = BucketClassifier.formatMonthTitle(yearMonth),
                    subtitle = null,
                    type = BucketType.MONTH,
                    totalCount = monthPhotos.size,
                    reviewedCount = reviewedCount,
                    unreviewedCount = monthPhotos.size - reviewedCount,
                    totalBytes = monthPhotos.sumOf { it.sizeBytes },
                    coverUri = monthPhotos.firstOrNull { it.id !in reviewedIds }?.contentUri
                        ?: monthPhotos.first().contentUri
                )
            )
        }

        return result
    }

    override fun filterUnreviewedForBucket(
        photos: List<PhotoItem>,
        bucketKey: String,
        reviewedIds: Set<Long>
    ): List<PhotoItem> {
        val bucketPhotos = when (bucketKey) {
            PhotoBucket.KEY_SCREENSHOTS -> photos.filter { it.isScreenshot }
            PhotoBucket.KEY_ALL_PHOTOS -> photos
            else -> photos.filter { it.yearMonth.toString() == bucketKey }
        }
        return bucketPhotos.filter { it.id !in reviewedIds }
    }
}
