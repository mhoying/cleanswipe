package com.cleanswipe.app.di

import android.content.Context
import com.cleanswipe.app.data.local.CleanSwipeDatabase
import com.cleanswipe.app.data.local.DataStoreUserPreferencesRepository
import com.cleanswipe.app.data.local.UserPreferencesStore
import com.cleanswipe.app.data.mediastore.MediaStorePhotoDataSource
import com.cleanswipe.app.domain.repository.DefaultPhotoRepository
import com.cleanswipe.app.domain.repository.PhotoRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: CleanSwipeDatabase by lazy {
        CleanSwipeDatabase.create(appContext)
    }

    val photoRepository: PhotoRepository by lazy {
        DefaultPhotoRepository(
            photoDataSource = MediaStorePhotoDataSource(appContext),
            reviewedPhotoDao = database.reviewedPhotoDao()
        )
    }

    val preferencesStore: UserPreferencesStore by lazy {
        DataStoreUserPreferencesRepository(appContext)
    }
}
