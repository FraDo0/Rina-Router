package com.rinaroute.firewall.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// Palette ported from UI/rina_router_firewall_prototype.html
// (Obsidian Dark <-> Emerald Light dual theme)
// ---------------------------------------------------------------------------

// ---- Obsidian (Dark) ----
val ObsidianOuter = Color(0xFF05070A)
val ObsidianCanvas = Color(0xFF090B0E)
val ObsidianSurface = Color(0xFF11161D)
val ObsidianElevated = Color(0xFF161C24)
val ObsidianSubtle = Color(0xFF1E2631)
val ObsidianHairline = Color(0x12FFFFFF) // rgba(255,255,255,0.07)
val ObsidianTextPrimary = Color(0xFFF3F6F9)
val ObsidianTextSecondary = Color(0xFF8A94A6)
val ObsidianGlass = Color(0xD211161D) // rgba(17,22,29,0.82)

// ---- Emerald (Light) ----
val EmeraldLightCanvas = Color(0xFFF2F7F5)
val EmeraldLightSurface = Color(0xFFFFFFFF)
val EmeraldLightElevated = Color(0xFFE6F0EC)
val EmeraldLightBorder = Color(0xFFD6E6DF)
val EmeraldLightInk = Color(0xFF0A1F18)
val EmeraldLightMuted = Color(0xFF4A635A)
val EmeraldLightGlass = Color(0xDBFFFFFF) // rgba(255,255,255,0.86)

// ---- Accents (shared across themes; light mode uses deeper 600s) ----
val Emerald500 = Color(0xFF10B981)
val Emerald600 = Color(0xFF059669)
val Teal600 = Color(0xFF0D9488)
val EmeraldSoft = Color(0x2410B981) // 14% emerald
val Crimson500 = Color(0xFFF43F5E)
val Crimson600 = Color(0xFFE11D48)
val CrimsonSoft = Color(0x24F43F5E) // 14% rose
val Sky500 = Color(0xFF0EA5E9)
val SkySoft = Color(0x240EA5E9) // 14% sky

// ---- Legacy aliases (older references elsewhere still resolve) ----
val AccentGreen = Emerald500
val AccentRed = Crimson500
val PrimaryBlue = Emerald500
val PrimaryBlueLight = Emerald600
val DarkBackground = ObsidianCanvas
val DarkSurface = ObsidianSurface
val DarkSurfaceVariant = ObsidianElevated
val TextPrimary = ObsidianTextPrimary
val TextSecondary = ObsidianTextSecondary
val CardBorder = ObsidianHairline
