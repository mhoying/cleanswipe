package com.cleanswipe.app.ui.deck

import com.cleanswipe.app.domain.model.PhotoBucket
import com.cleanswipe.app.domain.repository.DefaultPhotoRepository
import com.cleanswipe.app.testutil.FakePhotoDataSource
import com.cleanswipe.app.testutil.FakeReviewedPhotoDao
import com.cleanswipe.app.testutil.FakeUserPreferencesStore
import com.cleanswipe.app.testutil.samplePhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SwipeDeckViewModelTest {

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
    fun keepAndStageAndMultiStepUndo_maintainsExactState() = runTest {
        val p1 = samplePhoto(1, sizeBytes = 100)
        val p2 = samplePhoto(2, sizeBytes = 200)
        val p3 = samplePhoto(3, sizeBytes = 300)

        val dao = FakeReviewedPhotoDao()
        val repo = DefaultPhotoRepository(FakePhotoDataSource(listOf(p1, p2, p3)), dao)
        val prefs = FakeUserPreferencesStore()
        val vm = SwipeDeckViewModel(PhotoBucket.KEY_ALL_PHOTOS, "All Photos", repo, prefs)
        advanceUntilIdle()

        assertEquals(3, vm.uiState.value.remainingQueue.size)
        assertEquals(1L, vm.uiState.value.currentPhoto?.id)

        // Keep p1
        vm.keepCurrent()
        advanceUntilIdle()
        assertEquals(setOf(1L), repo.getReviewedIds())
        assertEquals(2L, vm.uiState.value.currentPhoto?.id)
        assertTrue(vm.uiState.value.canUndo)

        // Stage p2 for trash
        vm.stageCurrentForTrash()
        assertEquals(listOf(2L), vm.uiState.value.stagedForTrash.map { it.id })
        assertEquals(3L, vm.uiState.value.currentPhoto?.id)

        // Undo p2 (staged)
        vm.undo()
        assertTrue(vm.uiState.value.stagedForTrash.isEmpty())
        assertEquals(2L, vm.uiState.value.currentPhoto?.id)

        // Undo p1 (kept)
        vm.undo()
        advanceUntilIdle()
        assertTrue(repo.getReviewedIds().isEmpty())
        assertEquals(1L, vm.uiState.value.currentPhoto?.id)
        assertFalse(vm.uiState.value.canUndo)
    }

    @Test
    fun rescueFromTrash_marksKeptAndRemovesFromUndoStack() = runTest {
        val p1 = samplePhoto(1, sizeBytes = 100)
        val p2 = samplePhoto(2, sizeBytes = 200)

        val dao = FakeReviewedPhotoDao()
        val repo = DefaultPhotoRepository(FakePhotoDataSource(listOf(p1, p2)), dao)
        val prefs = FakeUserPreferencesStore()
        val vm = SwipeDeckViewModel(PhotoBucket.KEY_ALL_PHOTOS, "All Photos", repo, prefs)
        advanceUntilIdle()

        vm.stageCurrentForTrash() // p1 staged
        vm.stageCurrentForTrash() // p2 staged
        assertEquals(2, vm.uiState.value.stagedCount)

        vm.rescueFromTrash(p1)
        advanceUntilIdle()

        assertEquals(listOf(2L), vm.uiState.value.stagedForTrash.map { it.id })
        assertEquals(setOf(1L), repo.getReviewedIds())

        // Undo should only undo p2, not rescued p1
        vm.undo()
        assertEquals(listOf(2L), vm.uiState.value.remainingQueue.map { it.id })
        assertFalse(vm.uiState.value.canUndo)
    }

    @Test
    fun onTrashBatchConfirmed_accumulatesSummaryAndUpdatesPreferences() = runTest {
        val p1 = samplePhoto(1, sizeBytes = 1000)
        val p2 = samplePhoto(2, sizeBytes = 2500)

        val dao = FakeReviewedPhotoDao()
        val repo = DefaultPhotoRepository(FakePhotoDataSource(listOf(p1, p2)), dao)
        val prefs = FakeUserPreferencesStore()
        val vm = SwipeDeckViewModel(PhotoBucket.KEY_ALL_PHOTOS, "All Photos", repo, prefs)
        advanceUntilIdle()

        vm.stageCurrentForTrash()
        vm.stageCurrentForTrash()

        // Confirm in two separate batches to test multi-batch accumulation
        vm.onTrashBatchConfirmed(listOf(p1))
        vm.onTrashBatchConfirmed(listOf(p2))
        advanceUntilIdle()

        assertTrue(vm.uiState.value.stagedForTrash.isEmpty())
        assertFalse(vm.uiState.value.canUndo)
        assertEquals(TrashSummary(photosTrashed = 2, bytesFreed = 3500L), vm.uiState.value.lastTrashSummary)

        val savedPrefs = prefs.preferences.first()
        assertEquals(2, savedPrefs.totalPhotosTrashed)
        assertEquals(3500L, savedPrefs.totalBytesFreed)

        vm.clearTrashSummary()
        assertNull(vm.uiState.value.lastTrashSummary)
    }
}
