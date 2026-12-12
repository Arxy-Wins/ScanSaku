# Libraries that look classes up by name at run time. Keep them whole; the size cost is small next to the risk.

# BouncyCastle: providers and algorithms are found by name (digital signatures, FR-085).
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**

# PdfBox-Android: fonts, filters, and resources are found by name.
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }
-keep class com.tom_roush.harmony.** { *; }
-dontwarn com.tom_roush.**
-dontwarn org.apache.**
-dontwarn javax.xml.**
-dontwarn org.w3c.dom.**
-dontwarn org.xml.sax.**
-dontwarn org.ietf.jgss.**
-dontwarn javax.naming.**
-dontwarn org.slf4j.**

# OpenCV calls Java from native code and the other way round.
-keep class org.opencv.** { *; }
-dontwarn org.opencv.**

# Classes the OS creates by name from the manifest and the notices.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepattributes SourceFile,LineNumberTable

# kotlinx.serialization: serializers are found through Companion and $serializer classes by name.
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class **$$serializer { *; }
-keepclasseswithmembers class ** {
    kotlinx.serialization.KSerializer serializer(...);
}
-dontnote kotlinx.serialization.**

# The app's own code is small next to the libraries; keeping it whole avoids more name-based surprises
# (ViewModels, serialized data, file names).
-keep class id.pribadi.scansaku.** { *; }

# ML Kit finds its components through registrars named in the manifest; renaming them breaks TextRecognition.getClient.
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_** { *; }
-keep class com.google.android.odml.** { *; }
-keep class com.google.firebase.components.** { *; }
-keep class * implements com.google.firebase.components.ComponentRegistrar { *; }
-keep class * implements com.google.mlkit.common.sdkinternal.MlKitComponentRegistrar { *; }
-dontwarn com.google.mlkit.**
