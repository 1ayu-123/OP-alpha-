package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.MissionThemeMode

val LocalMissionTheme = compositionLocalOf { MissionThemeMode.RAW_TACTICAL }

private val TacticalDarkColorScheme = darkColorScheme(
    primary = TacticalAmber,
    onPrimary = OnAccentDark,
    primaryContainer = TacticalAmberContainer,
    onPrimaryContainer = TacticalAmber,
    secondary = TerminalEmerald,
    onSecondary = OnAccentDark,
    secondaryContainer = TerminalEmeraldContainer,
    onSecondaryContainer = TerminalEmerald,
    tertiary = ReconCyan,
    onTertiary = OnAccentDark,
    tertiaryContainer = ReconCyanContainer,
    onTertiaryContainer = ReconCyan,
    error = AlertCrimson,
    onError = TextPrimary,
    errorContainer = AlertCrimsonContainer,
    onErrorContainer = AlertCrimson,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = RadarSlate,
    onSurface = TextPrimary,
    surfaceVariant = SlateElevated,
    onSurfaceVariant = TextSecondary,
    outline = SlateBorder,
    outlineVariant = SlateMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = Color(0xFF0E1318),
    surfaceContainer = RadarSlate,
    surfaceContainerHigh = SlateElevated,
    surfaceContainerHighest = SlateMuted
)

private val SpaceMissionColorScheme = darkColorScheme(
    primary = OrbitalCyan,
    onPrimary = SpaceVoidBg,
    primaryContainer = OrbitalCyanContainer,
    onPrimaryContainer = OrbitalCyan,
    secondary = NebulaViolet,
    onSecondary = SpaceVoidBg,
    secondaryContainer = NebulaVioletContainer,
    onSecondaryContainer = NebulaViolet,
    tertiary = TerminalEmerald,
    onTertiary = SpaceVoidBg,
    tertiaryContainer = TerminalEmeraldContainer,
    onTertiaryContainer = TerminalEmerald,
    error = SolarFlareRed,
    onError = StarlightText,
    errorContainer = SolarFlareContainer,
    onErrorContainer = SolarFlareRed,
    background = SpaceVoidBg,
    onBackground = StarlightText,
    surface = SpaceHullSlate,
    onSurface = StarlightText,
    surfaceVariant = SpaceElevated,
    onSurfaceVariant = TelemetryMutedText,
    outline = SpaceBorder,
    outlineVariant = SpaceMuted,
    surfaceContainerLowest = SpaceVoidBg,
    surfaceContainerLow = Color(0xFF070C1E),
    surfaceContainer = SpaceHullSlate,
    surfaceContainerHigh = SpaceElevated,
    surfaceContainerHighest = SpaceMuted
)

private val TacticalShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun OperationAlphaTheme(
    themeMode: MissionThemeMode = MissionThemeMode.RAW_TACTICAL,
    content: @Composable () -> Unit
) {
    val scheme = when (themeMode) {
        MissionThemeMode.RAW_TACTICAL -> TacticalDarkColorScheme
        MissionThemeMode.SPACE_MISSION -> SpaceMissionColorScheme
    }
    CompositionLocalProvider(LocalMissionTheme provides themeMode) {
        MaterialTheme(
            colorScheme = scheme,
            typography = TacticalTypography,
            shapes = TacticalShapes,
            content = content
        )
    }
}
