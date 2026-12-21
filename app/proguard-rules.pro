# Keep SmartDiet models and Room entities intact
-keep class com.smartdiet.app.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
