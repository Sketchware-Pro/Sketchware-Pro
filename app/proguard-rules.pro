# ============================================================================
# R8 / ProGuard Rules
# Mode: Unused Code Shrinking + Bytecode Optimization (STRICTLY NO OBFUSCATION)
# ============================================================================

# ----------------------------------------------------------------------------
# 1. Obfuscation & Renaming Disablement
# ----------------------------------------------------------------------------
# Strictly prevent R8/ProGuard from obfuscating or renaming ANY class, method, or field name
-dontobfuscate

# Preserve stack traces, line numbers, parameter names, generic signatures, and inner class structures
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,*Annotation*,Exceptions,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,PermittedSubclasses,Record

# Preserve original source file names for crash reports
-renamesourcefileattribute SourceFile

# ----------------------------------------------------------------------------
# 2. Bytecode Optimization Configuration
# ----------------------------------------------------------------------------
# Strictly disable bytecode optimizations to prevent horizontal class merging, method inlining,
# and member rebinding bugs on ART/Dalvik (e.g. NoSuchMethodError / IllegalAccessError)
-dontoptimize

# ----------------------------------------------------------------------------
# 3. Android Components & Application Lifecycle
# ----------------------------------------------------------------------------
-keep class * extends android.app.Activity { <init>(...); }
-keep class * extends android.app.Service { <init>(...); }
-keep class * extends android.content.BroadcastReceiver { <init>(...); }
-keep class * extends android.content.ContentProvider { <init>(...); }
-keep class * extends android.app.Application { <init>(...); }
-keep class * extends android.view.View { <init>(...); }
-keep class * extends android.preference.Preference { <init>(...); }
-keep class * extends androidx.preference.Preference { <init>(...); }
-keep class * extends androidx.fragment.app.Fragment { <init>(...); }
-keep class * extends androidx.recyclerview.widget.RecyclerView$ViewHolder { <init>(...); }

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# ----------------------------------------------------------------------------
# 4. BuildConfig Constants (R classes inlining enabled for R8)
# ----------------------------------------------------------------------------
-keep class **.BuildConfig { *; }

# ----------------------------------------------------------------------------
# 5. Sketchware Data Beans, Models & Core Packages
# ----------------------------------------------------------------------------
-keep class com.besome.sketch.beans.** { *; }
-keep class mod.** { *; }
-keep class dev.aldi.sayuti.** { *; }
-keep class a.a.a.** { *; }
-keep class next.sketchware.** { *; }
-keep class pro.sketchware.** { *; }

# ----------------------------------------------------------------------------
# 6. Gson & JSON Serialization Models, Parcelable & Serializable
# ----------------------------------------------------------------------------
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.google.gson.** { *; }

# Preserve standard Java serialization members without keeping whole classes/methods
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
    *;
}
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ----------------------------------------------------------------------------
# 7. In-App Compilers & Runtime Tooling (StringFog, ASM, ECJ, D8/R8, ZipAlign, Signer)
# ----------------------------------------------------------------------------
-keep class com.github.megatronking.stringfog.** { *; }
-keep class org.objectweb.asm.** { *; }
-keep class org.eclipse.jdt.** { *; }
-keep class com.android.tools.r8.** { *; }
-keep class com.android.apksig.** { *; }
-keep class com.android.dx.** { *; }
-keep class com.android.dex.** { *; }
-keep class org.conscrypt.** { *; }
-keep class com.caverock.androidsvg.** { *; }
-keep class com.github.Iyxan23.zipalign.** { *; }
-keep class io.github.rosemoe.sora.** { *; }
-keep class kellinwood.security.zipsigner.** { *; }

# ----------------------------------------------------------------------------
# 8. Cryptographic Libraries (BouncyCastle, SCPKIX, Woodstox)
# ----------------------------------------------------------------------------
-keep class org.bouncycastle.** { *; }
-keep class org.spongycastle.** { *; }
-keep class com.fasterxml.woodstox.** { *; }
-keep class javax.xml.stream.** { *; }

# ----------------------------------------------------------------------------
# 9. Third-Party Consumer ProGuard Rules
# ----------------------------------------------------------------------------
-keep class androidx.** { *; }
-keep interface androidx.** { *; }
-dontwarn androidx.**
-keep class com.google.android.material.** { *; }
-dontwarn com.google.android.material.**

# ----------------------------------------------------------------------------
# 10. Suppress Warnings for Optional Desktop JVM & Internal Third-Party Classes
# ----------------------------------------------------------------------------
-dontwarn org.eclipse.jdt.**
-dontwarn org.jaxen.**
-dontwarn org.jetbrains.annotations.**
-dontwarn org.slf4j.**
-dontwarn org.tukaani.xz.**
-dontwarn sun.misc.**
-dontwarn sun.reflect.**
-dontwarn sun.security.**
-dontwarn nbjavac.**
-dontwarn com.android.sdklib.**
-dontwarn org.jdom2.**
-dontwarn org.apache.commons.compress.**
-dontwarn org.codehaus.stax2.**
-dontwarn org.xmlpull.v1.**
-dontwarn org.kxml2.**

