package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class MomoPalette(val label: String, val labelFa: String, val swatchColor: Color) {
    LAVENDER("Lavender", "اسطوخودوسی", Color(0xFFA78BFA)),
    MATCHA("Matcha", "ماچا و نعنا", Color(0xFF72CFA3)),
    PEACH("Peach", "هلویی", Color(0xFFFFA58C)),
    SKY("Sky", "آسمانی", Color(0xFF7EC8E3));

    companion object {
        fun fromRaw(raw: String?): MomoPalette =
            entries.firstOrNull { it.name == raw } ?: LAVENDER
    }
}

// Core Momo Stitch Design Tokens (Warm Cream & Pastel Lavender)
val MomoBackground = Color(0xFFFFFBF7)
val MomoOnBackground = Color(0xFF302D3A)
val MomoSurface = Color(0xFFFFFFFF)
val MomoOnSurface = Color(0xFF302D3A)
val MomoSurfaceContainerLowest = Color(0xFFFFFFFF)
val MomoSurfaceContainerLow = Color(0xFFFFF5F8)
val MomoSurfaceContainer = Color(0xFFF7F1FF)
val MomoSurfaceContainerHigh = Color(0xFFEFE7FF)
val MomoSurfaceContainerHighest = Color(0xFFE8DFFF)
val MomoSurfaceVariant = Color(0xFFF3ECFF)
val MomoOnSurfaceVariant = Color(0xFF605C6B)

val MomoPrimary = Color(0xFF6E56CF)
val MomoOnPrimary = Color(0xFFFFFFFF)
val MomoPrimaryContainer = Color(0xFFEAE2FF)
val MomoOnPrimaryContainer = Color(0xFF240B6B)

val MomoBrandPurple = Color(0xFFA78BFA)
val MomoOnBrandPurple = Color(0xFF1F0A5C)

val MomoSecondary = Color(0xFFC4B5FD)
val MomoOnSecondary = Color(0xFF1F0A5C)
val MomoSecondaryContainer = Color(0xFFF5F0FF)
val MomoOnSecondaryContainer = Color(0xFF352469)

val MomoAccent = Color(0xFFFFAEBC)
val MomoOnAccent = Color(0xFF4A1220)
val MomoAccentContainer = Color(0xFFFFE8EE)
val MomoOnAccentContainer = Color(0xFF4A1220)

val MomoSuccess = Color(0xFF8CE0B8)
val MomoOnSuccess = Color(0xFF002918)
val MomoSuccessContainer = Color(0xFFE3FAEF)
val MomoOnSuccessContainer = Color(0xFF003822)

val MomoWarning = Color(0xFFFFE082)
val MomoOnWarning = Color(0xFF2B2100)
val MomoWarningContainer = Color(0xFFFFF6D6)

val MomoError = Color(0xFFBA1A1A)
val MomoOnError = Color(0xFFFFFFFF)
val MomoErrorContainer = Color(0xFFFFDAD6)
val MomoOnErrorContainer = Color(0xFF410002)

val MomoOutline = Color(0xFF938E9E)
val MomoOutlineVariant = Color(0xFFECE6F6)

// Cozy Dark Lavender Palette
val MomoDarkBackground = Color(0xFF1C1926)
val MomoDarkOnBackground = Color(0xFFF3ECFF)
val MomoDarkSurface = Color(0xFF242031)
val MomoDarkSurfaceContainerLow = Color(0xFF2A2438)
val MomoDarkSurfaceContainer = Color(0xFF302940)
val MomoDarkSurfaceContainerHigh = Color(0xFF3B334E)
val MomoDarkOnSurfaceVariant = Color(0xFFC7C0D6)
val MomoDarkPrimary = Color(0xFFC4B5FD)
val MomoDarkOnPrimary = Color(0xFF240B6B)
val MomoDarkPrimaryContainer = Color(0xFF483596)
val MomoDarkOnPrimaryContainer = Color(0xFFEAE2FF)
val MomoDarkOutlineVariant = Color(0xFF443C57)
