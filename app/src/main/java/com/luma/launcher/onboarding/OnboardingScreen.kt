package com.luma.launcher.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luma.launcher.gestures.GestureAction
import com.luma.launcher.launcher.DefaultLauncherHelper
import com.luma.launcher.storage.LumaSettings
import com.luma.launcher.themes.HomeMode
import com.luma.launcher.themes.LocalLumaColors
import com.luma.launcher.themes.ThemeMode
import com.luma.launcher.ui.components.LumaCard
import com.luma.launcher.ui.components.LumaSegmentedSelector
import com.luma.launcher.ui.components.LumaSwitchRow
import com.luma.launcher.ui.components.rememberResumeTick

/**
 * First-launch 6-step onboarding flow:
 * 1. Welcome to LUMA
 * 2. Explain the minimalist interface
 * 3. Select a theme
 * 4. Choose home screen layout
 * 5. Configure optional gestures
 * 6. Set LUMA as default launcher
 */
@Composable
fun OnboardingScreen(
    settings: LumaSettings,
    onUpdateSettings: ((LumaSettings) -> LumaSettings) -> Unit,
    onRequestSetDefaultLauncher: () -> Unit,
    onFinish: () -> Unit
) {
    val colors = LocalLumaColors.current
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 6

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrimBackground.copy(alpha = 0.98f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            // Step indicator dots + skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(totalSteps) { i ->
                        Box(
                            modifier = Modifier
                                .size(width = if (i == step) 22.dp else 7.dp, height = 7.dp)
                                .clip(CircleShape)
                                .background(if (i <= step) colors.accent else colors.cardSurfaceElevated)
                        )
                    }
                }
                TextButton(onClick = onFinish) {
                    Text("Skip", color = colors.textSecondary)
                }
            }

            Spacer(Modifier.height(24.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (fadeIn() + slideInHorizontally { it / 6 }) togetherWith
                        (fadeOut() + slideOutHorizontally { -it / 6 })
                },
                modifier = Modifier.weight(1f),
                label = "onboardingStep"
            ) { current ->
                when (current) {
                    0 -> StepContainer(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Welcome to LUMA",
                        subtitle = "Less Clutter. More Control.\nA calm, fast, privacy-first Android home screen designed with zero ads and zero distractions."
                    ) {
                        OutlinedTextField(
                            value = settings.userName,
                            onValueChange = { v -> onUpdateSettings { it.copy(userName = v) } },
                            label = { Text("Your name (optional greeting)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    1 -> StepContainer(
                        icon = Icons.Rounded.ViewAgenda,
                        title = "Built for Focus",
                        subtitle = "Find every app instantly with your thumb."
                    ) {
                        LumaCard(containerColor = colors.cardSurfaceElevated) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                FeatureBullet("Vertical A–Z stream", "Scrub letters effortlessly with one hand.")
                                FeatureBullet("Real Android widgets", "Native AppWidgetHost support in rounded frames.")
                                FeatureBullet("100% offline & ad-free", "No internet permission, no trackers, no sign-in.")
                            }
                        }
                    }

                    2 -> StepContainer(
                        icon = Icons.Rounded.Palette,
                        title = "Choose Your Theme",
                        subtitle = "Switch anytime in LUMA Settings."
                    ) {
                        LumaCard(containerColor = colors.cardSurfaceElevated) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                LumaSegmentedSelector(
                                    options = ThemeMode.entries,
                                    selected = settings.themeMode,
                                    labelProvider = { it.label },
                                    onSelect = { m -> onUpdateSettings { it.copy(themeMode = m) } }
                                )
                            }
                            LumaSwitchRow(
                                "Wallpaper Accent Colour",
                                "Subtly tint accents from your active wallpaper",
                                settings.useWallpaperAccent
                            ) { v -> onUpdateSettings { it.copy(useWallpaperAccent = v) } }
                        }
                    }

                    3 -> StepContainer(
                        icon = Icons.Rounded.Home,
                        title = "Pick Your Layout",
                        subtitle = "Choose how calm or widget-rich your home screen starts."
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HomeMode.entries.forEach { mode ->
                                val selected = settings.homeMode == mode
                                LumaCard(
                                    containerColor = if (selected) colors.accent.copy(alpha = 0.16f) else colors.cardSurfaceElevated,
                                    onClick = { onUpdateSettings { it.copy(homeMode = mode) } },
                                    modifier = if (selected) Modifier.border(1.5.dp, colors.accent, RoundedCornerShape(24.dp)) else Modifier
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(mode.label, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                                            Spacer(Modifier.height(2.dp))
                                            Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                        }
                                        if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.accent)
                                    }
                                }
                            }
                        }
                    }

                    4 -> StepContainer(
                        icon = Icons.Rounded.Gesture,
                        title = "Configure Gestures",
                        subtitle = "Optional quick shortcuts for everyday actions."
                    ) {
                        LumaCard(containerColor = colors.cardSurfaceElevated) {
                            LumaSwitchRow(
                                "Swipe Down opens Search",
                                "Disable to expand the notification shade instead",
                                settings.gestureConfig.swipeDown == GestureAction.OPEN_SEARCH
                            ) { isSearch ->
                                onUpdateSettings {
                                    it.copy(
                                        gestureConfig = it.gestureConfig.copy(
                                            swipeDown = if (isSearch) GestureAction.OPEN_SEARCH else GestureAction.EXPAND_NOTIFICATIONS
                                        )
                                    )
                                }
                            }
                            LumaSwitchRow(
                                "Dedicated Widget Page",
                                "Swipe horizontally to view your widget board",
                                settings.gestureConfig.horizontalPagesEnabled
                            ) { enabled ->
                                onUpdateSettings {
                                    it.copy(gestureConfig = it.gestureConfig.copy(horizontalPagesEnabled = enabled))
                                }
                            }
                            LumaSwitchRow(
                                "Double-Tap to Lock Screen",
                                "Requires optional Accessibility Service (Android 9+)",
                                settings.gestureConfig.doubleTap == GestureAction.LOCK_SCREEN
                            ) { enabled ->
                                onUpdateSettings {
                                    it.copy(
                                        gestureConfig = it.gestureConfig.copy(
                                            doubleTap = if (enabled) GestureAction.LOCK_SCREEN else GestureAction.NONE
                                        )
                                    )
                                }
                            }
                        }
                    }

                    else -> StepContainer(
                        icon = Icons.Rounded.CheckCircle,
                        title = "Set as Default Launcher",
                        subtitle = "Make LUMA your home screen so pressing the Home button brings you right back here and enables app shortcuts."
                    ) {
                        val resumeTick = rememberResumeTick()
                        val isDefault = remember(resumeTick) { DefaultLauncherHelper.isDefaultLauncher(context) }
                        LumaCard(containerColor = colors.cardSurfaceElevated) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = if (isDefault) "LUMA is currently your default launcher!" else "Tap below to choose LUMA Launcher as your Home app.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (isDefault) colors.success else colors.textPrimary
                                )
                                if (!isDefault) {
                                    OutlinedButton(
                                        onClick = onRequestSetDefaultLauncher,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Choose Default Launcher", color = colors.accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Navigation footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    TextButton(onClick = { step -= 1 }) {
                        Text("Back", color = colors.textSecondary)
                    }
                } else {
                    Spacer(Modifier.width(64.dp))
                }

                Button(
                    onClick = {
                        if (step < totalSteps - 1) step += 1 else onFinish()
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = Color(0xFF0E1117)
                    ),
                    modifier = Modifier.height(50.dp)
                ) {
                    Text(
                        text = if (step < totalSteps - 1) "Continue" else "Enter LUMA",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StepContainer(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    val colors = LocalLumaColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(colors.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary)
        Spacer(Modifier.height(24.dp))
        content()
    }
}

@Composable
private fun FeatureBullet(title: String, detail: String) {
    val colors = LocalLumaColors.current
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}
