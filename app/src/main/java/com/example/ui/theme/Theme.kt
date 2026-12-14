package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AppThemePreset
import com.example.data.prefs.ThemeMode

val CountoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CountoraTheme(
    preset: AppThemePreset = AppThemePreset.MIDNIGHT_BLUE,
    themeMode: ThemeMode = ThemeMode.DARK,
    customAccentHex: Long = 0L,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when {
        preset == AppThemePreset.MINIMAL_WHITE && themeMode == ThemeMode.SYSTEM -> false
        themeMode == ThemeMode.DARK -> true
        themeMode == ThemeMode.LIGHT -> false
        else -> systemDark
    }

    val baseScheme = buildColorScheme(preset, useDark)
    val finalScheme = if (customAccentHex != 0L) {
        val accent = Color(customAccentHex)
        baseScheme.copy(
            primary = accent,
            primaryContainer = accent.copy(alpha = if (useDark) 0.22f else 0.14f),
            onPrimaryContainer = if (useDark) Color.White else accent
        )
    } else {
        baseScheme
    }

    MaterialTheme(
        colorScheme = finalScheme,
        typography = CountoraTypography,
        shapes = CountoraShapes,
        content = content
    )
}

private fun buildColorScheme(preset: AppThemePreset, dark: Boolean): ColorScheme {
    if (!dark) {
        return when (preset) {
            AppThemePreset.AURORA -> lightColorScheme(
                primary = Color(0xFF059669),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFD1FAE5),
                onPrimaryContainer = Color(0xFF064E3B),
                secondary = Color(0xFF0891B2),
                onSecondary = Color.White,
                tertiary = Color(0xFF0284C7),
                background = Color(0xFFF2FAF7),
                onBackground = MinimalInk,
                surface = Color.White,
                onSurface = MinimalInk,
                surfaceVariant = Color(0xFFE5F2EE),
                onSurfaceVariant = MinimalMuted,
                outline = Color(0xFFC5DDD5),
                error = StatusError
            )
            AppThemePreset.VIOLET_NEBULA -> lightColorScheme(
                primary = Color(0xFF7C3AED),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFEDE9FE),
                onPrimaryContainer = Color(0xFF4C1D95),
                secondary = Color(0xFF4F46E5),
                onSecondary = Color.White,
                tertiary = Color(0xFF0891B2),
                background = Color(0xFFF6F4FC),
                onBackground = MinimalInk,
                surface = Color.White,
                onSurface = MinimalInk,
                surfaceVariant = Color(0xFFECE8F8),
                onSurfaceVariant = MinimalMuted,
                outline = Color(0xFFD6CEEE),
                error = StatusError
            )
            AppThemePreset.ARCTIC -> lightColorScheme(
                primary = ArcticGlacier,
                onPrimary = Color.White,
                primaryContainer = Color(0xFFE0F2FE),
                onPrimaryContainer = Color(0xFF0C4A6E),
                secondary = Color(0xFF2563EB),
                onSecondary = Color.White,
                tertiary = Color(0xFF0EA5E9),
                background = ArcticLightBg,
                onBackground = MinimalInk,
                surface = ArcticLightSurface,
                onSurface = MinimalInk,
                surfaceVariant = Color(0xFFE2ECF7),
                onSurfaceVariant = MinimalMuted,
                outline = Color(0xFFCBD9EA),
                error = StatusError
            )
            else -> lightColorScheme(
                primary = MinimalCobalt,
                onPrimary = Color.White,
                primaryContainer = Color(0xFFDBEAFE),
                onPrimaryContainer = Color(0xFF1E3A8A),
                secondary = Color(0xFF6D28D9),
                onSecondary = Color.White,
                tertiary = Color(0xFF0891B2),
                background = MinimalLightBg,
                onBackground = MinimalInk,
                surface = MinimalLightSurface,
                onSurface = MinimalInk,
                surfaceVariant = MinimalLightSurfaceVariant,
                onSurfaceVariant = MinimalMuted,
                outline = Color(0xFFD5DFEC),
                error = StatusError
            )
        }
    }

    return when (preset) {
        AppThemePreset.OBSIDIAN -> darkColorScheme(
            primary = ObsidianAccent,
            onPrimary = Color.White,
            primaryContainer = ObsidianAccent.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFE0E7FF),
            secondary = ObsidianSecondary,
            onSecondary = Color(0xFF041421),
            tertiary = CyanAccent,
            background = ObsidianBg,
            onBackground = TextPureWhite,
            surface = ObsidianSurface,
            onSurface = TextPureWhite,
            surfaceVariant = ObsidianSurfaceVariant,
            onSurfaceVariant = TextSoftGrey,
            outline = Color(0xFF282B38),
            error = StatusError
        )
        AppThemePreset.AURORA -> darkColorScheme(
            primary = AuroraEmerald,
            onPrimary = Color(0xFF031A12),
            primaryContainer = AuroraEmerald.copy(alpha = 0.20f),
            onPrimaryContainer = Color(0xFFD1FAE5),
            secondary = AuroraTeal,
            onSecondary = Color(0xFF04191F),
            tertiary = ElectricBlueLight,
            background = AuroraBg,
            onBackground = TextPureWhite,
            surface = AuroraSurface,
            onSurface = TextPureWhite,
            surfaceVariant = AuroraSurfaceVariant,
            onSurfaceVariant = Color(0xFF94B4BF),
            outline = Color(0xFF1E3A47),
            error = StatusError
        )
        AppThemePreset.ARCTIC -> darkColorScheme(
            primary = ArcticSky,
            onPrimary = Color(0xFF041A29),
            primaryContainer = ArcticSky.copy(alpha = 0.20f),
            onPrimaryContainer = Color(0xFFE0F2FE),
            secondary = ElectricBlueLight,
            onSecondary = Color(0xFF061630),
            tertiary = CyanAccent,
            background = ArcticDarkBg,
            onBackground = TextPureWhite,
            surface = ArcticDarkSurface,
            onSurface = TextPureWhite,
            surfaceVariant = Color(0xFF1C2D42),
            onSurfaceVariant = Color(0xFF9BB4CE),
            outline = Color(0xFF29405C),
            error = StatusError
        )
        AppThemePreset.VIOLET_NEBULA -> darkColorScheme(
            primary = NebulaViolet,
            onPrimary = Color.White,
            primaryContainer = NebulaViolet.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFF3E8FF),
            secondary = NebulaIndigo,
            onSecondary = Color(0xFF0C0A24),
            tertiary = CyanAccent,
            background = NebulaBg,
            onBackground = TextPureWhite,
            surface = NebulaSurface,
            onSurface = TextPureWhite,
            surfaceVariant = NebulaSurfaceVariant,
            onSurfaceVariant = Color(0xFFB3A6CE),
            outline = Color(0xFF33265A),
            error = StatusError
        )
        else -> darkColorScheme(
            primary = ElectricBlue,
            onPrimary = Color.White,
            primaryContainer = ElectricBlue.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFDBEAFE),
            secondary = VioletAccent,
            onSecondary = Color.White,
            tertiary = CyanAccent,
            background = MidnightBg,
            onBackground = TextPureWhite,
            surface = MidnightSurface,
            onSurface = TextPureWhite,
            surfaceVariant = MidnightSurfaceVariant,
            onSurfaceVariant = TextSoftGrey,
            outline = MidnightOutline,
            error = StatusError
        )
    }
}
