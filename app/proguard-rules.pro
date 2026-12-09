# NTM Reader International — R8 rules for the release build.

# Own JNI bridges: native code binds to these exact class and method names.
-keep class com.ntmreader.international.EspeakNative { *; }
-keep class com.ntmreader.international.DjvuNative { *; }
-keep class com.ntmreader.international.MobiNative { *; }
-keepclasseswithmembernames class * { native <methods>; }

# sherpa-onnx: the native library reads config fields and constructs result objects by name.
-keep class com.k2fsa.sherpa.onnx.** { *; }

# ONNX Runtime (Glas BG): JNI looks up classes, fields and constructors by name.
-keep class ai.onnxruntime.** { *; }

# MuPDF and Tesseract: JNI callbacks into Java classes.
-keep class com.artifex.mupdf.fitz.** { *; }
-keep class com.googlecode.tesseract.android.** { *; }

# kotlinx.serialization: keep generated serializers of the app's @Serializable classes.
-keepclassmembers @kotlinx.serialization.Serializable class com.ntmreader.international.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.ntmreader.international.**$$serializer { *; }

# kXML pull parser (bundled org.xmlpull API is also on the platform).
-keep class org.kxml2.** { *; }
-dontwarn org.xmlpull.v1.**

# PDFBox-Android loads glyph lists, fonts and CMaps from resources by class.
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }

# Optional dependencies of libraries that are never used at run time.
-dontwarn com.gemalto.jp2.**
-dontwarn org.brotli.dec.**
-dontwarn com.github.luben.zstd.**
-dontwarn org.tukaani.xz.**
-dontwarn org.objectweb.asm.**
-dontwarn org.osgi.framework.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.slf4j.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn org.jspecify.annotations.**
-dontwarn com.google.re2j.**
-dontwarn javax.annotation.processing.**
-dontwarn javax.lang.model.**
