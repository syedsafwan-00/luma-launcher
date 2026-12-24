package com.luma.launcher.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Process
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Queries real Android app shortcuts via LauncherApps when LUMA holds the
 * default HOME launcher role (hasShortcutHostPermission).
 */
object ShortcutHelper {

    fun canQueryShortcuts(context: Context): Boolean {
        val la = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return false
        return runCatching { la.hasShortcutHostPermission() }.getOrDefault(false)
    }

    suspend fun getShortcutsForPackage(
        context: Context,
        packageName: String,
        appLabel: String
    ): List<AppShortcutItem> = withContext(Dispatchers.IO) {
        val la = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return@withContext emptyList()
        if (!runCatching { la.hasShortcutHostPermission() }.getOrDefault(false)) {
            return@withContext emptyList()
        }

        val query = LauncherApps.ShortcutQuery().apply {
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
            setPackage(packageName)
        }
        val infos: List<ShortcutInfo> = runCatching {
            la.getShortcuts(query, Process.myUserHandle()).orEmpty()
        }.getOrDefault(emptyList())

        infos.take(6).map { info ->
            val drawable = runCatching {
                la.getShortcutIconDrawable(info, context.resources.displayMetrics.densityDpi)
            }.getOrNull()
            AppShortcutItem(
                id = info.id,
                packageName = packageName,
                label = info.shortLabel?.toString() ?: info.longLabel?.toString() ?: info.id,
                longLabel = info.longLabel?.toString() ?: info.shortLabel?.toString() ?: info.id,
                appLabel = appLabel,
                iconBitmap = drawable?.let { toBitmap(it, 72) }
            )
        }
    }

    suspend fun getAllShortcuts(
        context: Context,
        apps: List<AppInfo>,
        maxApps: Int = 30
    ): List<AppShortcutItem> = withContext(Dispatchers.IO) {
        if (!canQueryShortcuts(context)) return@withContext emptyList()
        val results = mutableListOf<AppShortcutItem>()
        for (app in apps.take(maxApps)) {
            results.addAll(getShortcutsForPackage(context, app.packageName, app.label))
        }
        results
    }

    fun launchShortcut(context: Context, shortcut: AppShortcutItem): Boolean {
        val la = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return false
        return runCatching {
            la.startShortcut(shortcut.packageName, shortcut.id, null, null, Process.myUserHandle())
            true
        }.getOrDefault(false)
    }

    private fun toBitmap(drawable: Drawable, size: Int): Bitmap {
        val bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bm)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bm
    }
}
