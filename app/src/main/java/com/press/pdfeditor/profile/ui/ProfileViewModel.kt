package com.press.pdfeditor.profile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.press.pdfeditor.profile.domain.model.Profile
import com.press.pdfeditor.profile.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val items: List<Profile> = emptyList(),
    val isRefreshing: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: ProfileRepository,
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ProfileUiState> = combine(
        repository.observeAll(),
        isRefreshing,
        error,
    ) { items, refreshing, err ->
        ProfileUiState(items = items, isRefreshing = refreshing, error = err)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState(isRefreshing = true),
    )

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            isRefreshing.value = true
            repository.refresh().onFailure { e -> error.value = e.message ?: "Something went wrong" }
            isRefreshing.value = false
        }
    }

    fun create(item: Profile) = run { repository.create(item) }

    fun update(item: Profile) = run { repository.update(item) }

    fun delete(id: Long) = run { repository.delete(id) }

    fun errorShown() {
        error.update { null }
    }

    private fun run(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            block().onFailure { e -> error.value = e.message ?: "Something went wrong" }
        }
    }
}
