package com.luma.launcher.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Xml
import androidx.core.content.res.ResourcesCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

/**
 * Discovers installed Android icon packs (ADW/Nova/Apex/Launcher theme format)
 * and parses their appfilter.xml to load replacement icons with in-memory caching.
 */
class IconPackManager(private val context: Context) {

    private var activePackPackage: String? = null
    private var packResources: Resources? = null
    private val componentToDrawable = mutableMapOf<String, String>()

    fun discoverIconPacks(): List<IconPackInfo> {
        val pm = context.packageManager
        val intentActions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.teslacoilsw.launcher.THEME",
            "com.anddoes.launcher.THEME",
            "com.fede.launcher.THEME_ICONPACK"
        )
        val seen = linkedMapOf<String, IconPackInfo>()
        for (action in intentActions) {
            val intent = Intent(action)
            val resolved = runCatching {
                pm.queryIntentActivities(intent, PackageManager.GET_META_DATA)
            }.getOrDefault(emptyList())
            for (info in resolved) {
                val pkg = info.activityInfo.packageName
                if (pkg == context.packageName || seen.containsKey(pkg)) continue
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                seen[pkg] = IconPackInfo(packageName = pkg, label = label)
            }
        }
        return seen.values.sortedBy { it.label.lowercase() }
    }

    suspend fun loadIconPack(packageName: String?) = withContext(Dispatchers.IO) {
        if (packageName == activePackPackage && (packageName == null || packResources != null)) {
            return@withContext
        }
        componentToDrawable.clear()
        packResources = null
        activePackPackage = packageName
        if (packageName.isNullOrBlank()) return@withContext

        try {
            val res = context.packageManager.getResourcesForApplication(packageName)
            packResources = res
            val parser = openAppFilterParser(res, packageName) ?: return@withContext
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                    val component = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                        componentToDrawable[component] = drawable
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Throwable) {
            packResources = null
            componentToDrawable.clear()
        }
    }

    fun getIconForComponent(componentName: ComponentName): Drawable? {
        val pkg = activePackPackage ?: return null
        val res = packResources ?: return null
        val key = "ComponentInfo{${componentName.packageName}/${componentName.className}}"
        val drawableName = componentToDrawable[key] ?: return null
        val resId = res.getIdentifier(drawableName, "drawable", pkg)
        if (resId == 0) return null
        return runCatching { ResourcesCompat.getDrawable(res, resId, null) }.getOrNull()
    }

    private fun openAppFilterParser(res: Resources, packageName: String): XmlPullParser? {
        val xmlId = res.getIdentifier("appfilter", "xml", packageName)
        if (xmlId != 0) {
            return runCatching { res.getXml(xmlId) }.getOrNull()
        }
        return runCatching {
            val stream = res.assets.open("appfilter.xml")
            Xml.newPullParser().apply {
                setInput(stream, "UTF-8")
            }
        }.getOrNull()
    }
}
