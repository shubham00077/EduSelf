package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudyShelfLightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = CrispCardWhite,
    primaryContainer = RoyalBlueContainer,
    onPrimaryContainer = PrimaryNavy,
    secondary = PrimaryNavy,
    onSecondary = CrispCardWhite,
    secondaryContainer = WarmIvoryVariant,
    onSecondaryContainer = PrimaryNavy,
    tertiary = AcademicGold,
    onTertiary = PrimaryNavy,
    tertiaryContainer = AcademicGoldContainer,
    onTertiaryContainer = PrimaryNavy,
    background = PaperWhite,
    onBackground = InkDark,
    surface = CrispCardWhite,
    onSurface = InkDark,
    surfaceVariant = WarmIvoryVariant,
    onSurfaceVariant = InkMuted,
    outline = OutlineLight,
    error = CrimsonError,
    onError = CrispCardWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonError
)

private val StudyShelfDarkColorScheme = darkColorScheme(
    primary = RoyalBlueLight,
    onPrimary = PrimaryNavy,
    primaryContainer = PrimaryNavyContainer,
    onPrimaryContainer = IvoryText,
    secondary = AcademicGold,
    onSecondary = PrimaryNavy,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = IvoryText,
    tertiary = AcademicGold,
    onTertiary = PrimaryNavy,
    tertiaryContainer = PrimaryNavyContainer,
    onTertiaryContainer = AcademicGold,
    background = DarkBackground,
    onBackground = IvoryText,
    surface = DarkSurface,
    onSurface = IvoryText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = OutlineDark,
    error = CrimsonError,
    onError = CrispCardWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonError
)

val StudyShelfShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun StudyShelfTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudyShelfDarkColorScheme else StudyShelfLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StudyShelfTypography,
        shapes = StudyShelfShapes,
        content = content
    )
}
