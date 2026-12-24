package com.luma.launcher.gestures

enum class GestureType(val label: String, val description: String) {
    SWIPE_UP("Swipe Up", "Slide upward on the home screen"),
    SWIPE_DOWN("Swipe Down", "Slide downward on the home screen"),
    DOUBLE_TAP("Double Tap", "Double-tap empty home screen space")
}

enum class GestureAction(val label: String, val requiresAccessibility: Boolean = false) {
    NONE("Do Nothing"),
    OPEN_APP_DRAWER("Open App Drawer"),
    OPEN_SEARCH("Open Universal Search"),
    EXPAND_NOTIFICATIONS("Expand Notifications"),
    LOCK_SCREEN("Lock Screen", requiresAccessibility = true),
    OPEN_SETTINGS("Open LUMA Settings"),
    OPEN_WIDGET_PICKER("Add Widget")
}

data class GestureConfig(
    val swipeUp: GestureAction = GestureAction.OPEN_APP_DRAWER,
    val swipeDown: GestureAction = GestureAction.OPEN_SEARCH,
    val doubleTap: GestureAction = GestureAction.LOCK_SCREEN,
    val horizontalPagesEnabled: Boolean = true
)
