# Project-specific R8 rules.
# Android, Compose, Room, and other dependencies contribute their own consumer
# rules. Keep this file limited to code reached through annotations or the
# PDFBox public API used by the app.

# Room discovers database metadata and generated implementations through annotations.
-keep @androidx.room.Entity class com.example.data.local.** { *; }
-keep @androidx.room.Dao interface com.example.data.local.** { *; }
-keep @androidx.room.Database class com.example.data.local.** { *; }
-keep class com.example.data.local.BayanDatabase_Impl { *; }

# PDF extraction is the only PDFBox integration in the app. Keep the entry points
# and their public members; allow R8 to remove unrelated implementation code.
-keep class com.tom_roush.pdfbox.android.PDFBoxResourceLoader { public *; }
-keep class com.tom_roush.pdfbox.pdmodel.PDDocument { public *; }
-keep class com.tom_roush.pdfbox.text.PDFTextStripper { public *; }

# PDFBox can reference the optional JPEG2000 codec when that codec is not packaged.
# PDF extraction of ordinary PDFs does not require it, so silence only this optional
# reference instead of keeping or adding the large codec dependency.
-dontwarn com.gemalto.jp2.**

# Preserve useful line information in release crash reports without retaining
# source file names or disabling code shrinking.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
