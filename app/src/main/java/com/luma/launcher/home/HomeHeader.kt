package com.luma.launcher.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luma.launcher.storage.LumaSettings
import com.luma.launcher.themes.LocalLumaColors
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeClockHeader(
    settings: LumaSettings,
    onOpenSettings: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLumaColors.current
    var now by remember { mutableStateOf(LocalTime.now()) }
    var today by remember { mutableStateOf(LocalDate.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            today = LocalDate.now()
            val delayMs = (60 - now.second).coerceAtLeast(1) * 1000L
            delay(delayMs)
        }
    }

    val timeFmt = remember(settings.use24HourClock) {
        DateTimeFormatter.ofPattern(
            if (settings.use24HourClock) "HH:mm" else "h:mm",
            Locale.getDefault()
        )
    }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()) }

    val greeting = remember(now.hour, settings.userName) {
        val base = when (now.hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Quiet night"
        }
        if (settings.userName.isNotBlank()) "$base, ${settings.userName.trim()}" else base
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (settings.showGreeting) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.accent
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = now.format(timeFmt),
                    style = MaterialTheme.typography.displayLarge,
                    color = colors.textPrimary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenWidgetPicker) {
                    Icon(
                        imageVector = Icons.Rounded.Widgets,
                        contentDescription = "Add Widget",
                        tint = colors.textSecondary
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "LUMA Settings",
                        tint = colors.textSecondary
                    )
                }
            }
        }

        if (settings.showDate) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = today.format(dateFmt),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary
            )
        }

        if (settings.showWeatherInfo && (settings.weatherCityLabel.isNotBlank() || settings.weatherNoteText.isNotBlank())) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.cardSurface)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Cloud, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                val label = listOf(settings.weatherCityLabel, settings.weatherNoteText)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            }
        }
    }
}

@Composable
fun MinimalSearchBar(
    onOpenSearch: () -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLumaColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.cardSurface)
            .clickable(onClick = onOpenSearch)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = "Search",
            tint = colors.accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = "Search apps & shortcuts…",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.cardSurfaceElevated)
                .clickable(onClick = onOpenDrawer)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Apps, contentDescription = "App Drawer", tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Apps",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary
                )
            }
        }
    }
}
