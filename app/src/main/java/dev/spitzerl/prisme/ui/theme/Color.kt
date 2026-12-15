package dev.spitzerl.prisme.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal val Ink = Color(0xFF0B0F0D)
internal val Paper = Color(0xFFF6FBF5)
internal val Mint = Color(0xFF9BE8C4)
internal val Amber = Color(0xFFFFD39A)
internal val Violet = Color(0xFFC9C1FF)

val DarkColors = darkColorScheme(
    primary = Mint,
    onPrimary = Color(0xFF063824),
    primaryContainer = Color(0xFF1E5C43),
    onPrimaryContainer = Color(0xFFC7FFE0),
    inversePrimary = Color(0xFF156B4C),
    secondary = Amber,
    onSecondary = Color(0xFF4A2800),
    secondaryContainer = Color(0xFF5C3B12),
    onSecondaryContainer = Color(0xFFFFE2BD),
    tertiary = Violet,
    onTertiary = Color(0xFF2D2360),
    tertiaryContainer = Color(0xFF443A78),
    onTertiaryContainer = Color(0xFFE7E0FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Ink,
    onBackground = Color(0xFFE3EAE3),
    surface = Ink,
    onSurface = Color(0xFFE3EAE3),
    surfaceVariant = Color(0xFF28322C),
    onSurfaceVariant = Color(0xFFBACBBF),
    outline = Color(0xFF84968B),
    outlineVariant = Color(0xFF3C4A42),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFDCE5DE),
    inverseOnSurface = Color(0xFF29322C),
    surfaceDim = Color(0xFF0B0F0D),
    surfaceBright = Color(0xFF313B35),
    surfaceContainerLowest = Color(0xFF070A08),
    surfaceContainerLow = Color(0xFF111713),
    surfaceContainer = Color(0xFF151D18),
    surfaceContainerHigh = Color(0xFF1A241E),
    surfaceContainerHighest = Color(0xFF202C25),
)

val LightColors = lightColorScheme(
    primary = Color(0xFF156B4C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA8F2CE),
    onPrimaryContainer = Color(0xFF002114),
    inversePrimary = Mint,
    secondary = Color(0xFF7A5315),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDDB1),
    onSecondaryContainer = Color(0xFF2B1800),
    tertiary = Color(0xFF5E5698),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE5DEFF),
    onTertiaryContainer = Color(0xFF1B124B),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Paper,
    onBackground = Color(0xFF171D19),
    surface = Paper,
    onSurface = Color(0xFF171D19),
    surfaceVariant = Color(0xFFDDE7DF),
    onSurfaceVariant = Color(0xFF414B44),
    outline = Color(0xFF717B74),
    outlineVariant = Color(0xFFC0CBC2),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF2C322D),
    inverseOnSurface = Color(0xFFEDF2EC),
    surfaceDim = Color(0xFFD6DCD5),
    surfaceBright = Paper,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF4EE),
    surfaceContainer = Color(0xFFE9EFE8),
    surfaceContainerHigh = Color(0xFFE3E9E2),
    surfaceContainerHighest = Color(0xFFDDE3DC),
)
