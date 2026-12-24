package com.luma.launcher.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import android.view.KeyEvent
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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.luma.launcher.themes.LocalLumaColors
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun BuiltInClockWidget(
    use24HourClock: Boolean,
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

    val timeFmt = remember(use24HourClock) {
        DateTimeFormatter.ofPattern(if (use24HourClock) "HH:mm" else "h:mm", Locale.getDefault())
    }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = now.format(timeFmt),
            style = MaterialTheme.typography.displayMedium,
            color = colors.textPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = today.format(dateFmt),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
    }
}

@Composable
fun BuiltInBatteryWidget(modifier: Modifier = Modifier) {
    val colors = LocalLumaColors.current
    val context = LocalContext.current

    var level by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }
    var tempCelsius by remember { mutableStateOf<Float?>(null) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent == null) return
                val rawLevel = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                if (rawLevel >= 0) {
                    level = ((rawLevel * 100f) / scale).toInt().coerceIn(0, 100)
                }
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
                val tempRaw = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
                if (tempRaw != Int.MIN_VALUE) {
                    tempCelsius = tempRaw / 10f
                }
            }
        }
        val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        receiver.onReceive(context, sticky)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    val icon = when {
        isCharging -> Icons.Rounded.BatteryChargingFull
        level >= 85 -> Icons.Rounded.BatteryFull
        else -> Icons.Rounded.BatteryStd
    }
    val statusText = buildString {
        append(if (isCharging) "Charging" else "On battery")
        tempCelsius?.let { append(" • ${"%.1f".format(it)}°C") }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = "Battery", tint = colors.accent)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Battery", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(statusText, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            Text(
                text = "$level%",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
        }
        Spacer(Modifier.height(14.dp))
        LinearProgressIndicator(
            progress = { level / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = if (level <= 20 && !isCharging) colors.danger else colors.accent,
            trackColor = colors.cardSurfaceElevated,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
fun BuiltInCalendarWidget(modifier: Modifier = Modifier) {
    val colors = LocalLumaColors.current
    val today = remember { LocalDate.now() }
    val yearMonth = remember(today) { YearMonth.from(today) }
    val firstDay = yearMonth.atDay(1)
    val startOffset = (firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val daysInMonth = yearMonth.lengthOfMonth()
    val dayHeaders = listOf("M", "T", "W", "T", "F", "S", "S")
    val monthTitle = remember(yearMonth) {
        "${yearMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${yearMonth.year}"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = monthTitle,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Today ${today.dayOfMonth}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.accent
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            dayHeaders.forEach { d ->
                Text(
                    text = d,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7
        for (weekStart in 0 until totalCells step 7) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 7) {
                    val dayNum = weekStart + i - startOffset + 1
                    val isValid = dayNum in 1..daysInMonth
                    val isToday = isValid && dayNum == today.dayOfMonth
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isValid) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (isToday) colors.accent else androidx.compose.ui.graphics.Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (isToday) androidx.compose.ui.graphics.Color(0xFF0E1117) else colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BuiltInMediaWidget(modifier: Modifier = Modifier) {
    val colors = LocalLumaColors.current
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    var isPlaying by remember { mutableStateOf(audioManager.isMusicActive) }

    LaunchedEffect(Unit) {
        while (true) {
            isPlaying = audioManager.isMusicActive
            delay(1500)
        }
    }

    fun sendMediaKey(keyCode: Int) {
        runCatching {
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = colors.accent)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Media Controls",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Text(
                text = if (isPlaying) "Playing audio" else "Tap play for active media",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
        IconButton(onClick = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = colors.textPrimary)
        }
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(colors.accent)
                .clickable {
                    sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                    isPlaying = !isPlaying
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = "Play or Pause",
                tint = androidx.compose.ui.graphics.Color(0xFF0E1117)
            )
        }
        IconButton(onClick = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }) {
            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = colors.textPrimary)
        }
    }
}

@Composable
fun BuiltInWeatherNoteWidget(
    cityLabel: String,
    noteText: String,
    onTapConfigure: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLumaColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onTapConfigure)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Cloud, contentDescription = null, tint = colors.accent)
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = cityLabel.ifBlank { "Offline Weather Slot" },
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = noteText.ifBlank { "Tap to set a local note, or add a third-party weather widget." },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
    }
}
