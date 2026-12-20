package com.cleanswipe.app.ui.home

import com.cleanswipe.app.domain.model.UserPreferences
import com.cleanswipe.app.domain.repository.DefaultPhotoRepository
import com.cleanswipe.app.testutil.FakePhotoDataSource
import com.cleanswipe.app.testutil.FakeReviewedPhotoDao
import com.cleanswipe.app.testutil.FakeUserPreferencesStore
import com.cleanswipe.app.testutil.samplePhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadBucketsAndStats_succeeds() = runTest {
        val dataSource = FakePhotoDataSource(
            photos = listOf(samplePhoto(1, isScreenshot = true), samplePhoto(2))
        )
        val repo = DefaultPhotoRepository(dataSource, FakeReviewedPhotoDao())
        val prefs = FakeUserPreferencesStore(
            UserPreferences(totalBytesFreed = 5_000_000L, totalPhotosTrashed = 12)
        )

        val vm = HomeViewModel(repo, prefs)
        val collectJob = backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals(3, state.buckets.size) // Screenshots, All Photos, 2026-12
        assertEquals(5_000_000L, state.totalBytesFreed)
        assertEquals(12, state.totalPhotosTrashed)

        collectJob.cancel()
    }

    @Test
    fun loadError_setsErrorMessageGracefully() = runTest {
        val dataSource = FakePhotoDataSource(shouldThrow = true)
        val repo = DefaultPhotoRepository(dataSource, FakeReviewedPhotoDao())
        val prefs = FakeUserPreferencesStore()

        val vm = HomeViewModel(repo, prefs)
        val collectJob = backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.buckets.isEmpty())
        assertNotNull(state.errorMessage)

        collectJob.cancel()
    }
}
