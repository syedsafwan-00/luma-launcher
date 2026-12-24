package com.luma.launcher.launcher

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent

/**
 * Optional minimal AccessibilityService solely used for the double-tap-to-lock-screen
 * gesture (GLOBAL_ACTION_LOCK_SCREEN, API 28+). It does not inspect or store screen content.
 */
class LumaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally unused: LUMA never reads screen content.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) {
            instance = null
        }
    }

    fun lockScreenNow(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }
    }

    companion object {
        @Volatile
        private var instance: LumaAccessibilityService? = null

        fun isEnabled(): Boolean = instance != null

        fun lockScreen(): Boolean = instance?.lockScreenNow() ?: false
    }
}
