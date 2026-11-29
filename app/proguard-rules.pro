# Keep JNI LAME bridge
-keep class com.google.android.youtube.pro.converter.Lame { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep WebView JavaScript interfaces
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.google.android.youtube.pro.webview.WebAppInterface { *; }

# Keep download / converter entry points used by reflection or intents
-keep class com.google.android.youtube.pro.DownloadCompleteReceiver { *; }
-keep class com.google.android.youtube.pro.converter.ConverterActivity { *; }
-keep class com.google.android.youtube.pro.LocalMusicActivity { *; }
-keep class com.google.android.youtube.pro.LocalMusicService { *; }

-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
