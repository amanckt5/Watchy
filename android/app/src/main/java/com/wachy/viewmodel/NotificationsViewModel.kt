package com.wachy.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wachy.data.model.AppealStatus
import com.wachy.data.model.ModerationActionRecord
import com.wachy.data.model.ModerationAppeal
import com.wachy.data.model.NotificationCategory
import com.wachy.data.model.WachyNotification
import com.wachy.data.repository.ModerationRepository
import com.wachy.data.repository.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotificationsUiState(
    val notifications: List<WachyNotification> = emptyList(),
    val moderationActions: Map<String, ModerationActionRecord> = emptyMap(),
    val latestAppeals: Map<String, ModerationAppeal> = emptyMap(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,
    val isSubmittingAppeal: Boolean = false,
    val appealError: String? = null,
    val appealSubmittedConfirmation: String? = null
) {
    fun countUnread(category: NotificationCategory?): Int {
        return notifications.count { !it.isRead && (category == null || it.category == category) }
    }

    fun filtered(category: NotificationCategory?): List<WachyNotification> {
        return if (category == null) notifications else notifications.filter { it.category == category }
    }
}

class NotificationsViewModel(
    private val notificationRepository: NotificationRepository,
    private val moderationRepository: ModerationRepository
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    private val _isSubmittingAppeal = MutableStateFlow(false)
    private val _appealError = MutableStateFlow<String?>(null)
    private val _appealConfirmation = MutableStateFlow<String?>(null)

    val uiState: StateFlow<NotificationsUiState> = combine(
        notificationRepository.getNotifications(),
        moderationRepository.getModerationActions(),
        moderationRepository.getAppeals(),
        _feedbackMessage,
        combine(_isSubmittingAppeal, _appealError, _appealConfirmation) { s, e, c -> Triple(s, e, c) }
    ) { notifications, actions, appeals, feedback, appealMeta ->
        val latestMap = appeals
            .groupBy { it.moderationActionId }
            .mapValues { (_, list) -> list.maxBy { it.submittedAtMs } }
        NotificationsUiState(
            notifications = notifications,
            moderationActions = actions.associateBy { it.id },
            latestAppeals = latestMap,
            isLoading = false,
            errorMessage = null,
            feedbackMessage = feedback,
            isSubmittingAppeal = appealMeta.first,
            appealError = appealMeta.second,
            appealSubmittedConfirmation = appealMeta.third
        )
    }.catch { err ->
        emit(
            NotificationsUiState(
                isLoading = false,
                errorMessage = err.localizedMessage ?: "Failed to load notifications."
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NotificationsUiState(isLoading = true)
    )

    val isBackendConnected: Boolean
        get() = notificationRepository.isBackendConnected

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            notificationRepository.markAsRead(notificationId)
        }
    }

    fun markAllAsRead(category: NotificationCategory?) {
        viewModelScope.launch {
            notificationRepository.markAllAsRead(category)
            _feedbackMessage.value = if (category == null) {
                "All notifications marked as read."
            } else {
                "All ${category.displayName} notifications marked as read."
            }
        }
    }

    fun deleteSecurityNotification(notificationId: String) {
        viewModelScope.launch {
            val result = notificationRepository.deleteSecurityNotificationFromFeed(notificationId)
            result.onSuccess {
                _feedbackMessage.value = "Removed from your feed. Protected security audit records remain intact."
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Unable to delete notification."
            }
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

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun refresh() {
        viewModelScope.launch {
            notificationRepository.refresh()
        }
    }
}
