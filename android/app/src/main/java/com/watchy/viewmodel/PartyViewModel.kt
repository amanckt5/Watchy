package com.watchy.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.watchy.data.model.MediaItem
import com.watchy.data.model.Message
import com.watchy.data.model.Party
import com.watchy.data.repository.WatchyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PartyUiState(
    val activeParty: Party? = null,
    val recentParties: List<Party> = emptyList(),
    val messages: List<Message> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class PartyViewModel(
    private val repository: WatchyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PartyUiState())
    val uiState: StateFlow<PartyUiState> = _uiState.asStateFlow()

    val activeParty: StateFlow<Party?> = repository.getActiveParty()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val recentParties: StateFlow<List<Party>> = repository.getRecentParties()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun createParty(title: String, isPrivate: Boolean, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                val party = repository.createParty(title, isPrivate)
                _uiState.value = _uiState.value.copy(isLoading = false, activeParty = party)
                onComplete(party.id)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = e.message)
            }
        }
    }

    fun joinParty(code: String, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = repository.joinParty(code)
            result.onSuccess { party ->
                _uiState.value = _uiState.value.copy(isLoading = false, activeParty = party)
                onComplete(party.id)
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = e.message)
            }
        }
    }

    fun leaveParty() {
        viewModelScope.launch {
            repository.leaveParty()
            _uiState.value = _uiState.value.copy(activeParty = null)
        }
    }

    fun sendMessage(content: String) {
        viewModelScope.launch {
            if (content.isNotBlank()) {
                repository.sendMessage(content)
            }
        }
    }

    fun updateMedia(mediaItem: MediaItem) {
        viewModelScope.launch {
            repository.updateMedia(mediaItem)
        }
    }
}
