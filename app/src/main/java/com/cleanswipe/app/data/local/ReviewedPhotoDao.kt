package com.cleanswipe.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewedPhotoDao {

    @Query("SELECT mediaStoreId FROM reviewed_photos")
    fun observeReviewedIds(): Flow<List<Long>>

    @Query("SELECT mediaStoreId FROM reviewed_photos")
    suspend fun getReviewedIds(): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markKept(entity: ReviewedPhotoEntity)

    @Query("DELETE FROM reviewed_photos WHERE mediaStoreId = :mediaStoreId")
    suspend fun unmarkKept(mediaStoreId: Long)

    @Query("DELETE FROM reviewed_photos WHERE mediaStoreId IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM reviewed_photos WHERE bucketKey = :bucketKey")
    suspend fun clearBucket(bucketKey: String)

    @Query("DELETE FROM reviewed_photos")
    suspend fun clearAll()
}
