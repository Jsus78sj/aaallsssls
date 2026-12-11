# ============================================================
# NatorMail R8 / ProGuard Release Keep Rules (T7 Hardened)
# ============================================================

# Kotlinx Serialization (DTOs + Type-Safe Navigation Destinations)
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.natormail.app.data.remote.**$$serializer { *; }
-keep,includedescriptorclasses class com.natormail.app.navigation.**$$serializer { *; }
-keepclassmembers class com.natormail.app.data.remote.** {
    *** Companion;
}
-keepclassmembers class com.natormail.app.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class com.natormail.app.data.remote.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.natormail.app.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Coroutines (remove debug metadata in release builds)
-assumenosideeffects class kotlinx.coroutines.DebugKt {
    boolean getDEBUG() return false;
}
