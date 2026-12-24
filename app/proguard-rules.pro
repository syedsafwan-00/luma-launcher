# Keep Room database entities & DAOs
-keep class com.luma.launcher.storage.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}

# Preserve AndroidManifest components
-keep public class com.luma.launcher.launcher.MainActivity
-keep public class com.luma.launcher.launcher.LumaAccessibilityService
-keep public class com.luma.launcher.apps.AppPackageReceiver
