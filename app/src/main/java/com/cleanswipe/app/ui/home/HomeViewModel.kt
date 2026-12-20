package com.cleanswipe.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cleanswipe.app.data.local.UserPreferencesStore
import com.cleanswipe.app.domain.model.PhotoBucket
import com.cleanswipe.app.domain.model.PhotoItem
import com.cleanswipe.app.domain.repository.PhotoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val buckets: List<PhotoBucket> = emptyList(),
    val totalBytesFreed: Long = 0L,
    val totalPhotosTrashed: Int = 0,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val photoRepository: PhotoRepository,
    private val preferencesStore: UserPreferencesStore
) : ViewModel() {

    private val photosFlow = MutableStateFlow<List<PhotoItem>>(emptyList())
    private val loadingFlow = MutableStateFlow(true)
    private val errorFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HomeUiState> = combine(
        photosFlow,
        photoRepository.observeReviewedIds(),
        preferencesStore.preferences,
        loadingFlow,
        errorFlow
    ) { photos, reviewedIds, prefs, isLoading, error ->
        HomeUiState(
            isLoading = isLoading,
            buckets = photoRepository.buildBuckets(photos, reviewedIds),
            totalBytesFreed = prefs.totalBytesFreed,
            totalPhotosTrashed = prefs.totalPhotosTrashed,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            loadingFlow.value = true
            errorFlow.value = null
            runCatching { photoRepository.loadAllPhotos() }
                .onSuccess { photosFlow.value = it }
                .onFailure { errorFlow.value = it.message ?: "Failed to load photos" }
            loadingFlow.value = false
        }
    }

    companion object {
        fun factory(
            photoRepository: PhotoRepository,
            preferencesStore: UserPreferencesStore
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HomeViewModel(photoRepository, preferencesStore) as T
            }
        }
    }
}
