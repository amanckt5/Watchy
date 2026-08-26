package com.watchy.data.model

enum class MessageType {
    TEXT,
    SYSTEM,
    REACTION,
    MEDIA_CHANGE
}

data class Message(
    val id: String,
    val senderId: String,
    val senderName: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val type: MessageType = MessageType.TEXT
)
