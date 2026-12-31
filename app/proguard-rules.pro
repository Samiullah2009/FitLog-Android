-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-keepclassmembers class * {
    @androidx.room.Entity <fields>;
}
-keep class kotlinx.serialization.** { *; }
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-keep class com.google.mediapipe.** { *; }
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-dontwarn java.lang.invoke.**
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn com.google.mediapipe.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.lang.model.**
-dontwarn javax.annotation.processing.**
-dontwarn com.google.auto.value.**
-dontwarn autovalue.shaded.**
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int w(...);
    public static int d(...);
}
