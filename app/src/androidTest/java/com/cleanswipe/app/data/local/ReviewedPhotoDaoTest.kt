package com.cleanswipe.app.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReviewedPhotoDaoTest {

    private lateinit var db: CleanSwipeDatabase
    private lateinit var dao: ReviewedPhotoDao

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            CleanSwipeDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.reviewedPhotoDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun insertQueryUnmarkAndClear_workCorrectly() = runTest {
        dao.markKept(ReviewedPhotoEntity(10L, 1000L, "2026-12"))
        dao.markKept(ReviewedPhotoEntity(20L, 2000L, "2026-11"))

        assertEquals(setOf(10L, 20L), dao.observeReviewedIds().first().toSet())

        dao.unmarkKept(10L)
        assertEquals(listOf(20L), dao.getReviewedIds())

        dao.markKept(ReviewedPhotoEntity(30L, 3000L, "2026-12"))
        dao.clearBucket("2026-12")
        assertEquals(listOf(20L), dao.getReviewedIds())

        dao.clearAll()
        assertTrue(dao.getReviewedIds().isEmpty())
    }
}
