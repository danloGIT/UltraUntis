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
-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

-dontnote kotlinx.serialization.SerializationKt
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.sapuseven.untis.**$$serializer { *; }
-keepclassmembers class com.sapuseven.untis.** {
    *** Companion;
}
-keepclasseswithmembers class com.sapuseven.untis.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}

-keep public class * extends androidx.lifecycle.ViewModel { *; }

# Keep Navigation NavTypes, domain models, API models & enums
-keep class com.sapuseven.untis.core.model.** { *; }
-keep class com.sapuseven.untis.core.api.mobile.model.** { *; }
-keep class com.sapuseven.untis.core.api.rest.** { *; }
-keep class org.openapitools.client.** { *; }
-keepclassmembers enum com.sapuseven.untis.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Protobuf models, navigation routes, Miuix UI & AGSL glass engine
-keep class * extends com.google.protobuf.GeneratedMessageLite { *; }
-keep class * extends com.google.protobuf.GeneratedMessageLite$Builder { *; }
-keep class com.sapuseven.compose.protostore.** { *; }
-keep class com.sapuseven.untis.worker.** { *; }
-keep class com.sapuseven.untis.core.database.** { *; }
-keep class com.journeyapps.barcodescanner.** { *; }
-keep class com.sapuseven.untis.feature.**.navigation.** { *; }
-keep class top.yukonga.miuix.** { *; }
-keep class com.sapuseven.untis.core.ui.glass.** { *; }
-keep class com.sapuseven.untis.updater.** { *; }
-keep class com.sapuseven.untis.core.domain.updater.** { *; }
-keep class com.mikepenz.aboutlibraries.** { *; }

# Please add these rules to your existing keep rules in order to suppress warnings.
# This is generated automatically by the Android Gradle plugin.
-dontwarn org.bouncycastle.jsse.BCSSLParameters
-dontwarn org.bouncycastle.jsse.BCSSLSocket
-dontwarn org.bouncycastle.jsse.provider.BouncyCastleJsseProvider
-dontwarn org.conscrypt.Conscrypt$Version
-dontwarn org.conscrypt.Conscrypt
-dontwarn org.conscrypt.ConscryptHostnameVerifier
-dontwarn org.openjsse.javax.net.ssl.SSLParameters
-dontwarn org.openjsse.javax.net.ssl.SSLSocket
-dontwarn org.openjsse.net.ssl.OpenJSSE
-dontwarn com.google.auto.service.AutoService
-dontwarn javax.lang.model.SourceVersion
-dontwarn javax.lang.model.element.AnnotationMirror
-dontwarn javax.lang.model.element.AnnotationValue
-dontwarn javax.lang.model.element.Element
-dontwarn javax.lang.model.element.ElementKind
-dontwarn javax.lang.model.element.ElementVisitor
-dontwarn javax.lang.model.element.ExecutableElement
-dontwarn javax.lang.model.element.Modifier
-dontwarn javax.lang.model.element.Name
-dontwarn javax.lang.model.element.PackageElement
-dontwarn javax.lang.model.element.TypeElement
-dontwarn javax.lang.model.element.TypeParameterElement
-dontwarn javax.lang.model.element.VariableElement
-dontwarn javax.lang.model.type.ArrayType
-dontwarn javax.lang.model.type.DeclaredType
-dontwarn javax.lang.model.type.ExecutableType
-dontwarn javax.lang.model.type.TypeKind
-dontwarn javax.lang.model.type.TypeMirror
-dontwarn javax.lang.model.type.TypeVariable
-dontwarn javax.lang.model.type.TypeVisitor
-dontwarn javax.lang.model.util.AbstractAnnotationValueVisitor8
-dontwarn javax.lang.model.util.AbstractTypeVisitor8
-dontwarn javax.lang.model.util.ElementFilter
-dontwarn javax.lang.model.util.Elements
-dontwarn javax.lang.model.util.SimpleElementVisitor8
-dontwarn javax.lang.model.util.SimpleTypeVisitor7
-dontwarn javax.lang.model.util.SimpleTypeVisitor8
-dontwarn javax.lang.model.util.Types
-dontwarn javax.tools.Diagnostic$Kind
-dontwarn org.slf4j.impl.StaticLoggerBinder
