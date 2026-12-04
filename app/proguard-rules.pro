-keepattributes *Annotation*
-keepclassmembers class * {
    @androidx.room.Entity <fields>;
}
-keep class kotlinx.serialization.** { *; }
-dontwarn java.lang.invoke.**
