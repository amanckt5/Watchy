package com.wachy.data.repository

import android.content.Context
import com.wachy.data.model.ModerationActionRecord
import com.wachy.data.model.SystemMessage
import com.wachy.data.model.SystemMessageCategory
import com.wachy.data.model.SystemMessagePriority
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

interface SystemMessageRepository {
    fun getSystemMessages(): Flow<List<SystemMessage>>
    suspend fun markAsRead(messageId: String)
    suspend fun markAllAsRead()
    suspend fun refreshMessages(): Result<List<SystemMessage>>
}

class MockSystemMessageRepository(
    private val context: Context? = null,
    private val moderationRepository: ModerationRepository? = null
) : SystemMessageRepository {

    private val prefs = context?.getSharedPreferences("wachy_system_messages_prefs", Context.MODE_PRIVATE)
    private val _readIds = MutableStateFlow(loadInitialReadIds())

    private val baseMessages = listOf(
        SystemMessage(
            id = "sys_msg_001",
            title = "Welcome to Wachy System Center",
            body = "Wachy official communications and maintenance announcements will be published here directly from the Wachy administration team.",
            timestampMs = System.currentTimeMillis() - 3600_000 * 2,
            category = SystemMessageCategory.INFO,
            priority = SystemMessagePriority.NORMAL,
            isRead = false
        ),
        SystemMessage(
            id = "sys_msg_002",
            title = "Scheduled Server Maintenance Notice",
            body = "Wachy watch party infrastructure will undergo routine performance optimization and database maintenance. Brief connection hiccups may occur.",
            timestampMs = System.currentTimeMillis() - 3600_000 * 24,
            category = SystemMessageCategory.MAINTENANCE,
            priority = SystemMessagePriority.HIGH,
            isRead = false
        ),
        SystemMessage(
            id = "sys_msg_003",
            title = "Wachy v1.0 Android Release & Performance Update",
            body = "We have upgraded our synchronization engine, optimized memory footprint for long watch party sessions, and introduced native Per-App Language preferences.",
            timestampMs = System.currentTimeMillis() - 3600_000 * 48,
            category = SystemMessageCategory.UPDATE,
            priority = SystemMessagePriority.NORMAL,
            isRead = false
        ),
        SystemMessage(
            id = "sys_msg_004",
            title = "Important Security & Connection Guidelines",
            body = "Never share your recovery credentials or private room keys with unverified users. Report suspicious activity through the recent people or support channels.",
            timestampMs = System.currentTimeMillis() - 3600_000 * 72,
            category = SystemMessageCategory.IMPORTANT,
            priority = SystemMessagePriority.HIGH,
            isRead = false
        )
    )

    override fun getSystemMessages(): Flow<List<SystemMessage>> {
        val modFlow = moderationRepository?.getModerationActions() ?: MutableStateFlow(emptyList())
        return combine(modFlow, _readIds) { actions, readIds ->
            val modMessages = actions.map { it.toSystemMessage() }
            val merged = LinkedHashMap<String, SystemMessage>()
            for (msg in modMessages + baseMessages) {
                merged.putIfAbsent(msg.id, msg.copy(isRead = msg.isRead || msg.id in readIds))
            }
            merged.values.sortedByDescending { it.timestampMs }
        }
    }

    override suspend fun markAsRead(messageId: String) {
        prefs?.edit()?.putBoolean("read_$messageId", true)?.apply()
        _readIds.update { it + messageId }
    }

    override suspend fun markAllAsRead() {
        val editor = prefs?.edit()
        val idsToMark = baseMessages.map { it.id }.toMutableSet()
        listOf(
            "sys_mod_mod_temp_ban_01",
            "sys_mod_mod_perm_ban_01",
            "sys_mod_mod_chat_restrict_01",
            "sys_mod_mod_feature_restrict_01"
        ).forEach { idsToMark.add(it) }
        idsToMark.forEach { editor?.putBoolean("read_$it", true) }
        editor?.apply()
        _readIds.update { it + idsToMark }
    }

    override suspend fun refreshMessages(): Result<List<SystemMessage>> {
        // Integration-ready hook for future Supabase fetch
        val snapshot = baseMessages.map { it.copy(isRead = it.id in _readIds.value) }
        return Result.success(snapshot)
    }

    private fun ModerationActionRecord.toSystemMessage(): SystemMessage {
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        val startStr = sdf.format(Date(startDateMs))
        val expiryLine = if (isPermanent || expiryDateMs == null) {
            "Duration: Permanent — No automatic expiry."
        } else {
            "Duration: Temporary (expires ${sdf.format(Date(expiryDateMs))})."
        }
        val reasonLine = if (!reason.isNullOrBlank()) "\nReason: $reason" else ""
        val featureLine = if (!affectedFeature.isNullOrBlank()) "\nScope: $affectedFeature" else ""
        return SystemMessage(
            id = "sys_mod_$id",
            title = "${actionType.displayName} Notice",
            body = "Wachy Team has applied a ${actionType.displayName.lowercase()} to your account starting $startStr.\n$expiryLine$featureLine$reasonLine",
            sender = issuedBy,
            timestampMs = startDateMs,
            category = SystemMessageCategory.MODERATION,
            priority = SystemMessagePriority.CRITICAL,
            isRead = false,
            moderationAction = this
        )
    }

    private fun loadInitialReadIds(): Set<String> {
        val allKeys = prefs?.all ?: return emptySet()
        return allKeys.entries
            .filter { (key, value) -> key.startsWith("read_") && value == true }
            .map { (key, _) -> key.removePrefix("read_") }
            .toSet()
    }
}
