# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# WEB_REMIX Streaming - WebView JavaScript interfaces
-keepclassmembers class com.sora.utils.sabr.EjsNTransformSolver$SolverWebView {
    @android.webkit.JavascriptInterface public *;
}
-keepclassmembers class com.sora.utils.cipher.CipherWebView {
    @android.webkit.JavascriptInterface public *;
}
-keepclassmembers class com.sora.utils.potoken.PoTokenWebView {
    @android.webkit.JavascriptInterface public *;
}

# Keep streaming utility classes
-keep class com.sora.utils.cipher.** { *; }
-keep class com.sora.utils.sabr.** { *; }
-keep class com.sora.utils.potoken.** { *; }

# Keep coroutine continuation for WebView callbacks
-keepclassmembers class * {
    void resume(...);
    void resumeWithException(...);
}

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

## Kotlin Serialization
# Keep `Companion` object fields of serializable classes.
# This avoids serializer lookup through `getDeclaredClasses` as done for named companion objects.
-if @kotlinx.serialization.Serializable class **
-keepclasseswithmembers class <1> {
    static <1>$Companion Companion;
}

# Keep `serializer()` on companion objects (both default and named) of serializable classes.
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclasseswithmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep `INSTANCE.serializer()` of serializable objects.
-if @kotlinx.serialization.Serializable class ** {
    public static ** INSTANCE;
}
-keepclasseswithmembers class <1> {
    public static <1> INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}

# @Serializable and @Polymorphic are used at runtime for polymorphic serialization.
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault

-dontwarn javax.servlet.ServletContainerInitializer
-dontwarn org.bouncycastle.jsse.BCSSLParameters
-dontwarn org.bouncycastle.jsse.BCSSLSocket
-dontwarn org.bouncycastle.jsse.provider.BouncyCastleJsseProvider
-dontwarn org.conscrypt.Conscrypt$Version
-dontwarn org.conscrypt.Conscrypt
-dontwarn org.conscrypt.ConscryptHostnameVerifier
-dontwarn org.openjsse.javax.net.ssl.SSLParameters
-dontwarn org.openjsse.javax.net.ssl.SSLSocket
-dontwarn org.openjsse.net.ssl.OpenJSSE
-dontwarn org.slf4j.impl.StaticLoggerBinder

## Logging (does not affect Timber)
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    ## Leave in release builds
    #public static int i(...);
    #public static int w(...);
    #public static int e(...);
}

# Generated automatically by the Android Gradle plugin.
-dontwarn java.beans.BeanDescriptor
-dontwarn java.beans.BeanInfo
-dontwarn java.beans.IntrospectionException
-dontwarn java.beans.Introspector
-dontwarn java.beans.PropertyDescriptor

# Keep all classes within the kuromoji package so Japanese kanji tokenization and dictionary loading work in release builds
-keep class com.atilika.kuromoji.** { *; }

## Queue Persistence Rules
# Keep queue-related classes to prevent serialization issues in release builds
-keep class com.sora.models.PersistQueue { *; }
-keep class com.sora.models.PersistPlayerState { *; }
-keep class com.sora.models.QueueData { *; }
-keep class com.sora.models.QueueType { *; }
-keep class com.sora.playback.queues.** { *; }

# Keep serialization methods for queue persistence
-keepclassmembers class * implements java.io.Serializable {
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
}

## Google Cast Rules
-keep class com.sora.cast.** { *; }
-keep class com.google.android.gms.cast.** { *; }
-keep class androidx.mediarouter.** { *; }

## JSoup re2j optional dependency
-dontwarn com.google.re2j.**

# Vibra fingerprint library
-keep class com.sora.recognition.VibraSignature { *; }
-keepclassmembers class com.sora.recognition.VibraSignature {
    native <methods>;
}

# Module store native signing bridge
-keep class com.sora.modules.browser.StoreSignature { *; }
-keepclassmembers class com.sora.modules.browser.StoreSignature {
    native <methods>;
}

## Modules from a zip and compiled .mochypck packs
# a pack's code reaches mochy through the bridge and serializable catalog/pack wire types
-keep class com.mochyy.mochymusic.module.bridge.shared.** { *; }
-keep class com.mochyy.mochymusic.module.catalog.** { *; }
-keep class com.mochyy.mochymusic.module.CatalogSessionConfig { *; }
-keep class com.sora.module.Integration** { *; }
-keep class com.mochyy.mochymusic.module.ResolvedLinkResult { *; }
-keep class com.sora.importer.ServiceHistoryArchive$** { *; }
-keep class com.sora.pack.** { *; }

## Ktor client engine (let r8 strip unused ktor openapi, network, and server packages)
-keep class io.ktor.client.engine.okhttp.** { *; }
-dontwarn io.ktor.**

## Shazam Models
-keep class com.music.shazamkit.models.** { *; }
-keepclassmembers class com.music.shazamkit.models.** {
    *;
}

## Kotlinx Serialization
-keepattributes *Annotation*
-keepclassmembers class com.music.shazamkit.models.** {
    *** Companion;
}
-keepclasseswithmembers class com.music.shazamkit.models.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# SMB remote libraries (smbj, the client Neiro speaks with): its SPNEGO/Kerberos
# authenticator reaches for org.ietf.jgss (a JDK class Android never ships) and
# its bundled mbassy bus reaches for javax.el — both optional paths this port
# never takes (guest/NTLM/basic auth only), so R8 is told to let them go.
-dontwarn org.ietf.jgss.**
-dontwarn javax.el.**
-dontwarn net.engio.mbassy.**
# smbj itself is reached only from SmbLibrary/SmbDataSource, R8 shrinks the rest
-keep class com.hierynomus.smbj.** { *; }

# TDLib (Telegram): the downloaded libtdjni.so binds to these classes and fields by name
-keep class org.drinkless.tdlib.** { *; }
-dontwarn org.drinkless.tdlib.**
-keep class kotlinx.telegram.core.** { *; }
-dontwarn kotlinx.telegram.core.**
