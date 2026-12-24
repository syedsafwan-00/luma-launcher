package com.luma.launcher.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.drawable.Drawable
import android.os.Build
import com.luma.launcher.storage.HomeWidgetDao
import com.luma.launcher.storage.HomeWidgetEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

enum class WidgetCategory(val label: String) {
    ALL("All"),
    CLOCK("Clock"),
    CALENDAR("Calendar"),
    WEATHER("Weather"),
    MUSIC("Music"),
    BATTERY("Battery"),
    OTHER("Other")
}

data class AvailableAndroidWidget(
    val info: AppWidgetProviderInfo,
    val label: String,
    val appLabel: String,
    val category: WidgetCategory,
    val packageName: String,
    val minWidthDp: Int,
    val minHeightDp: Int,
    val previewDrawable: Drawable?
)

data class BuiltInWidgetOption(
    val kind: String,
    val title: String,
    val description: String,
    val category: WidgetCategory,
    val defaultHeightDp: Int
)

class WidgetRepository(
    private val context: Context,
    private val widgetDao: HomeWidgetDao
) {
    private val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)

    val widgetsFlow: Flow<List<HomeWidgetEntity>> = widgetDao.observeAll()

    val builtInOptions = listOf(
        BuiltInWidgetOption(
            kind = HomeWidgetEntity.KIND_BUILTIN_CLOCK,
            title = "LUMA Minimal Clock",
            description = "Clean live digital clock & date card",
            category = WidgetCategory.CLOCK,
            defaultHeightDp = 128
        ),
        BuiltInWidgetOption(
            kind = HomeWidgetEntity.KIND_BUILTIN_CALENDAR,
            title = "LUMA Month Calendar",
            description = "Current month grid highlighting today",
            category = WidgetCategory.CALENDAR,
            defaultHeightDp = 264
        ),
        BuiltInWidgetOption(
            kind = HomeWidgetEntity.KIND_BUILTIN_BATTERY,
            title = "LUMA Battery",
            description = "Live battery level, status & temperature",
            category = WidgetCategory.BATTERY,
            defaultHeightDp = 112
        ),
        BuiltInWidgetOption(
            kind = HomeWidgetEntity.KIND_BUILTIN_MEDIA,
            title = "LUMA Media Controls",
            description = "Playback buttons dispatched to active media app",
            category = WidgetCategory.MUSIC,
            defaultHeightDp = 112
        ),
        BuiltInWidgetOption(
            kind = HomeWidgetEntity.KIND_BUILTIN_WEATHER_NOTE,
            title = "LUMA Local Weather Note",
            description = "Offline personal city & weather status card",
            category = WidgetCategory.WEATHER,
            defaultHeightDp = 108
        )
    )

    suspend fun loadAvailableAndroidWidgets(): List<AvailableAndroidWidget> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
            val providers = runCatching { appWidgetManager.installedProviders }.getOrDefault(emptyList())

            providers.mapNotNull { info ->
                try {
                    val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                        ?: info.provider.shortClassName
                    val appInfo = pm.getApplicationInfo(info.provider.packageName, 0)
                    val appLabel = pm.getApplicationLabel(appInfo).toString()
                    val preview = runCatching {
                        info.loadPreviewImage(context, context.resources.displayMetrics.densityDpi)
                            ?: info.loadIcon(context, context.resources.displayMetrics.densityDpi)
                    }.getOrNull()
                    val minW = (info.minWidth / density).toInt().coerceAtLeast(80)
                    val minH = (info.minHeight / density).toInt().coerceAtLeast(60)
                    val cat = categorize(label, appLabel, info.provider.packageName)

                    AvailableAndroidWidget(
                        info = info,
                        label = label,
                        appLabel = appLabel,
                        category = cat,
                        packageName = info.provider.packageName,
                        minWidthDp = minW,
                        minHeightDp = minH,
                        previewDrawable = preview
                    )
                } catch (_: Throwable) {
                    null
                }
            }.sortedWith(compareBy({ it.category.ordinal }, { it.appLabel.lowercase() }, { it.label.lowercase() }))
        }

    fun getProviderInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
    }

    fun canBindWidget(appWidgetId: Int, info: AppWidgetProviderInfo): Boolean {
        return runCatching { appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, info.provider) }
            .getOrDefault(false)
    }

    suspend fun addBuiltInWidget(option: BuiltInWidgetOption, pageIndex: Int = 0) {
        val current = widgetDao.getAll().filter { it.pageIndex == pageIndex }
        val nextOrder = (current.maxOfOrNull { it.sortOrder } ?: -1) + 1
        widgetDao.insert(
            HomeWidgetEntity(
                kind = option.kind,
                appWidgetId = -1,
                label = option.title,
                pageIndex = pageIndex,
                sortOrder = nextOrder,
                heightDp = option.defaultHeightDp,
                columnSpan = 2
            )
        )
    }

    suspend fun addNativeWidget(appWidgetId: Int, info: AppWidgetProviderInfo, pageIndex: Int = 0) {
        val pm = context.packageManager
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(info.provider.shortClassName)
        val heightDp = (info.minHeight / density).toInt().coerceIn(88, 360)
        val current = widgetDao.getAll().filter { it.pageIndex == pageIndex }
        val nextOrder = (current.maxOfOrNull { it.sortOrder } ?: -1) + 1
        widgetDao.insert(
            HomeWidgetEntity(
                kind = HomeWidgetEntity.KIND_APP_WIDGET,
                appWidgetId = appWidgetId,
                providerComponent = info.provider.flattenToString(),
                label = label,
                pageIndex = pageIndex,
                sortOrder = nextOrder,
                heightDp = heightDp,
                columnSpan = 2
            )
        )
    }

    suspend fun updateWidget(entity: HomeWidgetEntity) {
        widgetDao.update(entity)
    }

    suspend fun removeWidget(entity: HomeWidgetEntity, widgetHost: LumaAppWidgetHost) {
        if (entity.kind == HomeWidgetEntity.KIND_APP_WIDGET && entity.appWidgetId != -1) {
            runCatching { widgetHost.deleteAppWidgetId(entity.appWidgetId) }
        }
        widgetDao.deleteById(entity.id)
    }

    suspend fun ensureDefaultBuiltInWidgets() {
        if (widgetDao.getAll().isEmpty()) {
            widgetDao.insert(
                HomeWidgetEntity(
                    kind = HomeWidgetEntity.KIND_BUILTIN_BATTERY,
                    label = "LUMA Battery",
                    pageIndex = 0,
                    sortOrder = 0,
                    heightDp = 108,
                    columnSpan = 2
                )
            )
            widgetDao.insert(
                HomeWidgetEntity(
                    kind = HomeWidgetEntity.KIND_BUILTIN_CALENDAR,
                    label = "LUMA Month Calendar",
                    pageIndex = 1,
                    sortOrder = 0,
                    heightDp = 264,
                    columnSpan = 2
                )
            )
            widgetDao.insert(
                HomeWidgetEntity(
                    kind = HomeWidgetEntity.KIND_BUILTIN_MEDIA,
                    label = "LUMA Media Controls",
                    pageIndex = 1,
                    sortOrder = 1,
                    heightDp = 108,
                    columnSpan = 2
                )
            )
        }
    }

    private fun categorize(label: String, appLabel: String, pkg: String): WidgetCategory {
        val hay = "$label $appLabel $pkg".lowercase()
        return when {
            hay.contains("clock") || hay.contains("alarm") || hay.contains("time") -> WidgetCategory.CLOCK
            hay.contains("calendar") || hay.contains("agenda") || hay.contains("event") -> WidgetCategory.CALENDAR
            hay.contains("weather") || hay.contains("forecast") -> WidgetCategory.WEATHER
            hay.contains("music") || hay.contains("spotify") || hay.contains("media") || hay.contains("player") || hay.contains("audio") -> WidgetCategory.MUSIC
            hay.contains("battery") || hay.contains("power") || hay.contains("charge") -> WidgetCategory.BATTERY
            else -> WidgetCategory.OTHER
        }
    }
}
