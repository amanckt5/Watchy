package com.wachy.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wachy.data.model.AppealStatus
import com.wachy.data.model.ModerationAppeal
import com.wachy.data.model.SystemMessage
import com.wachy.data.repository.ModerationRepository
import com.wachy.data.repository.SystemMessageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SystemMessageUiState(
    val messages: List<SystemMessage> = emptyList(),
    val latestAppeals: Map<String, ModerationAppeal> = emptyMap(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val selectedMessage: SystemMessage? = null,
    val isSubmittingAppeal: Boolean = false,
    val appealError: String? = null,
    val appealSubmittedConfirmation: String? = null
) {
    val unreadCount: Int
        get() = messages.count { !it.isRead && !it.isExpired }
}

class SystemMessageViewModel(
    private val repository: SystemMessageRepository,
    private val moderationRepository: ModerationRepository
) : ViewModel() {

    private val _isSubmittingAppeal = MutableStateFlow(false)
    private val _appealError = MutableStateFlow<String?>(null)
    private val _appealConfirmation = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SystemMessageUiState> = combine(
        repository.getSystemMessages(),
        moderationRepository.getAppeals(),
        _isSubmittingAppeal,
        _appealError,
        _appealConfirmation
    ) { list, appeals, submitting, appealErr, appealConfirm ->
        val latestMap = appeals
            .groupBy { it.moderationActionId }
            .mapValues { (_, items) -> items.maxBy { it.submittedAtMs } }
        SystemMessageUiState(
            messages = list.filter { !it.isExpired },
            latestAppeals = latestMap,
            isLoading = false,
            errorMessage = null,
            isSubmittingAppeal = submitting,
            appealError = appealErr,
            appealSubmittedConfirmation = appealConfirm
        )
    }
        .catch { e ->
            emit(
                SystemMessageUiState(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Failed to load system messages"
                )
            )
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

    fun submitAppeal(actionId: String, explanation: String) {
        if (_isSubmittingAppeal.value) return
        viewModelScope.launch {
            _isSubmittingAppeal.value = true
            _appealError.value = null
            _appealConfirmation.value = null

            val result = moderationRepository.submitAppeal(actionId, explanation)
            _isSubmittingAppeal.value = false

            result.onSuccess { appeal ->
                val statusLabel = if (appeal.status == AppealStatus.PENDING) "Pending Review" else appeal.status.displayName
                _appealConfirmation.value =
                    "Appeal submitted ($statusLabel). Saved locally in preview mode until Supabase connects; final decisions are made strictly by the Wachy Team."
            }.onFailure { err ->
                _appealError.value = err.message ?: "Could not submit appeal."
            }
        }
    }

    fun clearAppealState() {
        _appealError.value = null
        _appealConfirmation.value = null
    }

    fun refresh() {
        viewModelScope.launch {
            repository.refreshMessages()
        }
    }
}
