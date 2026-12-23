# Keep Kotlinx Serialization NavKey destinations and generated serializers under R8 full mode
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.handoff.app.navigation.**$$serializer { *; }
-keepclassmembers class com.handoff.app.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class com.handoff.app.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.handoff.app.navigation.** { *; }
