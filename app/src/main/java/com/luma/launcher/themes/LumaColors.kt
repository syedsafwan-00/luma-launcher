package com.luma.launcher.themes

import androidx.compose.ui.graphics.Color

/**
 * Original LUMA Launcher colour palette.
 */
object LumaPalette {
    val Background = Color(0xFF101114)
    val Surface = Color(0xFF20232B)
    val SurfaceElevated = Color(0xFF2A2E38)
    val SurfaceSubtle = Color(0xFF17191F)
    val PrimaryText = Color(0xFFFFFFFF)
    val SecondaryText = Color(0xFFA5AAB4)
    val Accent = Color(0xFF8B9FBA)
    val AccentDim = Color(0xFF607089)
    val Divider = Color(0xFF2F3440)
    val Danger = Color(0xFFE07A7A)
    val Success = Color(0xFF7FBFA0)

    // Balanced Light Mode palette preserving LUMA's cool slate minimalism
    val LightBackground = Color(0xFFF3F4F6)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceElevated = Color(0xFFE8EBF0)
    val LightPrimaryText = Color(0xFF121418)
    val LightSecondaryText = Color(0xFF5D6472)
    val LightAccent = Color(0xFF4F6788)
    val LightDivider = Color(0xFFDDE1E8)
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class HomeMode(val label: String, val subtitle: String) {
    MINIMALIST("Minimalist", "Clean clock, favourites & vertical app stream"),
    WIDGET_RICH("Widget-Rich", "Rounded widgets alongside quick apps & lists")
}

enum class DrawerLayoutMode(val label: String) {
    LIST("Vertical List"),
    GRID("Grid")
}

enum class FontChoice(val label: String) {
    SYSTEM("System Default"),
    SANS("Clean Sans"),
    SERIF("Editorial Serif"),
    MONO("Minimal Mono")
}
