package com.luma.launcher.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

/**
 * Queries real installed launchable applications from Android PackageManager / LauncherApps
 * and caches rendered app icon bitmaps in an LRU memory cache for smooth 60–120fps scrolling.
 */
class AppRepository(
    private val context: Context,
    private val iconPackManager: IconPackManager
) {
    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps: StateFlow<List<AppInfo>> = _installedApps.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val iconCache = object : LruCache<String, Bitmap>(280) {}
    private var currentIconPackKey: String = ""

    suspend fun refreshApps(iconPackPackage: String? = null) = withContext(Dispatchers.IO) {
        val packKey = iconPackPackage.orEmpty()
        if (packKey != currentIconPackKey) {
            iconCache.evictAll()
            currentIconPackKey = packKey
        }
        iconPackManager.loadIconPack(iconPackPackage)

        val pm = context.packageManager
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val results = linkedMapOf<String, AppInfo>()

        val userActivities = runCatching {
            launcherApps?.getActivityList(null, Process.myUserHandle()).orEmpty()
        }.getOrDefault(emptyList())

        if (userActivities.isNotEmpty()) {
            for (activity in userActivities) {
                val component = activity.componentName
                if (component.packageName == context.packageName) continue
                val key = "${component.packageName}/${component.className}"
                val label = activity.label?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                    ?: component.packageName
                val isSystem = (activity.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                results[key] = AppInfo(
                    label = label,
                    packageName = component.packageName,
                    className = component.className,
                    componentName = component,
                    componentKey = key,
                    firstLetter = normalizeSectionLetter(label),
                    isSystemApp = isSystem
                )
            }
        } else {
            val mainIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }
            for (info in resolved) {
                val pkg = info.activityInfo.packageName
                val cls = info.activityInfo.name
                if (pkg == context.packageName) continue
                val component = ComponentName(pkg, cls)
                val key = "$pkg/$cls"
                val label = info.loadLabel(pm).toString().trim().ifEmpty { pkg }
                val isSystem = (info.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                results[key] = AppInfo(
                    label = label,
                    packageName = pkg,
                    className = cls,
                    componentName = component,
                    componentKey = key,
                    firstLetter = normalizeSectionLetter(label),
                    isSystemApp = isSystem
                )
            }
        }

        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }
        val sorted = results.values.sortedWith { a, b -> collator.compare(a.label, b.label) }
        _installedApps.value = sorted
        _isLoading.value = false
    }

    fun clearIconCache() {
        iconCache.evictAll()
    }

    suspend fun loadIconBitmap(app: AppInfo, sizePx: Int = 144): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "${app.componentKey}@$currentIconPackKey"
        iconCache.get(cacheKey)?.let { return@withContext it }

        val drawable: Drawable = iconPackManager.getIconForComponent(app.componentName)
            ?: runCatching {
                context.packageManager.getActivityIcon(app.componentName)
            }.getOrNull()
            ?: runCatching {
                context.packageManager.getApplicationIcon(app.packageName)
            }.getOrNull()
            ?: return@withContext null

        val bitmap = drawableToBitmap(drawable, sizePx.coerceIn(72, 192))
        iconCache.put(cacheKey, bitmap)
        bitmap
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun normalizeSectionLetter(label: String): Char {
        val first = label.trim().firstOrNull()?.uppercaseChar() ?: '#'
        return if (first in 'A'..'Z') first else '#'
    }
}
