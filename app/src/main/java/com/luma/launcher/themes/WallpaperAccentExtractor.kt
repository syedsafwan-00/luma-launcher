package com.luma.launcher.themes

import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import androidx.compose.ui.graphics.Color

/**
 * Extracts a subtle accent colour from the user's active system wallpaper
 * using native WallpaperManager.getWallpaperColors (API 27+) without requiring
 * storage permissions. Falls back gracefully if blocked by the OEM.
 */
object WallpaperAccentExtractor {
    fun extractPrimaryAccent(context: Context): Color? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
        return try {
            val wm = WallpaperManager.getInstance(context)
            val colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) ?: return null
            val primary = colors.primaryColor
            Color(primary.red(), primary.green(), primary.blue(), 1f)
        } catch (_: Throwable) {
            null
        }
    }
}
