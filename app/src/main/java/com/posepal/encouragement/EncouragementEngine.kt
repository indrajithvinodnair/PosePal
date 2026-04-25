package com.posepal.encouragement

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class EncouragementTrigger {
    OPENING,      // App just opened
    NUDGE,        // Active guidance (score < 0.55)
    ALMOST,       // Getting close (score 0.55-0.85)
    LOCKED,       // Pose perfectly matched (score >= 0.85)
    HESITATION    // Stuck for too long
}

data class EncouragementContext(
    val trigger: EncouragementTrigger,
    val poseName: String = "",
    val alignmentScore: Float = 0f,
    val attempts: Int = 0,
    val weakestJoint: String? = null
)

/**
 * Orchestrates when and what encouragement is shown.
 *
 * Handles:
 *   - Debouncing (NUDGE calls max every 4s)
 *   - Hesitation detection (no progress for 8s)
 *   - API calls with offline fallback
 *   - State exposure via [currentLine] StateFlow
 *
 * Usage:
 *   engine.onAlignmentUpdate(score, poseName, weakestJoint)
 *   // Observe engine.currentLine in Compose
 */
class EncouragementEngine(
    apiKey: String,
    private val scope: CoroutineScope
) {
    private val claudeClient = ClaudeEncouragementClient(apiKey)

    private val _currentLine = MutableStateFlow<String?>(null)
    val currentLine: StateFlow<String?> = _currentLine

    // Debounce tracking
    private var lastNudgeTimeMs    = 0L
    private var lastScore          = 0f
    private var stuckSinceMs       = 0L
    private var stuckBaselineScore = 0f
    private var attemptCount       = 0
    private var lastLockedPose     = ""

    private val nudgeDebounceMs   = 4_000L
    private val hesitationTrigMs  = 8_000L

    init {
        // Fire opening line immediately
        fireOpening()
    }

    /**
     * Call this every time a new alignment score arrives from [AlignmentScorer].
     * The engine decides whether to generate a new line based on timing and state.
     */
    fun onAlignmentUpdate(
        score: Float,
        poseName: String,
        weakestJoint: String?
    ) {
        val now = System.currentTimeMillis()

        // ── LOCKED ────────────────────────────────────────────────────────────
        if (score >= 0.85f && poseName != lastLockedPose) {
            lastLockedPose = poseName
            fire(EncouragementContext(
                trigger        = EncouragementTrigger.LOCKED,
                poseName       = poseName,
                alignmentScore = score,
                attempts       = attemptCount
            ))
            return
        }

        // ── HESITATION ────────────────────────────────────────────────────────
        if (score < 0.55f) {
            if (stuckSinceMs == 0L) {
                stuckSinceMs       = now
                stuckBaselineScore = score
            }
            val stuckDuration = now - stuckSinceMs
            val scoreDelta    = Math.abs(score - stuckBaselineScore)
            if (scoreDelta < 0.03f && stuckDuration > hesitationTrigMs) {
                stuckSinceMs = now  // re-arm from now, not a future timestamp
                fire(EncouragementContext(
                    trigger        = EncouragementTrigger.HESITATION,
                    poseName       = poseName,
                    alignmentScore = score,
                    attempts       = attemptCount
                ))
                return
            }
        } else {
            stuckSinceMs = 0L
        }

        // ── ALMOST ────────────────────────────────────────────────────────────
        if (score in 0.55f..0.85f && (now - lastNudgeTimeMs) > nudgeDebounceMs) {
            lastNudgeTimeMs = now
            attemptCount++
            fire(EncouragementContext(
                trigger        = EncouragementTrigger.ALMOST,
                poseName       = poseName,
                alignmentScore = score
            ))
            return
        }

        // ── NUDGE ─────────────────────────────────────────────────────────────
        if (score < 0.55f && (now - lastNudgeTimeMs) > nudgeDebounceMs) {
            lastNudgeTimeMs = now
            attemptCount++
            fire(EncouragementContext(
                trigger        = EncouragementTrigger.NUDGE,
                poseName       = poseName,
                alignmentScore = score,
                attempts       = attemptCount,
                weakestJoint   = weakestJoint
            ))
        }

        lastScore = score
    }

    fun resetForNewPose() {
        lastLockedPose     = ""
        stuckSinceMs       = 0L
        stuckBaselineScore = 0f
        attemptCount       = 0
    }

    // ── Internal ──────────────────────────────────────────────────────────────

    private fun fireOpening() {
        scope.launch {
            val line = generateLine(
                EncouragementContext(trigger = EncouragementTrigger.OPENING)
            )
            _currentLine.value = line
            // Clear after 4 seconds so it doesn't linger
            delay(4_000)
            _currentLine.value = null
        }
    }

    private fun fire(context: EncouragementContext) {
        scope.launch {
            val line = generateLine(context)
            _currentLine.value = line
            // Display durations per trigger type
            val displayMs = when (context.trigger) {
                EncouragementTrigger.LOCKED      -> 5_000L
                EncouragementTrigger.HESITATION  -> 5_000L
                EncouragementTrigger.ALMOST      -> 3_000L
                else                             -> 3_500L
            }
            delay(displayMs)
            // Only clear if this line is still showing (a newer line may have replaced it)
            if (_currentLine.value == line) _currentLine.value = null
        }
    }

    private suspend fun generateLine(context: EncouragementContext): String {
        // Try Claude API first, fall back to offline bank
        val claudeLine = claudeClient.generate(context)
        if (!claudeLine.isNullOrBlank()) return claudeLine

        return when (context.trigger) {
            EncouragementTrigger.OPENING     -> OfflineEncouragementBank.random(OfflineEncouragementBank.OPENING)
            EncouragementTrigger.NUDGE       -> OfflineEncouragementBank.random(OfflineEncouragementBank.NUDGE)
            EncouragementTrigger.ALMOST      -> OfflineEncouragementBank.random(OfflineEncouragementBank.ALMOST)
            EncouragementTrigger.LOCKED      -> OfflineEncouragementBank.random(OfflineEncouragementBank.LOCKED)
            EncouragementTrigger.HESITATION  -> OfflineEncouragementBank.random(OfflineEncouragementBank.HESITATION)
        }
    }
}
