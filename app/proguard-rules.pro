# Keep SpesaSmart models and Room entities intact
-keep class com.spesasmart.app.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
