package com.wachy.data.repository

import android.content.Context
import com.wachy.data.model.ModerationActionRecord
import com.wachy.data.model.NotificationCategory
import com.wachy.data.model.WachyNotification
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

/**
 * In-app Notification Center repository boundary.
 *
 * Security note:
 * - Deleting a Security notification removes it ONLY from the user's visible feed.
 * - Protected server-side security audit logs are never exposed to deletion APIs.
 */
interface NotificationRepository {
    val isBackendConnected: Boolean
    fun getNotifications(): Flow<List<WachyNotification>>
    suspend fun markAsRead(notificationId: String)
    suspend fun markAllAsRead(category: NotificationCategory? = null)
    suspend fun deleteSecurityNotificationFromFeed(notificationId: String): Result<Unit>
    suspend fun refresh(): Result<Unit>
}

class MockNotificationRepository(
    context: Context? = null,
    private val moderationRepository: ModerationRepository
) : NotificationRepository {

    override val isBackendConnected: Boolean = false

    private val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val now = System.currentTimeMillis()
    private val hourMs = 3_600_000L

    private val _readIds = MutableStateFlow(loadSet(KEY_READ_IDS))
    private val _deletedSecurityIds = MutableStateFlow(loadSet(KEY_DELETED_SECURITY_IDS))

    private val baseNotifications: List<WachyNotification> = listOf(
        WachyNotification(
            id = "notif_sec_login_01",
            category = NotificationCategory.SECURITY,
            title = "New Login Detected",
            description = "Signed in from Android device (2312DRA50I) near New Delhi, IN.",
            timestampMs = now - hourMs / 2,
            isSecurityAuditProtected = true
        ),
        WachyNotification(
            id = "notif_sec_password_02",
            category = NotificationCategory.SECURITY,
            title = "Account Recovery Reminder",
            description = "Keep your email and phone number up to date to protect your Wachy account.",
            timestampMs = now - hourMs * 18,
            isSecurityAuditProtected = true
        ),
        WachyNotification(
            id = "notif_inv_party_01",
            category = NotificationCategory.INVITATIONS,
            title = "Watch Party Invitation",
            description = "Maya Chen invited you to \"Interstellar 4K Rewatch\" (Code: W0014).",
            timestampMs = now - hourMs * 1,
            actionLabel = "Watch Party"
        ),
        WachyNotification(
            id = "notif_inv_hangout_02",
            category = NotificationCategory.INVITATIONS,
            title = "Hangout Room Invitation",
            description = "Kenji Sato invited you to chill in \"Late Night Lo-Fi Voice Lounge\".",
            timestampMs = now - hourMs * 5,
            actionLabel = "Hangout"
        ),
        WachyNotification(
            id = "notif_inv_room_03",
            category = NotificationCategory.INVITATIONS,
            title = "Private Room Invite",
            description = "Elena Rostova invited you to join \"Sci-Fi Classics Weekend\".",
            timestampMs = now - hourMs * 26,
            isRead = true,
            actionLabel = "Private Room"
        ),
        WachyNotification(
            id = "notif_fr_req_01",
            category = NotificationCategory.FRIEND_REQUESTS,
            title = "New Friend Request",
            description = "Rohan Mehta (@rohan_m) sent you a friend request.",
            timestampMs = now - hourMs * 3,
            actionLabel = "Incoming"
        ),
        WachyNotification(
            id = "notif_fr_accept_02",
            category = NotificationCategory.FRIEND_REQUESTS,
            title = "Friend Request Accepted",
            description = "Chloe Bennett (@chloe_b) accepted your friend request. You can now DM each other.",
            timestampMs = now - hourMs * 14,
            isRead = true,
            actionLabel = "Accepted"
        ),
        WachyNotification(
            id = "notif_fr_activity_03",
            category = NotificationCategory.FRIEND_REQUESTS,
            title = "Friend Activity",
            description = "Marcus Vance (@marcus_v) started a public Watch Party.",
            timestampMs = now - hourMs * 32,
            actionLabel = "Activity"
        )
    )

    private var latestNotifications: List<WachyNotification> = emptyList()

    override fun getNotifications(): Flow<List<WachyNotification>> = combine(
        moderationRepository.getModerationActions(),
        _readIds,
        _deletedSecurityIds
    ) { actions, readIds, deletedIds ->
        val moderationNotifs = actions.map { action -> action.toSecurityNotification() }
        // Deduplicate by id and by moderationActionId
        val seenModerationIds = mutableSetOf<String>()
        val merged = LinkedHashMap<String, WachyNotification>()

        for (item in moderationNotifs + baseNotifications) {
            val modId = item.moderationActionId
            if (modId != null && !seenModerationIds.add(modId)) continue
            if (item.category == NotificationCategory.SECURITY && item.id in deletedIds) continue
            merged.putIfAbsent(
                item.id,
                item.copy(isRead = item.isRead || item.id in readIds)
            )
        }

        val sorted = merged.values.sortedByDescending { it.timestampMs }
        latestNotifications = sorted
        sorted
    }

    override suspend fun markAsRead(notificationId: String) {
        _readIds.update { current ->
            val updated = current + notificationId
            saveSet(KEY_READ_IDS, updated)
            updated
        }
    }

    override suspend fun markAllAsRead(category: NotificationCategory?) {
        val visibleIds = latestNotifications
            .filter { category == null || it.category == category }
            .map { it.id }
        if (visibleIds.isEmpty()) return
        _readIds.update { current ->
            val updated = current + visibleIds
            saveSet(KEY_READ_IDS, updated)
            updated
        }
    }

    override suspend fun deleteSecurityNotificationFromFeed(notificationId: String): Result<Unit> {
        val isSecurity = notificationId.startsWith("notif_sec_") || notificationId.startsWith("notif_mod_")
        if (!isSecurity) {
            return Result.failure(
                IllegalArgumentException("Only Security notifications can be permanently deleted from the feed.")
            )
        }
        // Permanently hides from visible feed ONLY; protected audit records are untouched.
        _deletedSecurityIds.update { current ->
            val updated = current + notificationId
            saveSet(KEY_DELETED_SECURITY_IDS, updated)
            updated
        }
        return Result.success(Unit)
    }

    override suspend fun refresh(): Result<Unit> {
        return Result.success(Unit)
    }

    private fun ModerationActionRecord.toSecurityNotification(): WachyNotification {
        val durationText = if (isPermanent || expiryDateMs == null) {
            "Permanent • No automatic expiry."
        } else {
            "Temporary restriction."
        }
        val detail = reason?.let { " $it" } ?: ""
        return WachyNotification(
            id = "notif_mod_$id",
            category = NotificationCategory.SECURITY,
            title = "${actionType.displayName} • Wachy Team",
            description = "$durationText$detail",
            timestampMs = startDateMs,
            moderationActionId = id,
            isSecurityAuditProtected = true,
            actionLabel = if (appealEligible) "Appeal" else null
        )
    }

    private fun loadSet(key: String): Set<String> {
        return prefs?.getStringSet(key, emptySet())?.toSet().orEmpty()
    }

    private fun saveSet(key: String, values: Set<String>) {
        prefs?.edit()?.putStringSet(key, values)?.apply()
    }

    companion object {
        private const val PREFS_NAME = "wachy_notifications_prefs"
        private const val KEY_READ_IDS = "read_notification_ids"
        private const val KEY_DELETED_SECURITY_IDS = "deleted_security_notification_ids"
    }
}
