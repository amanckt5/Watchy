package com.watchy.data.model

data class Country(
    val code: String,       // ISO 2-letter code, e.g. "US", "IN"
    val name: String,       // e.g. "United States", "India"
    val dialCode: String,   // e.g. "+1", "+91"
    val flagEmoji: String,  // e.g. "🇺🇸", "🇮🇳"
    val minLength: Int,     // min digits excluding dial code
    val maxLength: Int,     // max digits excluding dial code
    val formatHint: String  // e.g. "123 456 7890"
)

object CountryRepository {
    val supportedCountries: List<Country> = listOf(
        Country("US", "United States", "+1", "🇺🇸", 10, 10, "555 123 4567"),
        Country("IN", "India", "+91", "🇮🇳", 10, 10, "98765 43210"),
        Country("GB", "United Kingdom", "+44", "🇬🇧", 10, 11, "7911 123456"),
        Country("CA", "Canada", "+1", "🇨🇦", 10, 10, "555 123 4567"),
        Country("AU", "Australia", "+61", "🇦🇺", 9, 9, "412 345 678"),
        Country("DE", "Germany", "+49", "🇩🇪", 10, 11, "151 23456789"),
        Country("FR", "France", "+33", "🇫🇷", 9, 9, "6 12 34 56 78"),
        Country("JP", "Japan", "+81", "🇯🇵", 10, 11, "90 1234 5678"),
        Country("BR", "Brazil", "+55", "🇧🇷", 10, 11, "11 91234 5678"),
        Country("AE", "United Arab Emirates", "+971", "🇦🇪", 9, 9, "50 123 4567"),
        Country("SG", "Singapore", "+65", "🇸🇬", 8, 8, "8123 4567"),
        Country("NG", "Nigeria", "+234", "🇳🇬", 10, 10, "802 123 4567"),
        Country("ZA", "South Africa", "+27", "🇿🇦", 9, 9, "71 123 4567"),
        Country("MX", "Mexico", "+52", "🇲🇽", 10, 10, "55 1234 5678"),
        Country("ES", "Spain", "+34", "🇪🇸", 9, 9, "612 34 56 78"),
        Country("IT", "Italy", "+39", "🇮🇹", 9, 10, "312 345 6789"),
        Country("NL", "Netherlands", "+31", "🇳🇱", 9, 9, "6 12345678"),
        Country("KR", "South Korea", "+82", "🇰🇷", 9, 10, "10 1234 5678"),
        Country("ID", "Indonesia", "+62", "🇮🇩", 9, 12, "812 3456 7890"),
        Country("PH", "Philippines", "+63", "🇵🇭", 10, 10, "917 123 4567")
    )

    val defaultCountry: Country = supportedCountries.first { it.code == "US" }

    fun findCountryByCode(code: String): Country {
        return supportedCountries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: defaultCountry
    }

    fun search(query: String): List<Country> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return supportedCountries
        return supportedCountries.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
            it.code.contains(trimmed, ignoreCase = true) ||
            it.dialCode.contains(trimmed)
        }
    }

    fun isPlausiblyValidNumber(country: Country, digitsOnly: String): Boolean {
        if (digitsOnly.isBlank()) return false
        val length = digitsOnly.length
        return length in country.minLength..country.maxLength
    }
}
