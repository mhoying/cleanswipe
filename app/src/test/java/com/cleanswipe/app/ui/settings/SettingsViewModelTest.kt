package com.cleanswipe.app.ui.settings

import com.cleanswipe.app.domain.model.ThemeMode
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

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
    fun updatesThemeDynamicColorAndResetsHistory() = runTest {
        val dao = FakeReviewedPhotoDao()
        val repo = DefaultPhotoRepository(FakePhotoDataSource(), dao)
        val prefs = FakeUserPreferencesStore()
        repo.markKept(samplePhoto(1), "2026-12")

        val vm = SettingsViewModel(prefs, repo)
        val collectJob = backgroundScope.launch { vm.preferences.collect {} }
        advanceUntilIdle()

        vm.setThemeMode(ThemeMode.DARK)
        vm.setDynamicColorEnabled(false)
        vm.resetAllReviewedHistory()
        advanceUntilIdle()

        assertEquals(ThemeMode.DARK, vm.preferences.value.themeMode)
        assertFalse(vm.preferences.value.dynamicColorEnabled)
        assertTrue(repo.getReviewedIds().isEmpty())

        collectJob.cancel()
    }
}
