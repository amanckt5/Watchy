package com.watchy.data.model

/**
 * Gender representation for Watchy user profile setup.
 * Strictly limited to the three specified options.
 */
enum class Gender(val displayName: String, val accessibilityLabel: String) {
    MALE("Male", "Male gender selection"),
    FEMALE("Female", "Female gender selection"),
    OTHER("Other / LGBTQ+", "Other or LGBTQ+ gender selection")
}

/**
 * Initial profile information model collected during the new user setup flow.
 * Structured to be submitted to future authoritative Watchy backend services.
 */
data class ProfileInformation(
    val name: String = "",
    val birthDateMillis: Long? = null,
    val birthDateFormatted: String = "",
    val gender: Gender? = null
) {
    val isValid: Boolean
        get() = name.trim().length >= 2 &&
                birthDateMillis != null &&
                birthDateMillis <= System.currentTimeMillis() &&
                gender != null
}
