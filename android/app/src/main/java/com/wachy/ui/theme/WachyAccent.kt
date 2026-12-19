package com.wachy.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Centralized accent colour presets for Wachy with rich living gradient stops.
 * Provides coordinated Light & Dark primary tokens, high-contrast onPrimary ink,
 * and multi-stop gradient colors for primary action buttons and highlights.
 */
enum class WachyAccentPreset(
    val id: String,
    val displayName: String,
    val lightPrimary: Color,
    val darkPrimary: Color,
    val lightGradientStart: Color,
    val darkGradientStart: Color,
    val lightGradientMiddle: Color,
    val darkGradientMiddle: Color,
    val lightGradientEnd: Color,
    val darkGradientEnd: Color,
    val onLightPrimary: Color,
    val onDarkPrimary: Color
) {
    DEFAULT(
        id = "default",
        displayName = "Default",
        lightPrimary = Color(0xFF6C5CE7),
        darkPrimary = Color(0xFF8C7FF8),
        lightGradientStart = Color(0xFF6C5CE7),
        darkGradientStart = Color(0xFF7A6BF0),
        lightGradientMiddle = Color(0xFF7668EC),
        darkGradientMiddle = Color(0xFF8273F5),
        lightGradientEnd = Color(0xFF8273F5),
        darkGradientEnd = Color(0xFF9B8FF9),
        onLightPrimary = Color(0xFFFFFFFF),
        onDarkPrimary = Color(0xFF12101A)
    ),
    COTTON_CANDY(
        id = "cotton_candy",
        displayName = "Cotton Candy Pink",
        lightPrimary = Color(0xFFD96497),
        darkPrimary = Color(0xFFF29BC0),
        lightGradientStart = Color(0xFFD96497),
        darkGradientStart = Color(0xFFE275A4),
        lightGradientMiddle = Color(0xFFE67DAA),
        darkGradientMiddle = Color(0xFFEA8BB3),
        lightGradientEnd = Color(0xFFF08FB9),
        darkGradientEnd = Color(0xFFF5ADC9),
        onLightPrimary = Color(0xFFFFFFFF),
        onDarkPrimary = Color(0xFF280D1B)
    ),
    LAVENDER(
        id = "lavender",
        displayName = "Lavender",
        lightPrimary = Color(0xFF846BD1),
        darkPrimary = Color(0xFFB09EF0),
        lightGradientStart = Color(0xFF846BD1),
        darkGradientStart = Color(0xFF8F76DB),
        lightGradientMiddle = Color(0xFF977FE2),
        darkGradientMiddle = Color(0xFFA28EE8),
        lightGradientEnd = Color(0xFFA28EE8),
        darkGradientEnd = Color(0xFFC0B3F4),
        onLightPrimary = Color(0xFFFFFFFF),
        onDarkPrimary = Color(0xFF1A1133)
    ),
    BABY_BLUE(
        id = "baby_blue",
        displayName = "Baby Blue",
        lightPrimary = Color(0xFF478FD1),
        darkPrimary = Color(0xFF7FBBEF),
        lightGradientStart = Color(0xFF478FD1),
        darkGradientStart = Color(0xFF539AD9),
        lightGradientMiddle = Color(0xFF5EA4E2),
        darkGradientMiddle = Color(0xFF6EAFE8),
        lightGradientEnd = Color(0xFF6EAFE8),
        darkGradientEnd = Color(0xFF98CBF5),
        onLightPrimary = Color(0xFFFFFFFF),
        onDarkPrimary = Color(0xFF0A2033)
    ),
    PEACH(
        id = "peach",
        displayName = "Peach",
        lightPrimary = Color(0xFFD67554),
        darkPrimary = Color(0xFFF2A586),
        lightGradientStart = Color(0xFFD67554),
        darkGradientStart = Color(0xFFDF805F),
        lightGradientMiddle = Color(0xFFE48A69),
        darkGradientMiddle = Color(0xFFEE9676),
        lightGradientEnd = Color(0xFFEE9676),
        darkGradientEnd = Color(0xFFF7BEA7),
        onLightPrimary = Color(0xFFFFFFFF),
        onDarkPrimary = Color(0xFF2B140C)
    ),
    MINT(
        id = "mint",
        displayName = "Mint",
        lightPrimary = Color(0xFF2C9C7F),
        darkPrimary = Color(0xFF62C9AE),
        lightGradientStart = Color(0xFF2C9C7F),
        darkGradientStart = Color(0xFF35A98A),
        lightGradientMiddle = Color(0xFF3DB394),
        darkGradientMiddle = Color(0xFF4BBFA1),
        lightGradientEnd = Color(0xFF4BBFA1),
        darkGradientEnd = Color(0xFF85D9C4),
        onLightPrimary = Color(0xFFFFFFFF),
        onDarkPrimary = Color(0xFF09241D)
    ),
    BUTTER_YELLOW(
        id = "butter_yellow",
        displayName = "Butter Yellow",
        lightPrimary = Color(0xFFC9981F),
        darkPrimary = Color(0xFFEACA63),
        lightGradientStart = Color(0xFFC9981F),
        darkGradientStart = Color(0xFFD4A328),
        lightGradientMiddle = Color(0xFFD9A832),
        darkGradientMiddle = Color(0xFFE0B848),
        lightGradientEnd = Color(0xFFE0B848),
        darkGradientEnd = Color(0xFFF2DC8B),
        onLightPrimary = Color(0xFF261C03),
        onDarkPrimary = Color(0xFF241B04)
    ),
    CORAL(
        id = "coral",
        displayName = "Coral",
        lightPrimary = Color(0xFFD96262),
        darkPrimary = Color(0xFFF09494),
        lightGradientStart = Color(0xFFD96262),
        darkGradientStart = Color(0xFFE06D6D),
        lightGradientMiddle = Color(0xFFE67777),
        darkGradientMiddle = Color(0xFFEC8080),
        lightGradientEnd = Color(0xFFEC8080),
        darkGradientEnd = Color(0xFFF5B6B6),
        onLightPrimary = Color(0xFFFFFFFF),
        onDarkPrimary = Color(0xFF2B0F0F)
    ),
    PERIWINKLE(
        id = "periwinkle",
        displayName = "Periwinkle",
        lightPrimary = Color(0xFF5C72CE),
        darkPrimary = Color(0xFF90A1EC),
        lightGradientStart = Color(0xFF5C72CE),
        darkGradientStart = Color(0xFF677DD8),
        lightGradientMiddle = Color(0xFF6F85E0),
        darkGradientMiddle = Color(0xFF7D91E2),
        lightGradientEnd = Color(0xFF7D91E2),
        darkGradientEnd = Color(0xFFB4C2F4),
        onLightPrimary = Color(0xFFFFFFFF),
        onDarkPrimary = Color(0xFF111833)
    ),
    ROSE(
        id = "rose",
        displayName = "Rose",
        lightPrimary = Color(0xFFC6567A),
        darkPrimary = Color(0xFFE58AA6),
        lightGradientStart = Color(0xFFC6567A),
        darkGradientStart = Color(0xFFCF6385),
        lightGradientMiddle = Color(0xFFD66C8E),
        darkGradientMiddle = Color(0xFFDC7696),
        lightGradientEnd = Color(0xFFDC7696),
        darkGradientEnd = Color(0xFFF0B3C5),
        onLightPrimary = Color(0xFFFFFFFF),
        onDarkPrimary = Color(0xFF290C16)
    ),
    AQUA(
        id = "aqua",
        displayName = "Aqua",
        lightPrimary = Color(0xFF2496A6),
        darkPrimary = Color(0xFF5EC4D2),
        lightGradientStart = Color(0xFF2496A6),
        darkGradientStart = Color(0xFF2FA2B2),
        lightGradientMiddle = Color(0xFF36ABBC),
        darkGradientMiddle = Color(0xFF44B5C4),
        lightGradientEnd = Color(0xFF44B5C4),
        darkGradientEnd = Color(0xFF8CDCE6),
        onLightPrimary = Color(0xFFFFFFFF),
        onDarkPrimary = Color(0xFF072327)
    ),
    LILAC(
        id = "lilac",
        displayName = "Lilac",
        lightPrimary = Color(0xFF9A66C2),
        darkPrimary = Color(0xFFC39BE2),
        lightGradientStart = Color(0xFF9A66C2),
        darkGradientStart = Color(0xFFA471CB),
        lightGradientMiddle = Color(0xFFAA77D2),
        darkGradientMiddle = Color(0xFFB386D6),
        lightGradientEnd = Color(0xFFB386D6),
        darkGradientEnd = Color(0xFFDEC5F1),
        onLightPrimary = Color(0xFFFFFFFF),
        onDarkPrimary = Color(0xFF221030)
    ),
    SAGE(
        id = "sage",
        displayName = "Sage",
        lightPrimary = Color(0xFF558667),
        darkPrimary = Color(0xFF8AB59A),
        lightGradientStart = Color(0xFF558667),
        darkGradientStart = Color(0xFF5F9272),
        lightGradientMiddle = Color(0xFF679979),
        darkGradientMiddle = Color(0xFF74A386),
        lightGradientEnd = Color(0xFF74A386),
        darkGradientEnd = Color(0xFFB1D1BC),
        onLightPrimary = Color(0xFFFFFFFF),
        onDarkPrimary = Color(0xFF0F2116)
    );

    fun primaryFor(darkTheme: Boolean): Color = if (darkTheme) darkPrimary else lightPrimary

    fun onPrimaryFor(darkTheme: Boolean): Color = if (darkTheme) onDarkPrimary else onLightPrimary

    fun gradientStartFor(darkTheme: Boolean): Color = if (darkTheme) darkGradientStart else lightGradientStart

    fun gradientMiddleFor(darkTheme: Boolean): Color = if (darkTheme) darkGradientMiddle else lightGradientMiddle

    fun gradientEndFor(darkTheme: Boolean): Color = if (darkTheme) darkGradientEnd else lightGradientEnd

    companion object {
        const val PREFS_KEY = "app_accent_color"

        fun fromId(id: String?): WachyAccentPreset =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

val LocalWachyAccent = staticCompositionLocalOf { WachyAccentPreset.DEFAULT }

@Composable
fun wachyAccentGradientStart(): Color = LocalWachyAccent.current.gradientStartFor(androidx.compose.foundation.isSystemInDarkTheme())

@Composable
fun wachyAccentGradientMiddle(): Color = LocalWachyAccent.current.gradientMiddleFor(androidx.compose.foundation.isSystemInDarkTheme())

@Composable
fun wachyAccentGradientEnd(): Color = LocalWachyAccent.current.gradientEndFor(androidx.compose.foundation.isSystemInDarkTheme())
