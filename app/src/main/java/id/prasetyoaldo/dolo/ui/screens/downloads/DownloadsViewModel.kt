package id.prasetyoaldo.dolo.ui.screens.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.prasetyoaldo.dolo.data.download.DownloadCoordinator
import id.prasetyoaldo.dolo.domain.model.DownloadTask
import id.prasetyoaldo.dolo.domain.repository.DownloadTaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DownloadsViewModel(
    repository: DownloadTaskRepository,
    private val coordinator: DownloadCoordinator,
) : ViewModel() {
    val tasks: StateFlow<List<DownloadTask>> = repository.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun pause(taskId: String) {
        viewModelScope.launch { runCatching { coordinator.pause(taskId) } }
    }

    fun resume(taskId: String) {
        viewModelScope.launch { runCatching { coordinator.resume(taskId) } }
    }

    fun retry(taskId: String) {
        viewModelScope.launch { runCatching { coordinator.retry(taskId) } }
    }

    fun cancel(taskId: String) {
        viewModelScope.launch { runCatching { coordinator.cancel(taskId) } }
    }

    fun delete(taskId: String) {
        viewModelScope.launch { runCatching { coordinator.delete(taskId) } }
    }

    companion object {
        fun factory(
            repository: DownloadTaskRepository,
            coordinator: DownloadCoordinator,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { DownloadsViewModel(repository, coordinator) }
        }
    }
}
