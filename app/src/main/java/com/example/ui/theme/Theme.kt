package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class MomoSemanticColors(
    val brandPurple: Color,
    val onBrandPurple: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
)

val LocalMomoColors = staticCompositionLocalOf { lightSemanticsFor(MomoPalette.LAVENDER) }
val LocalMomoPalette = staticCompositionLocalOf { MomoPalette.LAVENDER }

private fun lightSchemeFor(palette: MomoPalette): ColorScheme = when (palette) {
    MomoPalette.LAVENDER -> lightColorScheme(
        primary = MomoPrimary,
        onPrimary = MomoOnPrimary,
        primaryContainer = MomoPrimaryContainer,
        onPrimaryContainer = MomoOnPrimaryContainer,
        secondary = MomoSecondary,
        onSecondary = MomoOnSecondary,
        secondaryContainer = MomoSecondaryContainer,
        onSecondaryContainer = MomoOnSecondaryContainer,
        tertiary = MomoAccent,
        onTertiary = MomoOnAccent,
        tertiaryContainer = MomoAccentContainer,
        onTertiaryContainer = MomoOnAccentContainer,
        background = MomoBackground,
        onBackground = MomoOnBackground,
        surface = MomoSurface,
        onSurface = MomoOnSurface,
        surfaceVariant = MomoSurfaceVariant,
        onSurfaceVariant = MomoOnSurfaceVariant,
        surfaceContainerLowest = MomoSurfaceContainerLowest,
        surfaceContainerLow = MomoSurfaceContainerLow,
        surfaceContainer = MomoSurfaceContainer,
        surfaceContainerHigh = MomoSurfaceContainerHigh,
        surfaceContainerHighest = MomoSurfaceContainerHighest,
        outline = MomoOutline,
        outlineVariant = MomoOutlineVariant,
        error = MomoError,
        onError = MomoOnError,
        errorContainer = MomoErrorContainer,
        onErrorContainer = MomoOnErrorContainer,
    )

    MomoPalette.MATCHA -> lightColorScheme(
        primary = Color(0xFF3E8E6E),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD8F5E7),
        onPrimaryContainer = Color(0xFF0E3B29),
        secondary = Color(0xFF9DE0BF),
        onSecondary = Color(0xFF103524),
        secondaryContainer = Color(0xFFEAF9F1),
        onSecondaryContainer = Color(0xFF1E4F39),
        tertiary = Color(0xFFFFC1A6),
        onTertiary = Color(0xFF471F10),
        tertiaryContainer = Color(0xFFFFEFE6),
        onTertiaryContainer = Color(0xFF471F10),
        background = Color(0xFFF8FCF9),
        onBackground = Color(0xFF23312B),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF23312B),
        surfaceVariant = Color(0xFFEBF7F0),
        onSurfaceVariant = Color(0xFF4E6258),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF2FAF5),
        surfaceContainer = Color(0xFFE8F6EE),
        surfaceContainerHigh = Color(0xFFDCF0E5),
        surfaceContainerHighest = Color(0xFFD0E9DC),
        outline = Color(0xFF839A8E),
        outlineVariant = Color(0xFFDCEEE4),
        error = MomoError,
        onError = MomoOnError,
        errorContainer = MomoErrorContainer,
        onErrorContainer = MomoOnErrorContainer,
    )

    MomoPalette.PEACH -> lightColorScheme(
        primary = Color(0xFFD96D56),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFE4DA),
        onPrimaryContainer = Color(0xFF521B10),
        secondary = Color(0xFFFFBFA8),
        onSecondary = Color(0xFF4A1B10),
        secondaryContainer = Color(0xFFFFF2ED),
        onSecondaryContainer = Color(0xFF63291B),
        tertiary = Color(0xFFCBB2FE),
        onTertiary = Color(0xFF241054),
        tertiaryContainer = Color(0xFFF2ECFF),
        onTertiaryContainer = Color(0xFF241054),
        background = Color(0xFFFFFAF6),
        onBackground = Color(0xFF362622),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF362622),
        surfaceVariant = Color(0xFFFFF0E8),
        onSurfaceVariant = Color(0xFF6E5750),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFF4EE),
        surfaceContainer = Color(0xFFFFECE3),
        surfaceContainerHigh = Color(0xFFFFE1D4),
        surfaceContainerHighest = Color(0xFFFFD6C4),
        outline = Color(0xFF9E847C),
        outlineVariant = Color(0xFFF6E0D5),
        error = MomoError,
        onError = MomoOnError,
        errorContainer = MomoErrorContainer,
        onErrorContainer = MomoOnErrorContainer,
    )

    MomoPalette.SKY -> lightColorScheme(
        primary = Color(0xFF3B85AD),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD9F0FC),
        onPrimaryContainer = Color(0xFF0A3248),
        secondary = Color(0xFFA0D8F0),
        onSecondary = Color(0xFF0E3447),
        secondaryContainer = Color(0xFFECF7FC),
        onSecondaryContainer = Color(0xFF1A4B63),
        tertiary = Color(0xFFFFB3C6),
        onTertiary = Color(0xFF4A1123),
        tertiaryContainer = Color(0xFFFFEBF0),
        onTertiaryContainer = Color(0xFF4A1123),
        background = Color(0xFFF7FBFE),
        onBackground = Color(0xFF22303A),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF22303A),
        surfaceVariant = Color(0xFFEAF5FC),
        onSurfaceVariant = Color(0xFF4F6270),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF0F8FD),
        surfaceContainer = Color(0xFFE6F3FA),
        surfaceContainerHigh = Color(0xFFD8ECF7),
        surfaceContainerHighest = Color(0xFFCBE5F4),
        outline = Color(0xFF8197A6),
        outlineVariant = Color(0xFFD9EAF4),
        error = MomoError,
        onError = MomoOnError,
        errorContainer = MomoErrorContainer,
        onErrorContainer = MomoOnErrorContainer,
    )
}

