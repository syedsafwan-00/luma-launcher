package com.luma.launcher

import android.app.Application
import com.luma.launcher.apps.AppRepository
import com.luma.launcher.apps.IconPackManager
import com.luma.launcher.storage.LumaDatabase
import com.luma.launcher.storage.PreferencesManager
import com.luma.launcher.widgets.LumaAppWidgetHost
import com.luma.launcher.widgets.WidgetRepository

class LumaApplication : Application() {
    lateinit var database: LumaDatabase
        private set
    lateinit var preferencesManager: PreferencesManager
        private set
    lateinit var iconPackManager: IconPackManager
        private set
    lateinit var appRepository: AppRepository
        private set
    lateinit var widgetHost: LumaAppWidgetHost
        private set
    lateinit var widgetRepository: WidgetRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = LumaDatabase.getInstance(this)
        preferencesManager = PreferencesManager(this)
        iconPackManager = IconPackManager(this)
        appRepository = AppRepository(this, iconPackManager)
        widgetHost = LumaAppWidgetHost(this, LumaAppWidgetHost.HOST_ID)
        widgetRepository = WidgetRepository(this, database.homeWidgetDao())
    }
}
