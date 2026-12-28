# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.folionotes.app.data.backup.**$$serializer { *; }
-keepclassmembers class com.folionotes.app.data.backup.** {
    *** Companion;
}
-keepclasseswithmembers class com.folionotes.app.data.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room database classes
-keep class * extends androidx.room.RoomDatabase {
    void <init>();
}
-keep @androidx.room.Entity class *
-keep class com.folionotes.app.data.local.** { *; }

# Keep BroadcastReceivers
-keep class com.folionotes.app.reminders.** { *; }
