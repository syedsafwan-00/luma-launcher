package com.luma.launcher.gestures

import android.content.Context
import android.widget.Toast
import com.luma.launcher.launcher.DefaultLauncherHelper
import com.luma.launcher.launcher.LumaAccessibilityService

/**
 * Executes configured launcher gestures using native Android APIs.
 * Never silently fakes unsupported system actions.
 */
object GestureHandler {

    fun executeAction(
        context: Context,
        action: GestureAction,
        onOpenDrawer: () -> Unit,
        onOpenSearch: () -> Unit,
        onOpenSettings: () -> Unit,
        onOpenWidgetPicker: () -> Unit
    ) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.OPEN_APP_DRAWER -> onOpenDrawer()
            GestureAction.OPEN_SEARCH -> onOpenSearch()
            GestureAction.OPEN_SETTINGS -> onOpenSettings()
            GestureAction.OPEN_WIDGET_PICKER -> onOpenWidgetPicker()
            GestureAction.EXPAND_NOTIFICATIONS -> {
                val ok = DefaultLauncherHelper.expandNotificationShade(context)
                if (!ok) {
                    Toast.makeText(
                        context,
                        "Notification shade expansion is restricted on this device.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            GestureAction.LOCK_SCREEN -> {
                if (LumaAccessibilityService.isEnabled()) {
                    val locked = LumaAccessibilityService.lockScreen()
                    if (!locked) {
                        Toast.makeText(
                            context,
                            "Screen lock requires Android 9 or newer.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    Toast.makeText(
                        context,
                        "Enable 'LUMA Double-Tap Lock' in Accessibility Settings to lock screen.",
                        Toast.LENGTH_LONG
                    ).show()
                    DefaultLauncherHelper.openAccessibilitySettings(context)
                }
            }
        }
    }
}