private fun darkSchemeFor(palette: MomoPalette): ColorScheme = when (palette) {
    MomoPalette.LAVENDER -> darkColorScheme(
        primary = MomoDarkPrimary,
        onPrimary = MomoDarkOnPrimary,
        primaryContainer = MomoDarkPrimaryContainer,
        onPrimaryContainer = MomoDarkOnPrimaryContainer,
        secondary = MomoSecondary,
        onSecondary = MomoOnSecondary,
        secondaryContainer = MomoDarkSurfaceContainer,
        onSecondaryContainer = MomoDarkOnBackground,
        tertiary = MomoAccent,
        onTertiary = MomoOnAccent,
        tertiaryContainer = Color(0xFF4F2230),
        onTertiaryContainer = Color(0xFFFFD9E1),
        background = MomoDarkBackground,
        onBackground = MomoDarkOnBackground,
        surface = MomoDarkSurface,
        onSurface = MomoDarkOnBackground,
        surfaceVariant = MomoDarkSurfaceContainer,
        onSurfaceVariant = MomoDarkOnSurfaceVariant,
        surfaceContainerLowest = MomoDarkBackground,
        surfaceContainerLow = MomoDarkSurfaceContainerLow,
        surfaceContainer = MomoDarkSurfaceContainer,
        surfaceContainerHigh = MomoDarkSurfaceContainerHigh,
        surfaceContainerHighest = MomoDarkSurfaceContainerHigh,
        outline = MomoOutline,
        outlineVariant = MomoDarkOutlineVariant,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
    )

    MomoPalette.MATCHA -> darkColorScheme(
        primary = Color(0xFF8FE0B8),
        onPrimary = Color(0xFF0A3823),
        primaryContainer = Color(0xFF23523D),
        onPrimaryContainer = Color(0xFFD8F5E7),
        secondary = Color(0xFF9DE0BF),
        onSecondary = Color(0xFF103524),
        secondaryContainer = Color(0xFF1E2D26),
        onSecondaryContainer = Color(0xFFE5F6EC),
        tertiary = Color(0xFFFFC1A6),
        onTertiary = Color(0xFF471F10),
        tertiaryContainer = Color(0xFF4A2B20),
        onTertiaryContainer = Color(0xFFFFE5DA),
        background = Color(0xFF141E19),
        onBackground = Color(0xFFE6F4EC),
        surface = Color(0xFF1B2721),
        onSurface = Color(0xFFE6F4EC),
        surfaceVariant = Color(0xFF23322B),
        onSurfaceVariant = Color(0xFFB4CABE),
        surfaceContainerLowest = Color(0xFF141E19),
        surfaceContainerLow = Color(0xFF1D2923),
        surfaceContainer = Color(0xFF23322B),
        surfaceContainerHigh = Color(0xFF2D4037),
        surfaceContainerHighest = Color(0xFF344A40),
        outline = Color(0xFF6F897B),
        outlineVariant = Color(0xFF32473D),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
    )

    MomoPalette.PEACH -> darkColorScheme(
        primary = Color(0xFFFFB59E),
        onPrimary = Color(0xFF4F1A0D),
        primaryContainer = Color(0xFF6B3224),
        onPrimaryContainer = Color(0xFFFFE4DA),
        secondary = Color(0xFFFFCBB8),
        onSecondary = Color(0xFF4A1B10),
        secondaryContainer = Color(0xFF322320),
        onSecondaryContainer = Color(0xFFFFECE3),
        tertiary = Color(0xFFCBB2FE),
        onTertiary = Color(0xFF241054),
        tertiaryContainer = Color(0xFF3C2D63),
        onTertiaryContainer = Color(0xFFF0E8FF),
        background = Color(0xFF211715),
        onBackground = Color(0xFFFFECE3),
        surface = Color(0xFF2A1E1B),
        onSurface = Color(0xFFFFECE3),
        surfaceVariant = Color(0xFF362723),
        onSurfaceVariant = Color(0xFFD5BDB5),
        surfaceContainerLowest = Color(0xFF211715),
        surfaceContainerLow = Color(0xFF2D201D),
        surfaceContainer = Color(0xFF362723),
        surfaceContainerHigh = Color(0xFF43302B),
        surfaceContainerHighest = Color(0xFF4D3832),
        outline = Color(0xFF93776F),
        outlineVariant = Color(0xFF4A3631),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
    )

    MomoPalette.SKY -> darkColorScheme(
        primary = Color(0xFF92D2F2),
        onPrimary = Color(0xFF0A3248),
        primaryContainer = Color(0xFF1E5270),
        onPrimaryContainer = Color(0xFFD9F0FC),
        secondary = Color(0xFFA0D8F0),
        onSecondary = Color(0xFF0E3447),
        secondaryContainer = Color(0xFF1D2C36),
        onSecondaryContainer = Color(0xFFE6F3FA),
        tertiary = Color(0xFFFFB3C6),
        onTertiary = Color(0xFF4A1123),
        tertiaryContainer = Color(0xFF4F2432),
        onTertiaryContainer = Color(0xFFFFDCE6),
        background = Color(0xFF131D24),
        onBackground = Color(0xFFE5F2FA),
        surface = Color(0xFF1A262F),
        onSurface = Color(0xFFE5F2FA),
        surfaceVariant = Color(0xFF22323D),
        onSurfaceVariant = Color(0xFFB3C7D5),
        surfaceContainerLowest = Color(0xFF131D24),
        surfaceContainerLow = Color(0xFF1C2933),
        surfaceContainer = Color(0xFF22323D),
        surfaceContainerHigh = Color(0xFF2C3F4D),
        surfaceContainerHighest = Color(0xFF354A59),
        outline = Color(0xFF6E8696),
        outlineVariant = Color(0xFF314452),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
    )
}

