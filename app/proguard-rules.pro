# Keep Room DB entities and generated code
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keepclassmembers class * {
    @androidx.room.Dao *;
}

# Keep Hilt generated classes and entry points
-keep class * extends dagger.hilt.internal.UnsafeCasts
-keep class **_HiltModules* { *; }
-keep @dagger.hilt.InstallIn class * { *; }
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }
-keep @dagger.hilt.android.HiltAndroidApp class * { *; }

# Keep Kotlin Coroutines
-keepclassmembers class kotlinx.coroutines.** { *; }

# Keep Compose UI
-keep class androidx.compose.ui.** { *; }