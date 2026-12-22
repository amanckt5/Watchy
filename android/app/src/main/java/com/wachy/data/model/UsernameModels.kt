package com.wachy.data.model

/**
 * Shared client-side validation rules for Wachy usernames.
 *
 * NOTE: Client-side validation checks format only. Final uniqueness MUST be
 * enforced server-side with a database UNIQUE constraint (e.g. Supabase Postgres)
 * to prevent race conditions and spoofed handles.
 */
object UsernameValidator {
    const val MIN_LENGTH = 3
    const val MAX_LENGTH = 20

    private val ALLOWED_REGEX = Regex("^[a-z0-9][a-z0-9._]*[a-z0-9]$")

    val RESERVED_USERNAMES = setOf(
        "admin",
        "administrator",
        "wachy",
        "wachyteam",
        "wachy_team",
        "support",
        "moderator",
        "mod",
        "system",
        "owner",
        "official",
        "security",
        "help"
    )

    fun normalize(raw: String): String {
        return raw.trim().removePrefix("@").lowercase()
    }

    /**
     * Returns null if format is valid, or a clear inline error message otherwise.
     */
    fun validateFormat(raw: String): String? {
        val value = normalize(raw)
        if (value.isEmpty()) {
            return "Username is required."
        }
        if (value.length < MIN_LENGTH) {
            return "Username must be at least $MIN_LENGTH characters."
        }
        if (value.length > MAX_LENGTH) {
            return "Username must be $MAX_LENGTH characters or fewer."
        }
        if (value.contains(" ")) {
            return "Username cannot contain spaces."
        }
        if (value.any { !it.isLetterOrDigit() && it != '_' && it != '.' }) {
            return "Only lowercase letters, numbers, dots (.) and underscores (_) are allowed."
        }
        if (!value.first().isLetterOrDigit()) {
            return "Username must start with a letter or number."
        }
        if (!value.last().isLetterOrDigit()) {
            return "Username must end with a letter or number."
        }
        if (value.contains("..") || value.contains("__") || value.contains("._") || value.contains("_.")) {
            return "Avoid consecutive dots or underscores."
        }
        if (!ALLOWED_REGEX.matches(value)) {
            return "Enter a valid username using letters, numbers, dots, or underscores."
        }
        if (value in RESERVED_USERNAMES) {
            return "This username is reserved by Wachy."
        }
        return null
    }
}

enum class UsernameAvailabilityStatus {
    IDLE,
    CHECKING,
    AVAILABLE,
    TAKEN,
    INVALID,
    ERROR
}

data class UsernameAvailabilityResult(
    val username: String,
    val isAvailable: Boolean,
    val message: String,
    /**
     * False when returned by a local mock repository before Supabase is connected.
     * Server-side UNIQUE constraint remains authoritative.
     */
    val isServerAuthoritative: Boolean = false
)
