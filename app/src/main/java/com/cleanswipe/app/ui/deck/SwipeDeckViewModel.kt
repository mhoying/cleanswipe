package com.cleanswipe.app.ui.deck

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cleanswipe.app.data.local.UserPreferencesStore
import com.cleanswipe.app.domain.model.PhotoItem
import com.cleanswipe.app.domain.model.TriageAction
import com.cleanswipe.app.domain.model.TriageDecision
import com.cleanswipe.app.domain.repository.PhotoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrashSummary(
    val photosTrashed: Int,
    val bytesFreed: Long
)

data class SwipeDeckUiState(
    val bucketKey: String = "",
    val bucketTitle: String = "",
    val isLoading: Boolean = true,
    val totalInitialCount: Int = 0,
    val remainingQueue: List<PhotoItem> = emptyList(),
    val stagedForTrash: List<PhotoItem> = emptyList(),
    val undoStack: List<TriageAction> = emptyList(),
    val lastTrashSummary: TrashSummary? = null,
    val errorMessage: String? = null
) {
    val currentPhoto: PhotoItem? get() = remainingQueue.firstOrNull()
    val nextPhoto: PhotoItem? get() = remainingQueue.getOrNull(1)
    val preloadPhotos: List<PhotoItem> get() = remainingQueue.drop(1).take(2)
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val stagedCount: Int get() = stagedForTrash.size
    val stagedBytes: Long get() = stagedForTrash.sumOf { it.sizeBytes }
    val reviewedInSession: Int
        get() = (totalInitialCount - remainingQueue.size).coerceAtLeast(0)
    val progress: Float
        get() = if (totalInitialCount == 0) 1f else reviewedInSession.toFloat() / totalInitialCount.toFloat()
}

class SwipeDeckViewModel(
    private val bucketKey: String,
    private val bucketTitle: String,
    private val photoRepository: PhotoRepository,
    private val preferencesStore: UserPreferencesStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SwipeDeckUiState(
            bucketKey = bucketKey,
            bucketTitle = bucketTitle,
            isLoading = true
        )
    )
    val uiState: StateFlow<SwipeDeckUiState> = _uiState.asStateFlow()

    init {
        loadQueue()
    }

    fun loadQueue() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val allPhotos = photoRepository.loadAllPhotos()
                val reviewedIds = photoRepository.getReviewedIds()
                photoRepository.filterUnreviewedForBucket(allPhotos, bucketKey, reviewedIds)
            }.onSuccess { unreviewed ->
                val stagedIds = _uiState.value.stagedForTrash.mapTo(HashSet()) { it.id }
                val filtered = unreviewed.filterNot { it.id in stagedIds }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        totalInitialCount = filtered.size + stagedIds.size,
                        remainingQueue = filtered
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Failed to load photos"
                    )
                }
            }
        }
    }

    fun keepCurrent() {
        val current = _uiState.value.currentPhoto ?: return
        _uiState.update { state ->
            state.copy(
                remainingQueue = state.remainingQueue.drop(1),
                undoStack = state.undoStack + TriageAction(current, TriageDecision.KEEP, bucketKey)
            )
        }
        viewModelScope.launch {
            photoRepository.markKept(current, bucketKey)
        }
    }

    fun stageCurrentForTrash() {
        val current = _uiState.value.currentPhoto ?: return
        _uiState.update { state ->
            state.copy(
                remainingQueue = state.remainingQueue.drop(1),
                stagedForTrash = state.stagedForTrash + current,
                undoStack = state.undoStack + TriageAction(current, TriageDecision.STAGE_TRASH, bucketKey)
            )
        }
    }

    fun undo() {
        val lastAction = _uiState.value.undoStack.lastOrNull() ?: return
        _uiState.update { state ->
            val updatedStaged = if (lastAction.decision == TriageDecision.STAGE_TRASH) {
                state.stagedForTrash.filterNot { it.id == lastAction.photo.id }
            } else {
                state.stagedForTrash
            }
            state.copy(
                remainingQueue = listOf(lastAction.photo) + state.remainingQueue,
                stagedForTrash = updatedStaged,
                undoStack = state.undoStack.dropLast(1)
            )
        }
        if (lastAction.decision == TriageDecision.KEEP) {
            viewModelScope.launch {
                photoRepository.unmarkKept(lastAction.photo.id)
            }
        }
    }

    fun rescueFromTrash(photo: PhotoItem) {
        val wasStaged = _uiState.value.stagedForTrash.any { it.id == photo.id }
        if (!wasStaged) return
        _uiState.update { state ->
            state.copy(
                stagedForTrash = state.stagedForTrash.filterNot { it.id == photo.id },
                undoStack = state.undoStack.filterNot { it.photo.id == photo.id }
            )
        }
        viewModelScope.launch {
            photoRepository.markKept(photo, bucketKey)
        }
    }

    fun onTrashBatchConfirmed(confirmedPhotos: List<PhotoItem>) {
        if (confirmedPhotos.isEmpty()) return
        val confirmedIds = confirmedPhotos.mapTo(HashSet()) { it.id }
        val bytesFreed = confirmedPhotos.sumOf { it.sizeBytes }
        val count = confirmedPhotos.size

        _uiState.update { state ->
            val previousSummary = state.lastTrashSummary
            val combinedSummary = TrashSummary(
                photosTrashed = (previousSummary?.photosTrashed ?: 0) + count,
                bytesFreed = (previousSummary?.bytesFreed ?: 0L) + bytesFreed
            )
            state.copy(
                stagedForTrash = state.stagedForTrash.filterNot { it.id in confirmedIds },
                undoStack = state.undoStack.filterNot { it.photo.id in confirmedIds },
                lastTrashSummary = combinedSummary
            )
        }

        viewModelScope.launch {
            preferencesStore.recordTrashed(count, bytesFreed)
        }
    }

    fun clearTrashSummary() {
        _uiState.update { it.copy(lastTrashSummary = null) }
    }

    companion object {
        fun factory(
            bucketKey: String,
            bucketTitle: String,
            photoRepository: PhotoRepository,
            preferencesStore: UserPreferencesStore
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SwipeDeckViewModel(
                    bucketKey = bucketKey,
                    bucketTitle = bucketTitle,
                    photoRepository = photoRepository,
                    preferencesStore = preferencesStore
                ) as T
            }
        }
    }
}
