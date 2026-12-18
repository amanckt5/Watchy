package com.wachy.data.model

data class RecentPersonInteraction(
    val userId: String,
    val displayName: String,
    val username: String,
    val bio: String = "Random watch room participant.",
    val lastInteractionText: String,
    val lastRoomCode: String = "",
    val lastInteractedAtMs: Long
) {
    fun formattedRelativeTime(nowMs: Long = System.currentTimeMillis()): String {
        val diffSec = ((nowMs - lastInteractedAtMs).coerceAtLeast(0L)) / 1000L
        if (diffSec < 60L) return "Just now"
        val diffMin = diffSec / 60L
        if (diffMin < 60L) return "${diffMin}m ago"
        val diffHr = diffMin / 60L
        if (diffHr < 24L) return "${diffHr}h ago"
        val diffDays = diffHr / 24L
        return if (diffDays == 1L) "Yesterday" else "${diffDays}d ago"
    }
}

object RecentPeopleHistoryHelper {
    const val MAX_RECENT_PEOPLE = 100

    /**
     * Deduplicates by userId (updating existing person's interaction timestamp & text
     * when encountered across multiple rooms), sorts newest-first, and enforces
     * the 100-profile ceiling by dropping the oldest entries.
     */
    fun upsert(
        existing: List<RecentPersonInteraction>,
        incoming: RecentPersonInteraction,
        currentUserId: String
    ): List<RecentPersonInteraction> {
        if (incoming.userId.isBlank() ||
            incoming.userId == currentUserId ||
            incoming.userId == "system"
        ) {
            return existing
        }

        val deduplicated = existing.filterNot { it.userId == incoming.userId }
        return (listOf(incoming) + deduplicated)
            .sortedByDescending { it.lastInteractedAtMs }
            .take(MAX_RECENT_PEOPLE)
    }
}
