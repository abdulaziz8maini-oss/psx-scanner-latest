package com.example.psxscanner.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val PsxDarkColorScheme = darkColorScheme(
    primary = AccentEmerald,
    onPrimary = BgDeep,
    primaryContainer = AccentEmeraldSoft,
    onPrimaryContainer = AccentEmeraldBright,
    secondary = BlueSky,
    onSecondary = BgDeep,
    secondaryContainer = BlueSkySoft,
    onSecondaryContainer = BlueSky,
    tertiary = WarnAmber,
    onTertiary = BgDeep,
    tertiaryContainer = WarnAmberSoft,
    onTertiaryContainer = WarnAmberBright,
    background = BgDeep,
    onBackground = TextPrimary,
    surface = CardDark,
    onSurface = TextPrimary,
    surfaceVariant = CardElevated,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = BgDeep,
    surfaceContainerLow = BgHeader,
    surfaceContainer = CardDark,
    surfaceContainerHigh = CardElevated,
    surfaceContainerHighest = BorderSlate,
    outline = BorderSlate,
    outlineVariant = BorderSlate,
    error = DangerRed,
    onError = TextPrimary,
    errorContainer = DangerRedSoft,
    onErrorContainer = DangerRedBright
)

@Composable
fun PsxScannerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PsxDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
