package com.wachy.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wachy.data.model.SystemMessage
import com.wachy.data.repository.MockSystemMessageRepository
import com.wachy.data.repository.SystemMessageRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SystemMessageUiState(
    val messages: List<SystemMessage> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val selectedMessage: SystemMessage? = null
) {
    val unreadCount: Int
        get() = messages.count { !it.isRead && !it.isExpired }
}

class SystemMessageViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SystemMessageRepository = MockSystemMessageRepository(application)

    val uiState: StateFlow<SystemMessageUiState> = repository.getSystemMessages()
        .map { list ->
            SystemMessageUiState(
                messages = list.filter { !it.isExpired },
                isLoading = false,
                errorMessage = null
            )
        }
        .catch { e ->
            emit(SystemMessageUiState(isLoading = false, errorMessage = e.localizedMessage ?: "Failed to load system messages"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SystemMessageUiState(isLoading = true)
        )

    fun markAsRead(messageId: String) {
        viewModelScope.launch {
            repository.markAsRead(messageId)
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            repository.markAllAsRead()
        }
    }

    fun selectMessage(message: SystemMessage?) {
        viewModelScope.launch {
            if (message != null && !message.isRead) {
                markAsRead(message.id)
            }
            // Update uiState with selected message if needed or hold locally
        }
    }

    fun refresh() {
        viewModelScope.launch {
            repository.refreshMessages()
        }
    }
}
