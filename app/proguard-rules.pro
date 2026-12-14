# RapidRead release rules (RR-T21)

# PDFBox-Android (com.tom-roush) loads fonts, filters, glyph lists and colour spaces by reflection
# and from bundled assets, so keep it whole rather than chase each class.
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }
-keep class com.tom_roush.harmony.** { *; }
-keep class org.apache.harmony.awt.** { *; }
-dontwarn com.tom_roush.**

# Optional PDFBox dependencies that are not on Android
-dontwarn javax.**
-dontwarn java.awt.**
-dontwarn org.bouncycastle.**
-dontwarn com.gemalto.jp2.**
-dontwarn org.apache.commons.logging.**

# Keep line numbers so mapping.txt gives readable crash stack traces on Play
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Kotlin / coroutines / DataStore ship their own consumer rules; these only silence optional refs.
-dontwarn kotlinx.coroutines.debug.**
-dontwarn org.jetbrains.annotations.**
