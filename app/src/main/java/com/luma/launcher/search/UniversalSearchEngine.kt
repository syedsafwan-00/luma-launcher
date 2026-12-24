package com.luma.launcher.search

import com.luma.launcher.apps.AppFolderUi
import com.luma.launcher.apps.AppInfo
import com.luma.launcher.apps.AppShortcutItem

data class SettingsQuickLink(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: List<String>
)

data class SearchResults(
    val apps: List<AppInfo> = emptyList(),
    val shortcuts: List<AppShortcutItem> = emptyList(),
    val folders: List<AppFolderUi> = emptyList(),
    val settingsLinks: List<SettingsQuickLink> = emptyList()
) {
    val isEmpty: Boolean
        get() = apps.isEmpty() && shortcuts.isEmpty() && folders.isEmpty() && settingsLinks.isEmpty()
}

/**
 * Fully local, offline universal launcher search engine.
 * Never transmits search queries outside the device.
 */
object UniversalSearchEngine {

    val localSettingsLinks = listOf(
        SettingsQuickLink("home", "Home Screen Settings", "Clock, layout mode, greeting, search bar", listOf("clock", "mode", "minimalist", "widget", "greeting", "date", "weather")),
        SettingsQuickLink("drawer", "App Drawer Settings", "List/grid view, columns, recent apps, hidden apps", listOf("drawer", "grid", "list", "hidden", "recent", "folder")),
        SettingsQuickLink("appearance", "Theme & Appearance", "Dark/light mode, dynamic colours, fonts, icons", listOf("theme", "dark", "light", "color", "colour", "font", "icon", "wallpaper")),
        SettingsQuickLink("gestures", "Gesture Controls", "Swipe up, swipe down, double-tap lock", listOf("gesture", "swipe", "double", "tap", "lock")),
        SettingsQuickLink("animations", "Animation Controls", "Minimal, balanced, or expressive motion", listOf("animation", "motion", "spring", "speed")),
        SettingsQuickLink("widgets", "Widgets & Pages", "Add, resize, move, or remove widgets", listOf("widget", "battery", "calendar", "music", "media", "clock")),
        SettingsQuickLink("backup", "Backup & Restore", "Export or import launcher preferences locally", listOf("backup", "restore", "export", "import", "json"))
    )

    fun search(
        query: String,
        apps: List<AppInfo>,
        hiddenKeys: Set<String>,
        shortcuts: List<AppShortcutItem>,
        folders: List<AppFolderUi>
    ): SearchResults {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return SearchResults()

        val matchedApps = apps
            .filter { it.componentKey !in hiddenKeys }
            .mapNotNull { app ->
                val labelLower = app.label.lowercase()
                val pkgLower = app.packageName.lowercase()
                val score = when {
                    labelLower == trimmed -> 100
                    labelLower.startsWith(trimmed) -> 85
                    labelLower.split(" ", "-", "_", ".").any { it.startsWith(trimmed) } -> 70
                    labelLower.contains(trimmed) -> 50
                    pkgLower.contains(trimmed) -> 30
                    else -> 0
                }
                if (score > 0) app to score else null
            }
            .sortedWith(compareByDescending<Pair<AppInfo, Int>> { it.second }.thenBy { it.first.label.lowercase() })
            .map { it.first }

        val matchedShortcuts = shortcuts.filter { sc ->
            sc.label.lowercase().contains(trimmed) ||
                sc.longLabel.lowercase().contains(trimmed) ||
                sc.appLabel.lowercase().contains(trimmed)
        }.take(8)

        val matchedFolders = folders.filter { folder ->
            folder.name.lowercase().contains(trimmed) ||
                folder.apps.any { it.label.lowercase().contains(trimmed) }
        }

        val matchedSettings = localSettingsLinks.filter { link ->
            link.title.lowercase().contains(trimmed) ||
                link.subtitle.lowercase().contains(trimmed) ||
                link.keywords.any { it.contains(trimmed) }
        }

        return SearchResults(
            apps = matchedApps,
            shortcuts = matchedShortcuts,
            folders = matchedFolders,
            settingsLinks = matchedSettings
        )
    }
}
