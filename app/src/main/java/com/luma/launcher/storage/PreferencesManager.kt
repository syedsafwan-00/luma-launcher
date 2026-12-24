package com.luma.launcher.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.luma.launcher.animations.AnimationIntensity
import com.luma.launcher.gestures.GestureAction
import com.luma.launcher.gestures.GestureConfig
import com.luma.launcher.themes.DrawerLayoutMode
import com.luma.launcher.themes.FontChoice
import com.luma.launcher.themes.HomeMode
import com.luma.launcher.themes.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lumaDataStore: DataStore<Preferences> by preferencesDataStore(name = "luma_settings")

data class LumaSettings(
    val onboardingCompleted: Boolean = false,
    val userName: String = "",
    val showGreeting: Boolean = true,
    val showDate: Boolean = true,
    val showWeatherInfo: Boolean = false,
    val weatherCityLabel: String = "",
    val weatherNoteText: String = "",
    val showHomeSearchBar: Boolean = true,
    val showAlphabetScrollbar: Boolean = true,
    val showAppListOnHome: Boolean = true,
    val showIconsInList: Boolean = true,
    val use24HourClock: Boolean = false,
    val homeMode: HomeMode = HomeMode.MINIMALIST,
    val drawerLayoutMode: DrawerLayoutMode = DrawerLayoutMode.LIST,
    val showRecentApps: Boolean = true,
    val gridColumns: Int = 4,
    val iconSizeDp: Int = 44,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val useDynamicColors: Boolean = false,
    val useWallpaperAccent: Boolean = false,
    val wallpaperDimAlpha: Float = 0.62f,
    val fontChoice: FontChoice = FontChoice.SYSTEM,
    val animationIntensity: AnimationIntensity = AnimationIntensity.BALANCED,
    val iconPackPackage: String? = null,
    val gestureConfig: GestureConfig = GestureConfig()
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val USER_NAME = stringPreferencesKey("user_name")
        val SHOW_GREETING = booleanPreferencesKey("show_greeting")
        val SHOW_DATE = booleanPreferencesKey("show_date")
        val SHOW_WEATHER_INFO = booleanPreferencesKey("show_weather_info")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val WEATHER_NOTE = stringPreferencesKey("weather_note")
        val SHOW_HOME_SEARCH = booleanPreferencesKey("show_home_search")
        val SHOW_ALPHABET_SCROLL = booleanPreferencesKey("show_alphabet_scroll")
        val SHOW_APP_LIST_ON_HOME = booleanPreferencesKey("show_app_list_on_home")
        val SHOW_ICONS_IN_LIST = booleanPreferencesKey("show_icons_in_list")
        val USE_24_HOUR_CLOCK = booleanPreferencesKey("use_24_hour_clock")
        val HOME_MODE = stringPreferencesKey("home_mode")
        val DRAWER_LAYOUT = stringPreferencesKey("drawer_layout")
        val SHOW_RECENT_APPS = booleanPreferencesKey("show_recent_apps")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLORS = booleanPreferencesKey("use_dynamic_colors")
        val USE_WALLPAPER_ACCENT = booleanPreferencesKey("use_wallpaper_accent")
        val WALLPAPER_DIM_ALPHA = floatPreferencesKey("wallpaper_dim_alpha")
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val ANIMATION_INTENSITY = stringPreferencesKey("animation_intensity")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val GESTURE_SWIPE_UP = stringPreferencesKey("gesture_swipe_up")
        val GESTURE_SWIPE_DOWN = stringPreferencesKey("gesture_swipe_down")
        val GESTURE_DOUBLE_TAP = stringPreferencesKey("gesture_double_tap")
        val GESTURE_HORIZONTAL_PAGES = booleanPreferencesKey("gesture_horizontal_pages")
    }

    val settingsFlow: Flow<LumaSettings> = context.lumaDataStore.data.map { p ->
        LumaSettings(
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            userName = p[Keys.USER_NAME] ?: "",
            showGreeting = p[Keys.SHOW_GREETING] ?: true,
            showDate = p[Keys.SHOW_DATE] ?: true,
            showWeatherInfo = p[Keys.SHOW_WEATHER_INFO] ?: false,
            weatherCityLabel = p[Keys.WEATHER_CITY] ?: "",
            weatherNoteText = p[Keys.WEATHER_NOTE] ?: "",
            showHomeSearchBar = p[Keys.SHOW_HOME_SEARCH] ?: true,
            showAlphabetScrollbar = p[Keys.SHOW_ALPHABET_SCROLL] ?: true,
            showAppListOnHome = p[Keys.SHOW_APP_LIST_ON_HOME] ?: true,
            showIconsInList = p[Keys.SHOW_ICONS_IN_LIST] ?: true,
            use24HourClock = p[Keys.USE_24_HOUR_CLOCK] ?: false,
            homeMode = enumOrDefault(p[Keys.HOME_MODE], HomeMode.MINIMALIST),
            drawerLayoutMode = enumOrDefault(p[Keys.DRAWER_LAYOUT], DrawerLayoutMode.LIST),
            showRecentApps = p[Keys.SHOW_RECENT_APPS] ?: true,
            gridColumns = (p[Keys.GRID_COLUMNS] ?: 4).coerceIn(3, 6),
            iconSizeDp = (p[Keys.ICON_SIZE_DP] ?: 44).coerceIn(32, 64),
            themeMode = enumOrDefault(p[Keys.THEME_MODE], ThemeMode.DARK),
            useDynamicColors = p[Keys.USE_DYNAMIC_COLORS] ?: false,
            useWallpaperAccent = p[Keys.USE_WALLPAPER_ACCENT] ?: false,
            wallpaperDimAlpha = (p[Keys.WALLPAPER_DIM_ALPHA] ?: 0.62f).coerceIn(0.18f, 0.96f),
            fontChoice = enumOrDefault(p[Keys.FONT_CHOICE], FontChoice.SYSTEM),
            animationIntensity = enumOrDefault(p[Keys.ANIMATION_INTENSITY], AnimationIntensity.BALANCED),
            iconPackPackage = p[Keys.ICON_PACK_PACKAGE]?.takeIf { it.isNotBlank() },
            gestureConfig = GestureConfig(
                swipeUp = enumOrDefault(p[Keys.GESTURE_SWIPE_UP], GestureAction.OPEN_APP_DRAWER),
                swipeDown = enumOrDefault(p[Keys.GESTURE_SWIPE_DOWN], GestureAction.OPEN_SEARCH),
                doubleTap = enumOrDefault(p[Keys.GESTURE_DOUBLE_TAP], GestureAction.LOCK_SCREEN),
                horizontalPagesEnabled = p[Keys.GESTURE_HORIZONTAL_PAGES] ?: true
            )
        )
    }

    suspend fun update(block: (LumaSettings) -> LumaSettings) {
        context.lumaDataStore.edit { p ->
            val current = LumaSettings(
                onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
                userName = p[Keys.USER_NAME] ?: "",
                showGreeting = p[Keys.SHOW_GREETING] ?: true,
                showDate = p[Keys.SHOW_DATE] ?: true,
                showWeatherInfo = p[Keys.SHOW_WEATHER_INFO] ?: false,
                weatherCityLabel = p[Keys.WEATHER_CITY] ?: "",
                weatherNoteText = p[Keys.WEATHER_NOTE] ?: "",
                showHomeSearchBar = p[Keys.SHOW_HOME_SEARCH] ?: true,
                showAlphabetScrollbar = p[Keys.SHOW_ALPHABET_SCROLL] ?: true,
                showAppListOnHome = p[Keys.SHOW_APP_LIST_ON_HOME] ?: true,
                showIconsInList = p[Keys.SHOW_ICONS_IN_LIST] ?: true,
                use24HourClock = p[Keys.USE_24_HOUR_CLOCK] ?: false,
                homeMode = enumOrDefault(p[Keys.HOME_MODE], HomeMode.MINIMALIST),
                drawerLayoutMode = enumOrDefault(p[Keys.DRAWER_LAYOUT], DrawerLayoutMode.LIST),
                showRecentApps = p[Keys.SHOW_RECENT_APPS] ?: true,
                gridColumns = (p[Keys.GRID_COLUMNS] ?: 4).coerceIn(3, 6),
                iconSizeDp = (p[Keys.ICON_SIZE_DP] ?: 44).coerceIn(32, 64),
                themeMode = enumOrDefault(p[Keys.THEME_MODE], ThemeMode.DARK),
                useDynamicColors = p[Keys.USE_DYNAMIC_COLORS] ?: false,
                useWallpaperAccent = p[Keys.USE_WALLPAPER_ACCENT] ?: false,
                wallpaperDimAlpha = (p[Keys.WALLPAPER_DIM_ALPHA] ?: 0.62f).coerceIn(0.18f, 0.96f),
                fontChoice = enumOrDefault(p[Keys.FONT_CHOICE], FontChoice.SYSTEM),
                animationIntensity = enumOrDefault(p[Keys.ANIMATION_INTENSITY], AnimationIntensity.BALANCED),
                iconPackPackage = p[Keys.ICON_PACK_PACKAGE]?.takeIf { it.isNotBlank() },
                gestureConfig = GestureConfig(
                    swipeUp = enumOrDefault(p[Keys.GESTURE_SWIPE_UP], GestureAction.OPEN_APP_DRAWER),
                    swipeDown = enumOrDefault(p[Keys.GESTURE_SWIPE_DOWN], GestureAction.OPEN_SEARCH),
                    doubleTap = enumOrDefault(p[Keys.GESTURE_DOUBLE_TAP], GestureAction.LOCK_SCREEN),
                    horizontalPagesEnabled = p[Keys.GESTURE_HORIZONTAL_PAGES] ?: true
                )
            )
            val updated = block(current)
            p[Keys.ONBOARDING_COMPLETED] = updated.onboardingCompleted
            p[Keys.USER_NAME] = updated.userName
            p[Keys.SHOW_GREETING] = updated.showGreeting
            p[Keys.SHOW_DATE] = updated.showDate
            p[Keys.SHOW_WEATHER_INFO] = updated.showWeatherInfo
            p[Keys.WEATHER_CITY] = updated.weatherCityLabel
            p[Keys.WEATHER_NOTE] = updated.weatherNoteText
            p[Keys.SHOW_HOME_SEARCH] = updated.showHomeSearchBar
            p[Keys.SHOW_ALPHABET_SCROLL] = updated.showAlphabetScrollbar
            p[Keys.SHOW_APP_LIST_ON_HOME] = updated.showAppListOnHome
            p[Keys.SHOW_ICONS_IN_LIST] = updated.showIconsInList
            p[Keys.USE_24_HOUR_CLOCK] = updated.use24HourClock
            p[Keys.HOME_MODE] = updated.homeMode.name
            p[Keys.DRAWER_LAYOUT] = updated.drawerLayoutMode.name
            p[Keys.SHOW_RECENT_APPS] = updated.showRecentApps
            p[Keys.GRID_COLUMNS] = updated.gridColumns.coerceIn(3, 6)
            p[Keys.ICON_SIZE_DP] = updated.iconSizeDp.coerceIn(32, 64)
            p[Keys.THEME_MODE] = updated.themeMode.name
            p[Keys.USE_DYNAMIC_COLORS] = updated.useDynamicColors
            p[Keys.USE_WALLPAPER_ACCENT] = updated.useWallpaperAccent
            p[Keys.WALLPAPER_DIM_ALPHA] = updated.wallpaperDimAlpha.coerceIn(0.18f, 0.96f)
            p[Keys.FONT_CHOICE] = updated.fontChoice.name
            p[Keys.ANIMATION_INTENSITY] = updated.animationIntensity.name
            if (updated.iconPackPackage.isNullOrBlank()) {
                p.remove(Keys.ICON_PACK_PACKAGE)
            } else {
                p[Keys.ICON_PACK_PACKAGE] = updated.iconPackPackage
            }
            p[Keys.GESTURE_SWIPE_UP] = updated.gestureConfig.swipeUp.name
            p[Keys.GESTURE_SWIPE_DOWN] = updated.gestureConfig.swipeDown.name
            p[Keys.GESTURE_DOUBLE_TAP] = updated.gestureConfig.doubleTap.name
            p[Keys.GESTURE_HORIZONTAL_PAGES] = updated.gestureConfig.horizontalPagesEnabled
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
