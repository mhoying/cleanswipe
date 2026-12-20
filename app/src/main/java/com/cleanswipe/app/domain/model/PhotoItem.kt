package com.cleanswipe.app.domain.model

import java.time.YearMonth

data class PhotoItem(
    val id: Long,
    val contentUri: String,
    val displayName: String,
    val dateTakenMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val relativePath: String,
    val bucketDisplayName: String,
    val isScreenshot: Boolean,
    val yearMonth: YearMonth
)
