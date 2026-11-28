-keep class com.nmusic.ultimate.converter.Lame { *; }
-keepclassmembers class com.nmusic.ultimate.converter.Lame {
    native <methods>;
}
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
