package com.luma.launcher.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.luma.launcher.storage.HomeWidgetEntity
import com.luma.launcher.themes.LocalLumaColors
import com.luma.launcher.ui.components.LumaCard
import com.luma.launcher.ui.components.SectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerSheet(
    widgetRepository: WidgetRepository,
    targetPage: Int,
    onDismiss: () -> Unit,
    onAddBuiltIn: (BuiltInWidgetOption) -> Unit,
    onAddAndroidWidget: (AvailableAndroidWidget) -> Unit
) {
    val colors = LocalLumaColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf(WidgetCategory.ALL) }
    var androidWidgets by remember { mutableStateOf<List<AvailableAndroidWidget>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        androidWidgets = widgetRepository.loadAvailableAndroidWidgets()
        isLoading = false
    }

    val filteredBuiltIns = widgetRepository.builtInOptions.filter {
        selectedCategory == WidgetCategory.ALL || it.category == selectedCategory
    }
    val filteredAndroid = androidWidgets.filter {
        selectedCategory == WidgetCategory.ALL || it.category == selectedCategory
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurface.copy(alpha = 0.98f),
        contentColor = colors.textPrimary,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = "Add Widget",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Adding to ${if (targetPage == 0) "Home" else "Widget Page"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accent,
                            selectedLabelColor = Color(0xFF0E1117),
                            containerColor = colors.cardSurfaceElevated,
                            labelColor = colors.textSecondary
                        )
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = navBarBottom + 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filteredBuiltIns.isNotEmpty()) {
                    item { SectionHeader("LUMA Built-In Widgets") }
                    items(filteredBuiltIns, key = { it.kind }) { opt ->
                        val icon = when (opt.kind) {
                            HomeWidgetEntity.KIND_BUILTIN_CLOCK -> Icons.Rounded.Schedule
                            HomeWidgetEntity.KIND_BUILTIN_CALENDAR -> Icons.Rounded.CalendarMonth
                            HomeWidgetEntity.KIND_BUILTIN_BATTERY -> Icons.Rounded.BatteryStd
                            HomeWidgetEntity.KIND_BUILTIN_MEDIA -> Icons.Rounded.MusicNote
                            HomeWidgetEntity.KIND_BUILTIN_WEATHER_NOTE -> Icons.Rounded.Cloud
                            else -> Icons.Rounded.Widgets
                        }
                        LumaCard(
                            cornerRadius = 20.dp,
                            containerColor = colors.cardSurfaceElevated,
                            onClick = { onAddBuiltIn(opt) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = colors.accent)
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(opt.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text(opt.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                Icon(Icons.Rounded.Add, contentDescription = "Add", tint = colors.accent)
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        if (isLoading) "Loading Android Widgets…" else "Android & Third-Party Widgets (${filteredAndroid.size})"
                    )
                }

                if (!isLoading && filteredAndroid.isEmpty()) {
                    item {
                        Text(
                            text = "No matching Android widgets found in this category.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                        )
                    }
                }

                items(filteredAndroid, key = { it.info.provider.flattenToString() }) { widget ->
                    val previewBitmap = remember(widget.info.provider) {
                        widget.previewDrawable?.let { drawableToSmallBitmap(it, 112) }
                    }
                    LumaCard(
                        cornerRadius = 20.dp,
                        containerColor = colors.cardSurfaceElevated,
                        onClick = { onAddAndroidWidget(widget) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (previewBitmap != null) {
                                Image(
                                    bitmap = previewBitmap.asImageBitmap(),
                                    contentDescription = widget.label,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.scrimBackground)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Widgets, contentDescription = null, tint = colors.accent)
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(widget.label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(
                                    "${widget.appLabel} • ${widget.minWidthDp}×${widget.minHeightDp}dp",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Icon(Icons.Rounded.Add, contentDescription = "Add", tint = colors.accent)
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

private fun drawableToSmallBitmap(drawable: Drawable, maxSize: Int): Bitmap? {
    return runCatching {
        val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxSize
        val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxSize
        val scale = minOf(maxSize.toFloat() / w, maxSize.toFloat() / h, 1f)
        val outW = (w * scale).toInt().coerceAtLeast(1)
        val outH = (h * scale).toInt().coerceAtLeast(1)
        val bm = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bm)
        drawable.setBounds(0, 0, outW, outH)
        drawable.draw(canvas)
        bm
    }.getOrNull()
}
