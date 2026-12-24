package com.luma.launcher.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.widget.FrameLayout
import com.luma.launcher.R

/**
 * Native Android AppWidgetHost for hosting real third-party and system widgets
 * inside LUMA Launcher with clean rounded framing.
 */
class LumaAppWidgetHost(
    context: Context,
    hostId: Int = HOST_ID
) : AppWidgetHost(context, hostId) {

    override fun onCreateView(
        context: Context,
        appWidgetId: Int,
        appWidget: AppWidgetProviderInfo?
    ): AppWidgetHostView {
        return LumaAppWidgetHostView(context)
    }

    companion object {
        const val HOST_ID = 1024
    }
}

class LumaAppWidgetHostView(context: Context) : AppWidgetHostView(context) {
    init {
        layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        setPadding(4, 4, 4, 4)
        contentDescription = context.getString(R.string.app_name)
    }
}
