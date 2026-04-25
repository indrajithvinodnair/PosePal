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

# Keep the private inner model classes used for API JSON and pose template JSON.
# Without this, R8 strips them entirely because no public code references them
# by name — they are only accessed via Gson reflection.
-keep class com.posepal.encouragement.ClaudeEncouragementClient$** { *; }
-keep class com.posepal.recommendation.PoseLibrary$** { *; }

# ── MediaPipe ─────────────────────────────────────────────────────────────────
# MediaPipe Tasks loads JNI bindings, native delegates, and option classes via
# reflection. Stripping anything from its package breaks pose detection silently
# at runtime (no crash, just no results).
-keep class com.google.mediapipe.** { *; }
-dontwarn com.google.mediapipe.**

# ── Retrofit ──────────────────────────────────────────────────────────────────
# Retrofit ≥ 2.6 ships its own consumer ProGuard rules inside the AAR, so these
# are a belt-and-suspenders backup for edge cases.
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-dontwarn retrofit2.**

# ── OkHttp + Okio ─────────────────────────────────────────────────────────────
# OkHttp ≥ 4.x ships consumer rules; suppress residual warnings here.
-dontwarn okhttp3.**
-dontwarn okio.**

# ── Kotlin coroutines ─────────────────────────────────────────────────────────
-keep class kotlin.coroutines.Continuation
-keepclassmembernames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepclassmembernames class kotlinx.coroutines.CoroutineExceptionHandler {}