# Suppress optional Desktop Java SE packages and optional logger bridges
-dontwarn java.lang.module.**
-dontwarn java.rmi.**
-dontwarn javax.management.**
-dontwarn javax.naming.**
-dontwarn javax.script.**
-dontwarn javax.swing.**
-dontwarn kotlin.annotations.**
-dontwarn kotlinx.coroutines.internal.intellij.**
-dontwarn org.apache.log.**
-dontwarn org.apache.log4j.**
-dontwarn org.apache.logging.log4j.**

# ----------------------------------------------------------------------------
# 11. R8 Auto-Generated Missing Rules (Optional Desktop/Tools Classes)
# ----------------------------------------------------------------------------
-dontwarn a.a.a.IB
-dontwarn a.a.a.kB
-dontwarn a.a.a.lB
-dontwarn a.a.a.tB
-dontwarn aQute.**
-dontwarn com.android.tools.r8.**
-dontwarn com.google.auto.**
-dontwarn com.google.protobuf.**
-dontwarn com.ibm.icu.**
-dontwarn com.intellij.**
-dontwarn com.sun.**
-dontwarn java.applet.**
-dontwarn java.awt.**
-dontwarn java.beans.**
-dontwarn java.lang.Module
-dontwarn java.lang.management.**
-dontwarn kotlin.**
-dontwarn javassist.**

# ----------------------------------------------------------------------------
# 12. XML Parsers & DOM Interfaces (Prevent R8 Return Type Narrowing Crash)
# ----------------------------------------------------------------------------
-keep class javax.xml.parsers.** { *; }
-keep class javax.xml.transform.** { *; }
-keep interface org.w3c.dom.** { *; }
-keep interface org.xml.sax.** { *; }





# ----------------------------------------------------------------------------
# 13. TextMate engine (tm4e) & regex runtime
# The sora-editor language-textmate AAR vendors the tm4e engine under
# org.eclipse.tm4e.** (it is not a separate artifact). It is driven at runtime
# via Gson deserialization (languages.json, theme files) and joni/jcodings
# (Onigmo port) regex matching. R8 member shrinking breaks that in release
# builds, TextMateLanguage.create() fails, and the editor silently falls back
# to EmptyLanguage: the theme background still applies, but no token colors.
# ----------------------------------------------------------------------------
-keep class org.eclipse.tm4e.** { *; }
-keep class org.joni.** { *; }
-keep class org.jcodings.** { *; }
-dontwarn org.eclipse.tm4e.**
-dontwarn org.joni.**
-dontwarn org.jcodings.**

-keep class org.xml.sax.** { *; }
-keepclassmembers class org.xml.sax.** { *; }
-keep class org.xml.sax.helpers.** { *; }
-keepclassmembers class org.xml.sax.helpers.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-keep class org.jetbrains.kotlin.ir.** { *; }

# ----------------------------------------------------------------------------
# 14. Bundletool & Protobuf Generated Messages (AAB Export)
# Bundletool uses Protobuf FieldAccessorTable reflection on generated message,
# builder, and enum classes (e.g., Config$BundleConfig$Builder.setBundletool
# and Config$BundleConfig$BundleType.valueOf).
# ----------------------------------------------------------------------------
-keepclassmembers class * extends com.google.protobuf.GeneratedMessage {
    <fields>;
    <methods>;
}
-keepclassmembers class * extends com.google.protobuf.GeneratedMessage$Builder {
    <fields>;
    <methods>;
}
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageV3 {
    <fields>;
    <methods>;
}
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageV3$Builder {
    <fields>;
    <methods>;
}
-keepclassmembers class * implements com.google.protobuf.ProtocolMessageEnum {
    <fields>;
    <methods>;
}
-keepclassmembers class * implements com.google.protobuf.Internal$EnumLite {
    <fields>;
    <methods>;
}

# ----------------------------------------------------------------------------
# 15. DependencyResolver (Jackson XML Deserialization)
# Repository.checkExists() deserializes maven-metadata.xml and POM files into
# org.cosmic.ide.dependency.resolver.api.* via Jackson; R8 shrinking breaks
# those models and causes checkExists() to catch and return false for all repos.
# ----------------------------------------------------------------------------
-keep class org.cosmic.ide.dependency.resolver.** { *; }

# ----------------------------------------------------------------------------
# 16. Embedded Kotlin Compiler (kotlinc) Reflection
# kotlinc reflects on @Argument annotations, kotlin.Metadata, and PSI/stub
# element constructors (e.g., KtClass.<init>(ASTNode)). Keeping all of
# org.jetbrains.kotlin.** matches ECJ (org.eclipse.jdt.**) in section 7 and
# prevents R8 shrinking crashes during Kotlin compilation.
# ----------------------------------------------------------------------------
-keep class kotlin.** { *; }
-keep class org.jetbrains.kotlin.** { *; }
-keep class com.intellij.** { *; }
-dontwarn org.jetbrains.kotlin.buildtools.internal.cri.**
