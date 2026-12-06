# App entry points, models, data & widgets
-keep class bond.maniakov.maniflix.MainActivity { *; }
-keep class bond.maniakov.maniflix.ManiFlixApplication { *; }
-keep class bond.maniakov.maniflix.model.** { *; }
-keep class bond.maniakov.maniflix.data.** { *; }
-keep public class * extends android.appwidget.AppWidgetProvider
-keep class bond.maniakov.maniflix.widget.ManiFlixWidgetProvider { *; }

# Kotlin & Coroutines
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod
-keep class kotlin.Metadata { *; }
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }
-dontwarn kotlinx.coroutines.**
-dontwarn kotlin.**

# Jetpack Compose
-dontwarn androidx.compose.**
-keepclassmembers class * {
    @androidx.compose.runtime.Keep <methods>;
}

# OkHttp & Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Media3 ExoPlayer & UI
-keep class androidx.media3.ui.** { *; }
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.session.** { *; }
-keep class androidx.media3.common.** { *; }
-dontwarn androidx.media3.**

# Coil
-keep class coil.** { *; }
-dontwarn coil.**

# JSON
-keep class org.json.** { *; }
-dontwarn org.json.**
