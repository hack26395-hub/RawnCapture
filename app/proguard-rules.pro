# Add project specific ProGuard rules here.

# Shizuku
-keep class rikka.shizuku.** { *; }
-keep class dev.rikka.shizuku.** { *; }

# NanoHTTPD
-keep class fi.iki.elonen.** { *; }
-keep class org.nanohttpd.** { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# Gson
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**
-keep class com.google.gson.** { *; }
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

# App models
-keep class com.gameapicapture.model.** { *; }

# AIDL interfaces
-keep interface com.gameapicapture.shizuku.** { *; }

# Keep line numbers for debugging
-keepattributes SourceFile,LineNumberTable
