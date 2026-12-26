# ==============================================================================
# Garnew R8 / ProGuard Rules (Release Minification & Resource Shrinking)
# ==============================================================================

# --- Kotlinx Serialization ---
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.garnew.app.data.remote.**$$serializer { *; }
-keep,includedescriptorclasses class com.garnew.app.data.backup.**$$serializer { *; }
-keep,includedescriptorclasses class com.garnew.app.data.updater.**$$serializer { *; }
-keepclassmembers class com.garnew.app.data.remote.** {
    *** Companion;
}
-keepclassmembers class com.garnew.app.data.backup.** {
    *** Companion;
}
-keepclassmembers class com.garnew.app.data.updater.** {
    *** Companion;
}
-keep @kotlinx.serialization.Serializable class com.garnew.app.** { *; }

# --- Retrofit2 & OkHttp ---
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# --- Room / SQLite ---
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
-keepclassmembers class com.garnew.app.data.local.** { *; }

# --- WorkManager & Hilt ---
-keep class com.garnew.app.GarnewApp { *; }
-keep class androidx.hilt.work.** { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.garnew.app.worker.** { *; }
-keep class com.garnew.app.notification.HealthRadarActionReceiver { *; }

# --- Jetpack Glance AppWidget ---
-keep class com.garnew.app.widget.** { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback { *; }
-dontwarn androidx.glance.**

# --- Quick Settings Tiles & Android Health Connect ---
-keep class com.garnew.app.tile.** { *; }
-keep class com.garnew.app.HealthConnectRationaleActivity { *; }
-keep class androidx.health.connect.client.** { *; }
-keep,includedescriptorclasses class com.garnew.app.domain.model.**$$serializer { *; }
-keepclassmembers class com.garnew.app.domain.model.** {
    *** Companion;
}
-dontwarn androidx.health.connect.**

# --- Local On-Device GGUF / llama.cpp Runtime (Llamatik) ---
-keep class com.llamatik.** { *; }
-dontwarn com.llamatik.**
