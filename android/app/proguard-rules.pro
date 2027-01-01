# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# ==========================================
# Reglas de Seguridad y Ofuscación CalculaVE
# ==========================================

# 1. Preservar plugins Capacitor y puente JS propio (las consumer rules de Capacitor/AdMob cubren el resto)
-keep public class * extends com.getcapacitor.Plugin { *; }
-keep @com.getcapacitor.annotation.CapacitorPlugin public class * { *; }
-keepclassmembers class com.elerivero.calculave.** {
    @android.webkit.JavascriptInterface <methods>;
}

# 2. Preservar clase puente del plugin AdMob (el SDK play-services-ads aporta sus propias consumer rules)
-keep public class com.getcapacitor.community.admob.AdMob { *; }

# 3. Eliminar llamadas a Logcat en compilación de Producción
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

