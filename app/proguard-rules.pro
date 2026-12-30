# Keep Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.wird.quran.data.model.**$$serializer { *; }
-keepclassmembers class com.wird.quran.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.wird.quran.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room entities
-keep class com.wird.quran.data.local.** { *; }
