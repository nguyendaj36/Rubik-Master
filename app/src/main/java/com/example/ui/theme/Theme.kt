package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AccentThemePreset(
    val code: String,
    val labelVi: String,
    val labelEn: String,
    val swatchColor: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val lightPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color
) {
    CYAN(
        code = "cyan",
        labelVi = "Cyan Điện Tử",
        labelEn = "Electric Cyan",
        swatchColor = ElectricCyan,
        darkPrimary = ElectricCyan,
        darkOnPrimary = Color(0xFF002028),
        darkPrimaryContainer = CyanContainerDark,
        darkOnPrimaryContainer = OnCyanContainerDark,
        lightPrimary = CobaltPrimary,
        lightPrimaryContainer = CobaltContainerLight,
        lightOnPrimaryContainer = OnCobaltContainerLight
    ),
    COBALT(
        code = "cobalt",
        labelVi = "Xanh Cobalt",
        labelEn = "Royal Cobalt",
        swatchColor = Color(0xFF448AFF),
        darkPrimary = Color(0xFF64B5F6),
        darkOnPrimary = Color(0xFF001C38),
        darkPrimaryContainer = Color(0xFF0D3B66),
        darkOnPrimaryContainer = Color(0xFFD6E4FF),
        lightPrimary = Color(0xFF1D4ED8),
        lightPrimaryContainer = Color(0xFFDBEAFE),
        lightOnPrimaryContainer = Color(0xFF1E3A8A)
    ),
    EMERALD(
        code = "emerald",
        labelVi = "Xanh Ngọc",
        labelEn = "Emerald Speed",
        swatchColor = Color(0xFF00E676),
        darkPrimary = Color(0xFF00E676),
        darkOnPrimary = Color(0xFF00210E),
        darkPrimaryContainer = Color(0xFF004D26),
        darkOnPrimaryContainer = Color(0xFFB9F6CA),
        lightPrimary = Color(0xFF047857),
        lightPrimaryContainer = Color(0xFFD1FAE5),
        lightOnPrimaryContainer = Color(0xFF064E3B)
    ),
    AMBER(
        code = "amber",
        labelVi = "Vàng Hổ Phách",
        labelEn = "Sunset Amber",
        swatchColor = Color(0xFFFFB300),
        darkPrimary = Color(0xFFFFCA28),
        darkOnPrimary = Color(0xFF281900),
        darkPrimaryContainer = Color(0xFF4A3000),
        darkOnPrimaryContainer = Color(0xFFFFE082),
        lightPrimary = Color(0xFFB45309),
        lightPrimaryContainer = Color(0xFFFEF3C7),
        lightOnPrimaryContainer = Color(0xFF78350F)
    ),
    VIOLET(
        code = "violet",
        labelVi = "Tím Neon",
        labelEn = "Neon Violet",
        swatchColor = Color(0xFFB388FF),
        darkPrimary = Color(0xFFB388FF),
        darkOnPrimary = Color(0xFF22005D),
        darkPrimaryContainer = Color(0xFF3E1E78),
        darkOnPrimaryContainer = Color(0xFFEDE7F6),
        lightPrimary = Color(0xFF6D28D9),
        lightPrimaryContainer = Color(0xFFEDE9FE),
        lightOnPrimaryContainer = Color(0xFF4C1D95)
    );

    companion object {
        fun fromCode(code: String): AccentThemePreset =
            entries.firstOrNull { it.code == code } ?: CYAN
    }
}

private fun darkSchemeFor(preset: AccentThemePreset) = darkColorScheme(
    primary = preset.darkPrimary,
    onPrimary = preset.darkOnPrimary,
    primaryContainer = preset.darkPrimaryContainer,
    onPrimaryContainer = preset.darkOnPrimaryContainer,
    secondary = AmberAccent,
    onSecondary = Color(0xFF281900),
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = OnAmberContainerDark,
    tertiary = EmeraldSuccess,
    onTertiary = Color(0xFF00210E),
    background = ObsidianBg,
    onBackground = Color(0xFFE6EDF3),
    surface = GraphiteSurface,
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = GraphiteVariant,
    onSurfaceVariant = Color(0xFF8B949E),
    outline = BorderStrokeDark,
    error = CoralError,
    onError = Color(0xFF410002)
)

private fun lightSchemeFor(preset: AccentThemePreset) = lightColorScheme(
    primary = preset.lightPrimary,
    onPrimary = Color.White,
    primaryContainer = preset.lightPrimaryContainer,
    onPrimaryContainer = preset.lightOnPrimaryContainer,
    secondary = AmberLight,
    onSecondary = Color.White,
    secondaryContainer = AmberContainerLight,
    onSecondaryContainer = Color(0xFF2D1900),
    tertiary = Color(0xFF00874B),
    onTertiary = Color.White,
    background = FrostBg,
    onBackground = Color(0xFF1F2328),
    surface = CrispWhite,
    onSurface = Color(0xFF1F2328),
    surfaceVariant = MistVariant,
    onSurfaceVariant = Color(0xFF57606A),
    outline = Color(0xFFD0D7DE),
    error = Color(0xFFCF222E),
    onError = Color.White
)

private val RubikShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RubikMasterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentTheme: String = "cyan",
    content: @Composable () -> Unit
) {
    val preset = AccentThemePreset.fromCode(accentTheme)
    val colorScheme = if (darkTheme) darkSchemeFor(preset) else lightSchemeFor(preset)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RubikTypography,
        shapes = RubikShapes,
        content = content
    )
}
