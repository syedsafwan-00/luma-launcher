package com.luma.launcher.widgets

import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.luma.launcher.storage.HomeWidgetEntity
import com.luma.launcher.storage.LumaSettings
import com.luma.launcher.themes.LocalLumaColors
import com.luma.launcher.ui.components.LumaCard

/**
 * Renders either a native Android AppWidgetHostView or a LUMA built-in live widget
 * inside a rounded One UI-style container with optional inline editing controls
 * (resize height, reorder up/down, move page, configure, remove).
 */
@Composable
fun LumaWidgetCard(
    entity: HomeWidgetEntity,
    widgetHost: LumaAppWidgetHost,
    widgetRepository: WidgetRepository,
    settings: LumaSettings,
    isEditing: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMovePage: () -> Unit,
    onResizeHeight: (Int) -> Unit,
    onConfigure: () -> Unit,
    onRemove: () -> Unit,
    onWeatherNoteConfigure: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLumaColors.current
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxWidth()) {
        LumaCard(
            cornerRadius = 26.dp,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isEditing) {
                        Modifier.border(
                            1.5.dp,
                            colors.accent,
                            RoundedCornerShape(26.dp)
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            when (entity.kind) {
                HomeWidgetEntity.KIND_BUILTIN_CLOCK -> {
                    BuiltInClockWidget(use24HourClock = settings.use24HourClock)
                }
                HomeWidgetEntity.KIND_BUILTIN_BATTERY -> {
                    BuiltInBatteryWidget()
                }
                HomeWidgetEntity.KIND_BUILTIN_CALENDAR -> {
                    BuiltInCalendarWidget()
                }
                HomeWidgetEntity.KIND_BUILTIN_MEDIA -> {
                    BuiltInMediaWidget()
                }
                HomeWidgetEntity.KIND_BUILTIN_WEATHER_NOTE -> {
                    BuiltInWeatherNoteWidget(
                        cityLabel = settings.weatherCityLabel,
                        noteText = settings.weatherNoteText,
                        onTapConfigure = onWeatherNoteConfigure
                    )
                }
                HomeWidgetEntity.KIND_APP_WIDGET -> {
                    val info = widgetRepository.getProviderInfo(entity.appWidgetId)
                    if (info == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(entity.heightDp.dp)
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Widget unavailable (${entity.label}). Tap Remove in Edit mode.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(entity.heightDp.dp)
                                .clip(RoundedCornerShape(24.dp))
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    widgetHost.createView(ctx, entity.appWidgetId, info).apply {
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        setAppWidget(entity.appWidgetId, info)
                                        val opts = Bundle().apply {
                                            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, entity.heightDp)
                                            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, entity.heightDp)
                                        }
                                        runCatching { updateAppWidgetOptions(opts) }
                                    }
                                },
                                update = { view ->
                                    val opts = Bundle().apply {
                                        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, entity.heightDp)
                                        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, entity.heightDp)
                                    }
                                    runCatching { view.updateAppWidgetOptions(opts) }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        if (isEditing) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.cardSurfaceElevated,
                border = BorderStroke(0.75.dp, colors.subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onResizeHeight((entity.heightDp - 24).coerceAtLeast(88)) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Shorter", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        }
                        Icon(Icons.Rounded.Height, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${entity.heightDp}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        IconButton(
                            onClick = { onResizeHeight((entity.heightDp + 24).coerceAtMost(420)) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Taller", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (canMoveUp) {
                            IconButton(onClick = onMoveUp, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (canMoveDown) {
                            IconButton(onClick = onMoveDown, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = onMovePage, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Move Page", tint = colors.accent, modifier = Modifier.size(18.dp))
                        }
                        val hasConfigure = entity.kind == HomeWidgetEntity.KIND_APP_WIDGET &&
                            widgetRepository.getProviderInfo(entity.appWidgetId)?.configure != null
                        if (hasConfigure || entity.kind == HomeWidgetEntity.KIND_BUILTIN_WEATHER_NOTE) {
                            IconButton(
                                onClick = {
                                    if (entity.kind == HomeWidgetEntity.KIND_BUILTIN_WEATHER_NOTE) {
                                        onWeatherNoteConfigure()
                                    } else {
                                        onConfigure()
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Configure", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.width(2.dp))
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.danger.copy(alpha = 0.16f))
                                .clickable(onClick = onRemove),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove Widget", tint = colors.danger, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
