package com.cleanswipe.app.domain.model

enum class BucketType {
    SCREENSHOTS,
    ALL_PHOTOS,
    MONTH
}

data class PhotoBucket(
    val key: String,
    val title: String,
    val subtitle: String?,
    val type: BucketType,
    val totalCount: Int,
    val reviewedCount: Int,
    val unreviewedCount: Int,
    val totalBytes: Long,
    val coverUri: String?
) {
    val progress: Float
        get() = if (totalCount == 0) 1f else reviewedCount.toFloat() / totalCount.toFloat()

    companion object {
        const val KEY_SCREENSHOTS = "SCREENSHOTS"
        const val KEY_ALL_PHOTOS = "ALL_PHOTOS"
    }
}
