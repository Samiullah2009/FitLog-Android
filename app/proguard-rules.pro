-keepattributes *Annotation*
-keepclassmembers class * {
    @androidx.room.Entity <fields>;
}
-keep class kotlinx.serialization.** { *; }
-dontwarn java.lang.invoke.**
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int w(...);
    public static int d(...);
}
