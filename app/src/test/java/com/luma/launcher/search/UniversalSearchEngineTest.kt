package com.luma.launcher.search

import android.content.ComponentName
import com.luma.launcher.apps.AppFolderUi
import com.luma.launcher.apps.AppInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UniversalSearchEngineTest {

    private fun app(label: String, pkg: String) = AppInfo(
        label = label,
        packageName = pkg,
        className = "$pkg.MainActivity",
        componentName = ComponentName(pkg, "$pkg.MainActivity"),
        componentKey = "$pkg/$pkg.MainActivity",
        firstLetter = label.first().uppercaseChar()
    )

    @Test
    fun `search ranks prefix matches before substring and excludes hidden apps`() {
        val apps = listOf(
            app("My Camera Pro", "com.example.mycam"),
            app("Camera", "com.android.camera"),
            app("CamScanner Hidden", "com.example.hidden")
        )
        val hidden = setOf("com.example.hidden/com.example.hidden.MainActivity")

        val results = UniversalSearchEngine.search(
            query = "cam",
            apps = apps,
            hiddenKeys = hidden,
            shortcuts = emptyList(),
            folders = listOf(AppFolderUi(1L, "Photo", listOf(apps[1])))
        )

        assertEquals(listOf("Camera", "My Camera Pro"), results.apps.map { it.label })
        assertEquals(listOf("Photo"), results.folders.map { it.name })
    }

    @Test
    fun `blank query returns empty search results`() {
        val results = UniversalSearchEngine.search(
            query = "   ",
            apps = listOf(app("Notes", "com.example.notes")),
            hiddenKeys = emptySet(),
            shortcuts = emptyList(),
            folders = emptyList()
        )
        assertTrue(results.isEmpty)
    }

    @Test
    fun `search finds matching local settings sections`() {
        val results = UniversalSearchEngine.search(
            query = "gesture",
            apps = emptyList(),
            hiddenKeys = emptySet(),
            shortcuts = emptyList(),
            folders = emptyList()
        )
        assertTrue(results.settingsLinks.any { it.id == "gestures" })
    }
}