private fun lightSemanticsFor(palette: MomoPalette): MomoSemanticColors = when (palette) {
    MomoPalette.LAVENDER -> MomoSemanticColors(
        brandPurple = MomoBrandPurple,
        onBrandPurple = MomoOnBrandPurple,
        success = MomoSuccess,
        onSuccess = MomoOnSuccess,
        successContainer = MomoSuccessContainer,
        onSuccessContainer = MomoOnSuccessContainer,
        warning = MomoWarning,
        onWarning = MomoOnWarning,
        accent = MomoAccent,
        onAccent = MomoOnAccent,
        accentContainer = MomoAccentContainer,
        onAccentContainer = MomoOnAccentContainer,
    )

    MomoPalette.MATCHA -> MomoSemanticColors(
        brandPurple = Color(0xFF6BCB9E),
        onBrandPurple = Color(0xFF0A3320),
        success = Color(0xFF68C99A),
        onSuccess = Color(0xFF002918),
        successContainer = Color(0xFFDDF7EA),
        onSuccessContainer = Color(0xFF0E3D28),
        warning = MomoWarning,
        onWarning = MomoOnWarning,
        accent = Color(0xFFFFBFA6),
        onAccent = Color(0xFF471E0F),
        accentContainer = Color(0xFFFFECE4),
        onAccentContainer = Color(0xFF4A2011),
    )

    MomoPalette.PEACH -> MomoSemanticColors(
        brandPurple = Color(0xFFFF9F87),
        onBrandPurple = Color(0xFF4A190E),
        success = Color(0xFF8CE0B8),
        onSuccess = Color(0xFF002918),
        successContainer = Color(0xFFE4F9EE),
        onSuccessContainer = Color(0xFF003822),
        warning = MomoWarning,
        onWarning = MomoOnWarning,
        accent = Color(0xFFCBB2FE),
        onAccent = Color(0xFF230E52),
        accentContainer = Color(0xFFF1EBFF),
        onAccentContainer = Color(0xFF2C1763),
    )

    MomoPalette.SKY -> MomoSemanticColors(
        brandPurple = Color(0xFF7EC8E3),
        onBrandPurple = Color(0xFF0A2E3D),
        success = Color(0xFF85DFBD),
        onSuccess = Color(0xFF00291C),
        successContainer = Color(0xFFE0F8F0),
        onSuccessContainer = Color(0xFF083B2A),
        warning = MomoWarning,
        onWarning = MomoOnWarning,
        accent = Color(0xFFFFB5C8),
        onAccent = Color(0xFF4A1224),
        accentContainer = Color(0xFFFFEAF0),
        onAccentContainer = Color(0xFF4A1224),
    )
}

