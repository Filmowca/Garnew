# Preserve kotlinx.serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.garnew.app.data.remote.**$$serializer { *; }
-keep,includedescriptorclasses class com.garnew.app.data.backup.**$$serializer { *; }
-keepclassmembers class com.garnew.app.data.remote.** {
    *** Companion;
}
-keepclassmembers class com.garnew.app.data.backup.** {
    *** Companion;
}
