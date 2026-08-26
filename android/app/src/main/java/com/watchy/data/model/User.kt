package com.watchy.data.model

data class User(
    val id: String,
    val username: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val isHost: Boolean = false,
    val isOnline: Boolean = true
)
