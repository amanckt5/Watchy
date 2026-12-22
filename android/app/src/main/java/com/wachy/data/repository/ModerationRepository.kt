package com.wachy.data.repository

import android.content.Context
import com.wachy.data.model.AppealStatus
import com.wachy.data.model.AppealValidator
import com.wachy.data.model.ModerationActionRecord
import com.wachy.data.model.ModerationActionType
import com.wachy.data.model.ModerationAppeal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * Authoritative boundary for account moderation actions and user appeals.
 *
 * Security notes:
 * - Never expose privileged moderation data, internal reviewer notes, or service keys to clients.
 * - Appeals are strictly reviewed by the Wachy Team server-side.
 * - Clients must NEVER auto-approve/reject appeals or independently remove bans/restrictions.
 */
interface ModerationRepository {
    val isBackendConnected: Boolean
    fun getModerationActions(): Flow<List<ModerationActionRecord>>
    fun getAppeals(): Flow<List<ModerationAppeal>>
    fun getLatestAppealForAction(actionId: String): ModerationAppeal?
    suspend fun submitAppeal(moderationActionId: String, explanation: String): Result<ModerationAppeal>
}

class MockModerationRepository(
    context: Context? = null
) : ModerationRepository {

    override val isBackendConnected: Boolean = false

    private val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val now = System.currentTimeMillis()
    private val dayMs = 86_400_000L

    private val seededActions = listOf(
        ModerationActionRecord(
            id = "mod_temp_ban_01",
            actionType = ModerationActionType.TEMPORARY_BAN,
            affectedFeature = "Full Account Access",
            reason = "Repeated room disruption reports during a public Watch Party.",
            startDateMs = now - dayMs,
            expiryDateMs = now + dayMs * 6,
            isPermanent = false,
            appealEligible = true,
            issuedBy = "Wachy Team"
        ),
        ModerationActionRecord(
            id = "mod_perm_ban_01",
            actionType = ModerationActionType.PERMANENT_BAN,
            affectedFeature = "Account Access",
            reason = "Severe violation of Wachy Community Safety Guidelines (preview sample record).",
            startDateMs = now - dayMs * 14,
            expiryDateMs = null,
            isPermanent = true,
            appealEligible = true,
            issuedBy = "Wachy Team"
        ),
        ModerationActionRecord(
            id = "mod_chat_restrict_01",
            actionType = ModerationActionType.CHAT_RESTRICTION,
            affectedFeature = "Global Chat & Room Chat",
            reason = "Spamming repeated promotional links in Global Chat.",
            startDateMs = now - dayMs * 2,
            expiryDateMs = now + dayMs * 5,
            isPermanent = false,
            appealEligible = true,
            issuedBy = "Wachy Team"
        ),
        ModerationActionRecord(
            id = "mod_feature_restrict_01",
            actionType = ModerationActionType.FEATURE_RESTRICTION,
            affectedFeature = "Voice Mic & Public Room Hosting",
            reason = "Unverified audio abuse reports inside a public Hangout Room.",
            startDateMs = now - dayMs * 10,
            expiryDateMs = now + dayMs * 4,
            isPermanent = false,
            appealEligible = true,
            issuedBy = "Wachy Team"
        )
    )

    private val _actionsFlow = MutableStateFlow(seededActions)
    private val _appealsFlow = MutableStateFlow(loadInitialAppeals())

    override fun getModerationActions(): Flow<List<ModerationActionRecord>> = _actionsFlow.asStateFlow()

    override fun getAppeals(): Flow<List<ModerationAppeal>> = _appealsFlow.asStateFlow()

    override fun getLatestAppealForAction(actionId: String): ModerationAppeal? {
        return _appealsFlow.value
            .filter { it.moderationActionId == actionId }
            .maxByOrNull { it.submittedAtMs }
    }

    override suspend fun submitAppeal(
        moderationActionId: String,
        explanation: String
    ): Result<ModerationAppeal> {
        val action = _actionsFlow.value.firstOrNull { it.id == moderationActionId }
            ?: return Result.failure(IllegalArgumentException("Moderation record not found."))

        if (!action.appealEligible) {
            return Result.failure(IllegalStateException("Appeals are not available for this action."))
        }

        val validationError = AppealValidator.validateExplanation(explanation)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }

        // Prevent duplicate active appeals for the same moderation action
        val hasPendingAppeal = _appealsFlow.value.any {
            it.moderationActionId == moderationActionId && it.status == AppealStatus.PENDING
        }
        if (hasPendingAppeal) {
            return Result.failure(
                IllegalStateException("An appeal for this moderation action is already pending Wachy Team review.")
            )
        }

        val newAppeal = ModerationAppeal(
            id = "appeal_${UUID.randomUUID().toString().take(8)}",
            moderationActionId = moderationActionId,
            explanation = explanation.trim(),
            submittedAtMs = System.currentTimeMillis(),
            status = AppealStatus.PENDING,
            teamResponse = null,
            respondedAtMs = null,
            isServerAuthoritative = false
        )

        persistAppeal(newAppeal)
        _appealsFlow.update { current ->
            // Defensive deduplication by appeal id
            (current.filterNot { it.id == newAppeal.id } + newAppeal)
                .sortedByDescending { it.submittedAtMs }
        }
        return Result.success(newAppeal)
    }

    private fun loadInitialAppeals(): List<ModerationAppeal> {
        val base = mutableListOf(
            ModerationAppeal(
                id = "appeal_seed_chat_01",
                moderationActionId = "mod_chat_restrict_01",
                explanation = "I shared the movie trailer link twice by mistake while reconnecting on mobile data. It won't happen again.",
                submittedAtMs = now - dayMs,
                status = AppealStatus.PENDING,
                teamResponse = null,
                respondedAtMs = null,
                isServerAuthoritative = false
            ),
            ModerationAppeal(
                id = "appeal_seed_feat_01",
                moderationActionId = "mod_feature_restrict_01",
                explanation = "My microphone picked up background TV noise during the Hangout session.",
                submittedAtMs = now - dayMs * 8,
                status = AppealStatus.REJECTED,
                teamResponse = "We reviewed the room report history and kept the temporary voice/hosting restriction in place until expiry. You can still watch parties and use DM chat normally.",
                respondedAtMs = now - dayMs * 6,
                isServerAuthoritative = false
            )
        )

        val storedIds = prefs?.getStringSet(KEY_APPEAL_IDS, emptySet()).orEmpty()
        for (id in storedIds) {
            val actionId = prefs?.getString("appeal_${id}_actionId", null) ?: continue
            val explanation = prefs.getString("appeal_${id}_explanation", null) ?: continue
            val submittedAt = prefs.getLong("appeal_${id}_submittedAt", now)
            // Keep persisted client-submitted appeals strictly PENDING (never auto-approved client-side)
            if (base.none { it.id == id || (it.moderationActionId == actionId && it.status == AppealStatus.PENDING) }) {
                base.add(
                    ModerationAppeal(
                        id = id,
                        moderationActionId = actionId,
                        explanation = explanation,
                        submittedAtMs = submittedAt,
                        status = AppealStatus.PENDING,
                        teamResponse = null,
                        respondedAtMs = null,
                        isServerAuthoritative = false
                    )
                )
            }
        }
        return base.sortedByDescending { it.submittedAtMs }
    }

    private fun persistAppeal(appeal: ModerationAppeal) {
        val existingIds = prefs?.getStringSet(KEY_APPEAL_IDS, emptySet()).orEmpty().toMutableSet()
        existingIds.add(appeal.id)
        prefs?.edit()
            ?.putStringSet(KEY_APPEAL_IDS, existingIds)
            ?.putString("appeal_${appeal.id}_actionId", appeal.moderationActionId)
            ?.putString("appeal_${appeal.id}_explanation", appeal.explanation)
            ?.putLong("appeal_${appeal.id}_submittedAt", appeal.submittedAtMs)
            ?.apply()
    }

    companion object {
        private const val PREFS_NAME = "wachy_moderation_prefs"
        private const val KEY_APPEAL_IDS = "submitted_appeal_ids"
    }
}
