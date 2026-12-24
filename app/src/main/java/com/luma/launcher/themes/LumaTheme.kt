package com.luma.launcher.themes

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.luma.launcher.animations.AnimationIntensity
import com.luma.launcher.animations.LocalAnimationIntensity

data class LumaExtendedColors(
    val isDark: Boolean,
    val scrimBackground: Color,
    val cardSurface: Color,
    val cardSurfaceElevated: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val subtleBorder: Color,
    val danger: Color,
    val success: Color
)

val LocalLumaColors = staticCompositionLocalOf {
    LumaExtendedColors(
        isDark = true,
        scrimBackground = LumaPalette.Background.copy(alpha = 0.72f),
        cardSurface = LumaPalette.Surface.copy(alpha = 0.90f),
        cardSurfaceElevated = LumaPalette.SurfaceElevated.copy(alpha = 0.94f),
        textPrimary = LumaPalette.PrimaryText,
        textSecondary = LumaPalette.SecondaryText,
        accent = LumaPalette.Accent,
        subtleBorder = LumaPalette.Divider.copy(alpha = 0.65f),
        danger = LumaPalette.Danger,
        success = LumaPalette.Success
    )
}

private val LumaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LumaTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    useDynamicColors: Boolean = false,
    useWallpaperAccent: Boolean = false,
    fontChoice: FontChoice = FontChoice.SYSTEM,
    animationIntensity: AnimationIntensity = AnimationIntensity.BALANCED,
    wallpaperDimAlpha: Float = 0.62f,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val wallpaperAccent = remember(useWallpaperAccent, darkTheme) {
        if (useWallpaperAccent) WallpaperAccentExtractor.extractPrimaryAccent(context) else null
    }

    val effectiveAccent = wallpaperAccent ?: if (darkTheme) LumaPalette.Accent else LumaPalette.LightAccent

    val colorScheme = when {
        useDynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val base = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (wallpaperAccent != null) base.copy(primary = wallpaperAccent, secondary = wallpaperAccent) else base
        }
        darkTheme -> darkColorScheme(
            primary = effectiveAccent,
            onPrimary = Color(0xFF0E1117),
            primaryContainer = effectiveAccent.copy(alpha = 0.22f),
            onPrimaryContainer = LumaPalette.PrimaryText,
            secondary = LumaPalette.Accent,
            onSecondary = Color(0xFF0E1117),
            background = LumaPalette.Background,
            onBackground = LumaPalette.PrimaryText,
            surface = LumaPalette.Surface,
            onSurface = LumaPalette.PrimaryText,
            surfaceVariant = LumaPalette.SurfaceElevated,
            onSurfaceVariant = LumaPalette.SecondaryText,
            outline = LumaPalette.Divider,
            error = LumaPalette.Danger
        )
        else -> lightColorScheme(
            primary = effectiveAccent,
            onPrimary = Color.White,
            primaryContainer = effectiveAccent.copy(alpha = 0.16f),
            onPrimaryContainer = LumaPalette.LightPrimaryText,
            secondary = LumaPalette.LightAccent,
            onSecondary = Color.White,
            background = LumaPalette.LightBackground,
            onBackground = LumaPalette.LightPrimaryText,
            surface = LumaPalette.LightSurface,
            onSurface = LumaPalette.LightPrimaryText,
            surfaceVariant = LumaPalette.LightSurfaceElevated,
            onSurfaceVariant = LumaPalette.LightSecondaryText,
            outline = LumaPalette.LightDivider,
            error = LumaPalette.Danger
        )
    }

    val extended = LumaExtendedColors(
        isDark = darkTheme,
        scrimBackground = (if (darkTheme) LumaPalette.Background else LumaPalette.LightBackground)
            .copy(alpha = wallpaperDimAlpha.coerceIn(0.18f, 0.96f)),
        cardSurface = (if (darkTheme) colorScheme.surface else colorScheme.surface).copy(alpha = if (darkTheme) 0.88f else 0.92f),
        cardSurfaceElevated = colorScheme.surfaceVariant.copy(alpha = if (darkTheme) 0.94f else 0.96f),
        textPrimary = colorScheme.onSurface,
        textSecondary = colorScheme.onSurfaceVariant,
        accent = colorScheme.primary,
        subtleBorder = colorScheme.outline.copy(alpha = if (darkTheme) 0.65f else 0.8f),
        danger = LumaPalette.Danger,
        success = LumaPalette.Success
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.setDecorFitsSystemWindows(window, false)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                @Suppress("DEPRECATION")
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            val insets = WindowCompat.getInsetsController(window, view)
            insets.isAppearanceLightStatusBars = !darkTheme
            insets.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalLumaColors provides extended,
        LocalAnimationIntensity provides animationIntensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = lumaTypography(fontChoice),
            shapes = LumaShapes,
            content = content
        )
    }
}
