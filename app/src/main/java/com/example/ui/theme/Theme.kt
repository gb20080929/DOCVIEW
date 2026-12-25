package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalIsDarkTheme = compositionLocalOf { false }

private val DocVaultDarkColorScheme = darkColorScheme(
    primary = NightPrimary,
    onPrimary = NightOnPrimary,
    primaryContainer = NightPrimaryContainer,
    onPrimaryContainer = Color(0xFFE3F1FF),
    secondary = VaultGoldDark,
    onSecondary = Color(0xFF2B1900),
    secondaryContainer = Color(0xFF3A2C16),
    onSecondaryContainer = Color(0xFFFFD591),
    tertiary = Color(0xFF30D158),
    background = IosSystemBackground,
    onBackground = NightTextPrimary,
    surface = IosSecondarySystemBackground,
    onSurface = NightTextPrimary,
    surfaceVariant = IosTertiarySystemBackground,
    onSurfaceVariant = NightTextSecondary,
    surfaceContainerLowest = IosSystemGroupedBackground,
    surfaceContainerLow = IosSecondarySystemGroupedBackground,
    surfaceContainer = IosSecondarySystemBackground,
    surfaceContainerHigh = IosTertiarySystemBackground,
    surfaceContainerHighest = IosTertiarySystemGroupedBackground,
    outline = IosSeparatorDark,
    outlineVariant = Color(0x4DFFFFFF),
    error = Color(0xFFFF453A),
    errorContainer = Color(0xFF5E1B16),
)

private val DocVaultLightColorScheme = lightColorScheme(
    primary = Color(0xFF0A66D6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF072B5E),
    secondary = Color(0xFFC47A16),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF0D5),
    onSecondaryContainer = Color(0xFF6B3E00),
    tertiary = Color(0xFF137A52),
    background = Color.Transparent,
    onBackground = Color(0xFF101828),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF101828),
    surfaceVariant = Color(0xFFEEF3FA),
    onSurfaceVariant = Color(0xFF4B5B73),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F8FD),
    surfaceContainer = Color(0xFFECF2FA),
    surfaceContainerHigh = Color(0xFFE2EBF7),
    surfaceContainerHighest = Color(0xFFD7E3F4),
    outline = Color(0x281E3A5F),
    outlineVariant = Color(0x1A1E3A5F),
    error = Color(0xFFC62828),
    errorContainer = Color(0xFFFFE5E5),
)

val DocVaultShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

enum class AppThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun DocVaultTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DocVaultDarkColorScheme else DocVaultLightColorScheme,
            typography = DocVaultTypography,
            shapes = DocVaultShapes,
            content = content,
        )
    }
}
