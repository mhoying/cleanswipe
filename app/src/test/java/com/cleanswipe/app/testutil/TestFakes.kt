package com.cleanswipe.app.testutil

import com.cleanswipe.app.data.local.ReviewedPhotoDao
import com.cleanswipe.app.data.local.ReviewedPhotoEntity
import com.cleanswipe.app.data.local.UserPreferencesStore
import com.cleanswipe.app.data.mediastore.PhotoDataSource
import com.cleanswipe.app.domain.model.PhotoItem
import com.cleanswipe.app.domain.model.ThemeMode
import com.cleanswipe.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.YearMonth

fun samplePhoto(
    id: Long,
    sizeBytes: Long = 1_000_000L,
    isScreenshot: Boolean = false,
    yearMonth: YearMonth = YearMonth.of(2026, 12)
): PhotoItem = PhotoItem(
    id = id,
    contentUri = "content://media/external/images/media/$id",
    displayName = "IMG_$id.jpg",
    dateTakenMs = 1_797_292_800_000L + id,
    sizeBytes = sizeBytes,
    width = 1080,
    height = 1920,
    relativePath = if (isScreenshot) "Pictures/Screenshots/" else "DCIM/Camera/",
    bucketDisplayName = if (isScreenshot) "Screenshots" else "Camera",
    isScreenshot = isScreenshot,
    yearMonth = yearMonth
)

class FakePhotoDataSource(
    var photos: List<PhotoItem> = emptyList(),
    var shouldThrow: Boolean = false
) : PhotoDataSource {
    override suspend fun loadAllPhotos(): List<PhotoItem> {
        if (shouldThrow) throw IllegalStateException("Simulated MediaStore error")
        return photos
    }
}

class FakeReviewedPhotoDao : ReviewedPhotoDao {
    private val entries = MutableStateFlow<Map<Long, ReviewedPhotoEntity>>(emptyMap())

    override fun observeReviewedIds(): Flow<List<Long>> = entries.map { it.keys.toList() }

    override suspend fun getReviewedIds(): List<Long> = entries.value.keys.toList()

    override suspend fun markKept(entity: ReviewedPhotoEntity) {
        entries.update { it + (entity.mediaStoreId to entity) }
    }

    override suspend fun unmarkKept(mediaStoreId: Long) {
        entries.update { it - mediaStoreId }
    }

    override suspend fun deleteByIds(ids: List<Long>) {
        entries.update { it - ids.toSet() }
    }

    override suspend fun clearBucket(bucketKey: String) {
        entries.update { map -> map.filterValues { it.bucketKey != bucketKey } }
    }

    override suspend fun clearAll() {
        entries.value = emptyMap()
    }
}

class FakeUserPreferencesStore(
    initial: UserPreferences = UserPreferences()
) : UserPreferencesStore {
    private val _prefs = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = _prefs

    override suspend fun setThemeMode(mode: ThemeMode) {
        _prefs.update { it.copy(themeMode = mode) }
    }

    override suspend fun setDynamicColorEnabled(enabled: Boolean) {
        _prefs.update { it.copy(dynamicColorEnabled = enabled) }
    }

    override suspend fun recordTrashed(photosCount: Int, bytesFreed: Long) {
        _prefs.update {
            it.copy(
                totalPhotosTrashed = it.totalPhotosTrashed + photosCount,
                totalBytesFreed = it.totalBytesFreed + bytesFreed
            )
        }
    }
}
