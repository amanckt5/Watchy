package com.wachy.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wachy.data.model.User
import com.wachy.data.repository.WachyRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WachyAppViewModel(
    private val repository: WachyRepository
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
