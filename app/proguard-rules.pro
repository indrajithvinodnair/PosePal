# ══════════════════════════════════════════════════════════════════════════════
# PosePal ProGuard / R8 rules
#
# minifyEnabled is false in build.gradle for v0.1.0 so these rules are latent.
# Set minifyEnabled true in the release buildType before final sign-off.
# ══════════════════════════════════════════════════════════════════════════════

# ── Annotations (required by Gson and Kotlin reflection) ─────────────────────
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes SourceFile,LineNumberTable
-keepattributes Exceptions

# ── Gson reflective models ────────────────────────────────────────────────────
# Retain every field annotated with @SerializedName so Gson reads/writes the
# correct JSON key names after R8 renames or removes unused fields.
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Keep the private inner model classes used for pose template JSON. Without this,
# R8 strips them because no public code references them by name — they're only
# accessed via Gson reflection.
-keep class com.posepal.recommendation.PoseLibrary$** { *; }

# ── MediaPipe ─────────────────────────────────────────────────────────────────
# MediaPipe Tasks loads JNI bindings, native delegates, and option classes via
# reflection. Stripping anything from its package breaks pose detection silently
# at runtime (no crash, just no results).
-keep class com.google.mediapipe.** { *; }
-dontwarn com.google.mediapipe.**

# ── Kotlin coroutines ─────────────────────────────────────────────────────────
-keep class kotlin.coroutines.Continuation
-keepclassmembernames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepclassmembernames class kotlinx.coroutines.CoroutineExceptionHandler {}
