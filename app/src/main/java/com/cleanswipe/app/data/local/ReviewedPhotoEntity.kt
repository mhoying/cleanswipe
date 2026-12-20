package com.cleanswipe.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reviewed_photos")
data class ReviewedPhotoEntity(
    @PrimaryKey val mediaStoreId: Long,
    val reviewedAtEpochMs: Long,
    val bucketKey: String
)
