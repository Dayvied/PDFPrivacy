package com.press.pdfeditor.user.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.press.pdfeditor.user.domain.model.User
import com.press.pdfeditor.user.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UserUiState(
    val items: List<User> = emptyList(),
    val isRefreshing: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class UserViewModel @Inject constructor(
    private val repository: UserRepository,
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<UserUiState> = combine(
        repository.observeAll(),
        isRefreshing,
        error,
    ) { items, refreshing, err ->
        UserUiState(items = items, isRefreshing = refreshing, error = err)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserUiState(isRefreshing = true),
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

    fun create(item: User) = run { repository.create(item) }

    fun update(item: User) = run { repository.update(item) }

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
