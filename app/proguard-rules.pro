# ProGuard / R8 rules for PayBack Tracker (Created by Roniapps)

# --- SQLCipher for Android (JNI & Room bridge) ---
-keep class net.zetetic.database.** { *; }
-keep class net.zetetic.database.sqlcipher.** { *; }
-keepclassmembers class net.zetetic.database.sqlcipher.** { *; }
-keep interface net.zetetic.database.** { *; }

# Keep SQLite support classes referenced by Room + SQLCipher
-keep class androidx.sqlite.db.** { *; }
-keep interface androidx.sqlite.db.** { *; }

# --- Room Database ---
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep @androidx.room.TypeConverter class * { *; }
-keepclassmembers class com.roniapps.paybacktracker.data.db.** { *; }

# --- Kotlinx Serialization ---
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.roniapps.paybacktracker.domain.model.**$$serializer { *; }
-keepclassmembers class com.roniapps.paybacktracker.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.roniapps.paybacktracker.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
# Ensure enum names remain intact for JSON backup serialization
-keepclassmembers enum com.roniapps.paybacktracker.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}

# --- Android Biometric ---
-keep class androidx.biometric.** { *; }
-dontwarn androidx.biometric.**

# --- Coroutines ---
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# Strip verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}
