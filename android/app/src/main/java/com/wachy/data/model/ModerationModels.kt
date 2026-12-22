package com.wachy.data.model

enum class ModerationActionType(val displayName: String) {
    TEMPORARY_BAN("Temporary Ban"),
    PERMANENT_BAN("Permanent Ban"),
    CHAT_RESTRICTION("Chat Restriction"),
    FEATURE_RESTRICTION("Feature Restriction")
}

enum class AppealStatus(val displayName: String) {
    NONE("No Appeal"),
    PENDING("Pending Review"),
    APPROVED("Approved"),
    REJECTED("Rejected")
}

data class ModerationActionRecord(
    val id: String,
    val actionType: ModerationActionType,
    val affectedFeature: String? = null,
    val reason: String? = null,
    val startDateMs: Long,
    val expiryDateMs: Long? = null,
    val isPermanent: Boolean = false,
    val appealEligible: Boolean = true,
    val issuedBy: String = "Wachy Team"
) {
    val expirySummary: String
        get() = if (isPermanent || expiryDateMs == null) {
            "Permanent • No automatic expiry"
        } else {
            "Temporary"
        }
}

data class ModerationAppeal(
    val id: String,
    val moderationActionId: String,
    val explanation: String,
    val submittedAtMs: Long,
    val status: AppealStatus = AppealStatus.PENDING,
    val teamResponse: String? = null,
    val respondedAtMs: Long? = null,
    /**
     * False while running against mock storage before Supabase backend integration.
     * Appeals are strictly server-authoritative: clients can never approve/reject appeals
     * or lift bans/restrictions independently.
     */
    val isServerAuthoritative: Boolean = false
)

object AppealValidator {
    const val MIN_EXPLANATION_LENGTH = 10
    const val MAX_EXPLANATION_LENGTH = 1000

    fun validateExplanation(text: String): String? {
        val trimmed = text.trim()
        return when {
            trimmed.isEmpty() -> "Please explain why you are appealing this action."
            trimmed.length < MIN_EXPLANATION_LENGTH -> "Please provide at least $MIN_EXPLANATION_LENGTH characters of context."
            trimmed.length > MAX_EXPLANATION_LENGTH -> "Explanation must be $MAX_EXPLANATION_LENGTH characters or fewer."
            else -> null
        }
    }
}
