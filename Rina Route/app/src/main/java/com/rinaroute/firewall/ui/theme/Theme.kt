package com.rinaroute.firewall.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Design tokens ported 1:1 from the "Rina Router — Obsidian & Emerald" HTML
 * prototype. Screens read these through [rinaColors] instead of reaching into
 * MaterialTheme so hairline borders, glass surfaces and soft accent chips stay
 * pixel-faithful in both themes.
 */
@Immutable
data class RinaColors(
    val canvas: Color,
    val surface: Color,
    val elevated: Color,
    val subtle: Color,
    val hairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val glass: Color,
    val emerald: Color,
    val rose: Color,
    val sky: Color,
    val emeraldSoft: Color,
    val roseSoft: Color,
    val skySoft: Color,
    val isDark: Boolean
)

private val ObsidianColors = RinaColors(
    canvas = ObsidianCanvas,
    surface = ObsidianSurface,
    elevated = ObsidianElevated,
    subtle = ObsidianSubtle,
    hairline = ObsidianHairline,
    textPrimary = ObsidianTextPrimary,
    textSecondary = ObsidianTextSecondary,
    glass = ObsidianGlass,
    emerald = Emerald500,
    rose = Rose500,
    sky = Sky500,
    emeraldSoft = EmeraldSoftDark,
    roseSoft = RoseSoftDark,
    skySoft = SkySoftDark,
    isDark = true
)

private val EmeraldLightColors = RinaColors(
    canvas = EmeraldLightCanvas,
    surface = EmeraldLightSurface,
    elevated = EmeraldLightElevated,
    subtle = EmeraldLightElevated,
    hairline = EmeraldLightBorder,
    textPrimary = EmeraldLightInk,
    textSecondary = EmeraldLightMuted,
    glass = EmeraldLightGlass,
    emerald = Emerald600,
    rose = Rose600,
    sky = Sky500,
    emeraldSoft = EmeraldSoftLight,
    roseSoft = RoseSoftLight,
    skySoft = SkySoftLight,
    isDark = false
)

val LocalRinaColors = staticCompositionLocalOf { ObsidianColors }

@Composable
fun rinaColors(): RinaColors = LocalRinaColors.current

private val ObsidianScheme = darkColorScheme(
    primary = Emerald500,
    onPrimary = Color.White,
    secondary = Teal600,
    background = ObsidianCanvas,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = ObsidianTextSecondary,
    outline = ObsidianHairline,
    error = Rose500
)

private val EmeraldLightScheme = lightColorScheme(
    primary = Emerald600,
    onPrimary = Color.White,
    secondary = Teal600,
    background = EmeraldLightCanvas,
    onBackground = EmeraldLightInk,
    surface = EmeraldLightSurface,
    onSurface = EmeraldLightInk,
    surfaceVariant = EmeraldLightElevated,
    onSurfaceVariant = EmeraldLightMuted,
    outline = EmeraldLightBorder,
    error = Rose600
)

@Composable
fun RinaRouteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val rinaColors = if (darkTheme) ObsidianColors else EmeraldLightColors

    CompositionLocalProvider(LocalRinaColors provides rinaColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) ObsidianScheme else EmeraldLightScheme,
            content = content
        )
    }
}
