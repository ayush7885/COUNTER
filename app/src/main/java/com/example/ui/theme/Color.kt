package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Primary futuristic luxury palette tokens
val MidnightBg = Color(0xFF060A17)
val MidnightSurface = Color(0xFF0D1426)
val MidnightSurfaceVariant = Color(0xFF151F38)
val MidnightOutline = Color(0xFF263556)
val ElectricBlue = Color(0xFF3B82F6)
val ElectricBlueLight = Color(0xFF60A5FA)
val VioletAccent = Color(0xFF8B5CF6)
val CyanAccent = Color(0xFF22D3EE)

// Obsidian palette
val ObsidianBg = Color(0xFF050508)
val ObsidianSurface = Color(0xFF0F1016)
val ObsidianSurfaceVariant = Color(0xFF191B24)
val ObsidianAccent = Color(0xFF6366F1)
val ObsidianSecondary = Color(0xFF38BDF8)

// Aurora palette
val AuroraBg = Color(0xFF051117)
val AuroraSurface = Color(0xFF0B1C24)
val AuroraSurfaceVariant = Color(0xFF122933)
val AuroraEmerald = Color(0xFF10B981)
val AuroraTeal = Color(0xFF06B6D4)

// Arctic palette
val ArcticDarkBg = Color(0xFF0B131E)
val ArcticDarkSurface = Color(0xFF132030)
val ArcticLightBg = Color(0xFFF0F5FB)
val ArcticLightSurface = Color(0xFFFFFFFF)
val ArcticGlacier = Color(0xFF0284C7)
val ArcticSky = Color(0xFF38BDF8)

// Violet Nebula palette
val NebulaBg = Color(0xFF0A0616)
val NebulaSurface = Color(0xFF140D29)
val NebulaSurfaceVariant = Color(0xFF20163E)
val NebulaViolet = Color(0xFFA855F7)
val NebulaIndigo = Color(0xFF818CF8)

// Minimal White palette
val MinimalLightBg = Color(0xFFF8FAFC)
val MinimalLightSurface = Color(0xFFFFFFFF)
val MinimalLightSurfaceVariant = Color(0xFFEEF2F7)
val MinimalInk = Color(0xFF0F172A)
val MinimalMuted = Color(0xFF475569)
val MinimalCobalt = Color(0xFF2563EB)

// Text & semantic tones
val TextPureWhite = Color(0xFFF8FAFC)
val TextSoftGrey = Color(0xFF94A3B8)
val StatusError = Color(0xFFF43F5E)
val StatusSuccess = Color(0xFF10B981)
val StatusWarning = Color(0xFFF59E0B)

// Curated event & customization accent palette
data class AccentSwatch(val name: String, val hex: Long)

val CuratedAccentSwatches = listOf(
    AccentSwatch("Electric Blue", 0xFF3B82F6L),
    AccentSwatch("Violet", 0xFF8B5CF6L),
    AccentSwatch("Cyan", 0xFF06B6D4L),
    AccentSwatch("Emerald", 0xFF10B981L),
    AccentSwatch("Amber", 0xFFF59E0BL),
    AccentSwatch("Rose", 0xFFEC4899L),
    AccentSwatch("Indigo", 0xFF6366F1L),
    AccentSwatch("Crimson", 0xFFEF4444L)
)
