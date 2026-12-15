package com.rinaroute.firewall.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * In-app Obsidian/Emerald theme toggle (template header button). Starts out
 * following the system setting, then the user can flip it at will.
 */
object ThemeController {
    var isDark by mutableStateOf(true)
        private set

    private var initialized = false

    fun initialize(systemDark: Boolean) {
        if (!initialized) {
            isDark = systemDark
            initialized = true
        }
    }

    fun toggle() {
        isDark = !isDark
    }
}

private val ObsidianColorScheme = darkColorScheme(
    primary = Emerald500,
    secondary = Teal600,
    background = ObsidianCanvas,
    surface = ObsidianSurface,
    surfaceVariant = ObsidianElevated,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianElevated,
    outline = ObsidianHairline,
    onPrimary = Color.White,
    onBackground = ObsidianTextPrimary,
    onSurface = ObsidianTextPrimary,
    onSurfaceVariant = ObsidianTextSecondary,
    error = Crimson500
)

private val EmeraldColorScheme = lightColorScheme(
    primary = Emerald600,
    secondary = Teal600,
    background = EmeraldLightCanvas,
    surface = EmeraldLightSurface,
    surfaceVariant = EmeraldLightElevated,
    surfaceContainer = EmeraldLightSurface,
    surfaceContainerHigh = EmeraldLightElevated,
    outline = EmeraldLightBorder,
    onPrimary = Color.White,
    onBackground = EmeraldLightInk,
    onSurface = EmeraldLightInk,
    onSurfaceVariant = EmeraldLightMuted,
    error = Crimson600
)

@Composable
fun RinaRouteTheme(
    darkTheme: Boolean = ThemeController.isDark,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ObsidianColorScheme else EmeraldColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
