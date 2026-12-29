# Project-specific ProGuard / R8 keep rules for Xsoft CMMS

# Preserve stack trace metadata and generic/annotation info for reflection & crash reporting
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Firebase Core
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Cloud Firestore & POJO serialization
-keep class com.google.firebase.firestore.** { *; }
-keep class com.example.data.model.** { *; }

# Firebase AI Logic (Gemini)
-keep class com.google.ai.** { *; }
-keep class com.google.firebase.ai.** { *; }
-keepclassmembers class com.google.firebase.ai.** { *; }
-dontwarn com.google.firebase.ai.**

# Jetpack Credential Manager & Google ID
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**

# ARCore
-keep class com.google.ar.core.** { *; }
-keep class com.google.ar.** { *; }
-dontwarn com.google.ar.core.**

# CameraX
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**

# Kotlin Coroutines
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }
-dontwarn kotlinx.coroutines.**

# Reflection-driven domain & sync models
-keep class com.example.data.iot.SensorReading { *; }
-keep class com.example.data.sync.SyncOp { *; }

# Compose runtime
-keep class androidx.compose.runtime.** { *; }
-dontwarn androidx.compose.**

# Suppress harmless annotation warnings
-dontwarn org.jetbrains.annotations.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