private fun darkSemanticsFor(palette: MomoPalette): MomoSemanticColors = when (palette) {
    MomoPalette.LAVENDER -> MomoSemanticColors(
        brandPurple = MomoBrandPurple,
        onBrandPurple = MomoOnBrandPurple,
        success = MomoSuccess,
        onSuccess = MomoOnSuccess,
        successContainer = Color(0xFF173D2E),
        onSuccessContainer = Color(0xFFB7F0D3),
        warning = MomoWarning,
        onWarning = MomoOnWarning,
        accent = MomoAccent,
        onAccent = MomoOnAccent,
        accentContainer = Color(0xFF4F2230),
        onAccentContainer = Color(0xFFFFD9E1),
    )

    MomoPalette.MATCHA -> MomoSemanticColors(
        brandPurple = Color(0xFF7ED9AE),
        onBrandPurple = Color(0xFF0A3320),
        success = Color(0xFF7ED9AE),
        onSuccess = Color(0xFF002918),
        successContainer = Color(0xFF193F2E),
        onSuccessContainer = Color(0xFFC2F3DA),
        warning = MomoWarning,
        onWarning = MomoOnWarning,
        accent = Color(0xFFFFBFA6),
        onAccent = Color(0xFF471E0F),
        accentContainer = Color(0xFF4B2B20),
        onAccentContainer = Color(0xFFFFE1D6),
    )

    MomoPalette.PEACH -> MomoSemanticColors(
        brandPurple = Color(0xFFFFB59E),
        onBrandPurple = Color(0xFF4F1A0D),
        success = Color(0xFF8CE0B8),
        onSuccess = Color(0xFF002918),
        successContainer = Color(0xFF183D2D),
        onSuccessContainer = Color(0xFFBCF0D5),
        warning = MomoWarning,
        onWarning = MomoOnWarning,
        accent = Color(0xFFCBB2FE),
        onAccent = Color(0xFF230E52),
        accentContainer = Color(0xFF3E2E63),
        onAccentContainer = Color(0xFFEBE2FF),
    )

    MomoPalette.SKY -> MomoSemanticColors(
        brandPurple = Color(0xFF8AD0ED),
        onBrandPurple = Color(0xFF0A2E3D),
        success = Color(0xFF85DFBD),
        onSuccess = Color(0xFF00291C),
        successContainer = Color(0xFF163E31),
        onSuccessContainer = Color(0xFFBAF0DA),
        warning = MomoWarning,
        onWarning = MomoOnWarning,
        accent = Color(0xFFFFB5C8),
        onAccent = Color(0xFF4A1224),
        accentContainer = Color(0xFF522334),
        onAccentContainer = Color(0xFFFFDCE6),
    )
}

val MomoShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun MomoTheme(
    darkTheme: Boolean = false,
    palette: MomoPalette = MomoPalette.LAVENDER,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) darkSchemeFor(palette) else lightSchemeFor(palette)
    val semanticColors = if (darkTheme) darkSemanticsFor(palette) else lightSemanticsFor(palette)

    CompositionLocalProvider(
        LocalMomoColors provides semanticColors,
        LocalMomoPalette provides palette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = MomoShapes,
            content = content,
        )
    }
}
