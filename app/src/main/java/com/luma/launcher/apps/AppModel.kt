package com.luma.launcher.apps

import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.drawable.Drawable

data class AppInfo(
    val label: String,
    val packageName: String,
    val className: String,
    val componentName: ComponentName,
    val componentKey: String,
    val firstLetter: Char,
    val isSystemApp: Boolean = false
)

data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val label: String,
    val longLabel: String,
    val appLabel: String,
    val iconBitmap: Bitmap? = null
)

data class IconPackInfo(
    val packageName: String,
    val label: String
)

data class AppFolderUi(
    val id: Long,
    val name: String,
    val apps: List<AppInfo>
)

data class CachedIcon(
    val drawable: Drawable?
)
