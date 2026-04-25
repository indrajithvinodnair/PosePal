package com.posepal.ui.theme

import androidx.compose.ui.graphics.Color

// ── Base ──────────────────────────────────────────────────────────────────────
val DarkBackground  = Color(0xFF080808)   // near-black, deep camera feel
val SurfaceDark     = Color(0xFF1C1C1E)   // card / input backgrounds
val SurfaceMid      = Color(0xFF2C2C2E)   // slightly elevated surfaces

// ── Accent ───────────────────────────────────────────────────────────────────
val AccentGold      = Color(0xFFFFD166)   // primary CTA, active states, app name
val AccentGreen     = Color(0xFF06D6A0)   // pose aligned / success states
val AccentAmber     = Color(0xFFFFA62B)   // "almost there" mid-alignment state
val AccentRed       = Color(0xFFEF476F)   // joint off-target

// ── Text ─────────────────────────────────────────────────────────────────────
val TextPrimary     = Color(0xFFFFFFFF)
val TextSecondary   = Color(0xFF8E8E93)
val TextHint        = Color(0xFF48484A)

// ── Overlay (Phase B — skeleton drawing) ─────────────────────────────────────
val SkeletonGhost   = Color(0xCCFFFFFF)   // target pose outline
val SkeletonLive    = Color(0xFF06D6A0)   // user's current joints when aligned
val SkeletonWarn    = Color(0xFFFFA62B)   // joints mid-alignment
val SkeletonOff     = Color(0xFFEF476F)   // joints far from target
