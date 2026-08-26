package com.watchy.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.watchy.data.model.User
import com.watchy.data.repository.WatchyRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WatchyAppViewModel(
    private val repository: WatchyRepository
) : ViewModel() {

    val currentUser: StateFlow<User?> = repository.getCurrentUser()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun updateProfile(displayName: String, username: String) {
        viewModelScope.launch {
            currentUser.value?.let { user ->
                repository.updateCurrentUser(
                    user.copy(displayName = displayName, username = username)
                )
            }
        }
    }
}
