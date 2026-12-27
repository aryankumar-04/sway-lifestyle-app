# Room database keep rules
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Keep Compose / Navigation route metadata
-keepclassmembers class * {
    @androidx.annotation.Keep <methods>;
}

# Remove android.util.Log debug/verbose calls if any transitive library emits them
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}

