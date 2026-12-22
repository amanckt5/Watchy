package com.wachy.data.model

/**
 * Gender representation for Wachy user profile setup.
 * Strictly limited to the three specified options.
 */
enum class Gender(val displayName: String, val accessibilityLabel: String) {
    MALE("Male", "Male gender selection"),
    FEMALE("Female", "Female gender selection"),
    OTHER("Other / LGBTQ+", "Other or LGBTQ+ gender selection")
}

/**
 * Initial profile information model collected during the new user setup flow.
 * Structured to be submitted to future authoritative Wachy backend services.
 */
data class ProfileInformation(
    val name: String = "",
    val username: String = "",
    val birthDateMillis: Long? = null,
    val birthDateFormatted: String = "",
    val gender: Gender? = null
) {
    val isValid: Boolean
        get() = name.trim().length >= 2 &&
                UsernameValidator.validateFormat(username) == null &&
                birthDateMillis != null &&
                birthDateMillis <= System.currentTimeMillis() &&
                gender != null
}
