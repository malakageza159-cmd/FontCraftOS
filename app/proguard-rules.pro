# Preserve Shizuku Binder stubs & AIDL interfaces
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }

# Preserve reflection targets for SystemProperties OEM skin detection
-keepclassmembers class android.os.SystemProperties {
    public static java.lang.String get(java.lang.String);
    public static java.lang.String get(java.lang.String, java.lang.String);
    public static int getInt(java.lang.String, int);
}

# Preserve enums and domain models (used with Enum.valueOf / JSON persistence)
-keep class com.fontcraft.os.domain.model.** { *; }
-keepclassmembers enum com.fontcraft.os.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Suppress warnings from optional platform/desktop libraries inside OkHttp / Shizuku
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn rikka.shizuku.**
-dontwarn android.os.SystemProperties
