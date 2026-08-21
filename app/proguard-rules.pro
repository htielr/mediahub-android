# Proguard rules for MediaHub Companion
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @org.jetbrains.annotations.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn retrofit2.**
