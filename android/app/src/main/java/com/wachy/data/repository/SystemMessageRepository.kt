package com.wachy.data.repository

import android.content.Context
import com.wachy.data.model.SystemMessage
import com.wachy.data.model.SystemMessageCategory
import com.wachy.data.model.SystemMessagePriority
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface SystemMessageRepository {
    fun getSystemMessages(): Flow<List<SystemMessage>>
    suspend fun markAsRead(messageId: String)
    suspend fun markAllAsRead()
    suspend fun refreshMessages(): Result<List<SystemMessage>>
}

class MockSystemMessageRepository(private val context: Context? = null) : SystemMessageRepository {

    private val prefs = context?.getSharedPreferences("wachy_system_messages_prefs", Context.MODE_PRIVATE)

    private val initialMessages = listOf(
        SystemMessage(
            id = "sys_msg_001",
            title = "Welcome to Wachy System Center",
            body = "Wachy official communications and maintenance announcements will be published here directly from the Wachy administration team.",
            timestampMs = System.currentTimeMillis() - 3600_000 * 2,
            category = SystemMessageCategory.INFO,
            priority = SystemMessagePriority.NORMAL,
            isRead = readState("sys_msg_001")
        ),
        SystemMessage(
            id = "sys_msg_002",
            title = "Scheduled Server Maintenance Notice",
            body = "Wachy watch party infrastructure will undergo routine performance optimization and database maintenance. Brief connection hiccups may occur.",
            timestampMs = System.currentTimeMillis() - 3600_000 * 24,
            category = SystemMessageCategory.MAINTENANCE,
            priority = SystemMessagePriority.HIGH,
            isRead = readState("sys_msg_002")
        ),
        SystemMessage(
            id = "sys_msg_003",
            title = "Wachy v1.0 Android Release & Performance Update",
            body = "We have upgraded our synchronization engine, optimized memory footprint for long watch party sessions, and introduced native Per-App Language preferences.",
            timestampMs = System.currentTimeMillis() - 3600_000 * 48,
            category = SystemMessageCategory.UPDATE,
            priority = SystemMessagePriority.NORMAL,
            isRead = readState("sys_msg_003")
        ),
        SystemMessage(
            id = "sys_msg_004",
            title = "Important Security & Connection Guidelines",
            body = "Never share your recovery credentials or private room keys with unverified users. Report suspicious activity through the recent people or support channels.",
            timestampMs = System.currentTimeMillis() - 3600_000 * 72,
            category = SystemMessageCategory.IMPORTANT,
            priority = SystemMessagePriority.HIGH,
            isRead = readState("sys_msg_004")
        )
    )

    private val _messagesFlow = MutableStateFlow(initialMessages)

    override fun getSystemMessages(): Flow<List<SystemMessage>> = _messagesFlow.asStateFlow()

    override suspend fun markAsRead(messageId: String) {
        prefs?.edit()?.putBoolean("read_$messageId", true)?.apply()
        _messagesFlow.update { list ->
            list.map { msg ->
                if (msg.id == messageId) msg.copy(isRead = true) else msg
            }
        }
    }

    override suspend fun markAllAsRead() {
        val editor = prefs?.edit()
        _messagesFlow.value.forEach { msg ->
            editor?.putBoolean("read_${msg.id}", true)
        }
        editor?.apply()

        _messagesFlow.update { list ->
            list.map { it.copy(isRead = true) }
        }
    }

    override suspend fun refreshMessages(): Result<List<SystemMessage>> {
        // Integration-ready hook for future backend fetch
        return Result.success(_messagesFlow.value)
    }

    private fun readState(id: String): Boolean {
        return prefs?.getBoolean("read_$id", false) ?: false
    }
}
