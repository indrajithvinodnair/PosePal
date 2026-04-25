package com.posepal.encouragement

/**
 * Offline bank of encouragement lines used when no Claude API key is configured.
 *
 * Lines are grouped by trigger type. Each call picks randomly within the group
 * to avoid repetition. The bank is deliberately varied in tone — some funny,
 * some direct, some just warm.
 *
 * Want to contribute? Add lines here and open a PR. Keep them under 12 words.
 * No "amazing!" No "great job!" No lies.
 */
object OfflineEncouragementBank {

    // Shown once when the app opens
    val OPENING = listOf(
        "No peace signs today. Let's get creative.",
        "Let's get you some shots you'll actually want to post.",
        "No bad angles today. We don't do that here.",
        "Ready when you are. Let's make this fun.",
        "Your camera is ready. So are you.",
    )

    // While guiding the user into the pose (score < 0.55)
    val NUDGE = listOf(
        "Almost. Keep going, you're closer than you think.",
        "Left arm up just a little. Trust me.",
        "Breathe out and let your shoulders drop.",
        "You've got this. Stop thinking, just move.",
        "Chin up. Not that much. Perfect.",
        "Relax your hands — they always betray us.",
        "Stop fixing it. You already look good.",
        "The camera's waiting. So's your best shot.",
        "Tilt your head just a tiny bit. There.",
        "You're overthinking the hands. Let them hang.",
        "A little weight on your back foot. Yes.",
        "Open up your chest. Own the space.",
    )

    // When alignment is getting close (score 0.55–0.85)
    val ALMOST = listOf(
        "Almost there. One small adjustment.",
        "You're so close. Just hold that.",
        "That's nearly it — tiny bit more.",
        "Getting warmer. Stay right there.",
        "Yes — keep going, don't move now.",
        "That's the vibe. Almost locked in.",
    )

    // When pose is perfectly matched (score >= 0.85)
    val LOCKED = listOf(
        "OKAY we are not doing re-takes. That was perfect.",
        "The camera is literally in love with you right now.",
        "That's your new profile picture. No arguments.",
        "Do not move. This is the one.",
        "Hold it. Hold it. Yes. Shoot.",
        "That's it. That is the pose. Don't blink.",
        "You just unlocked main character energy.",
        "Frame that. Seriously.",
    )

    // When user has been stuck for 8+ seconds
    val HESITATION = listOf(
        "You're not broken. The pose is just new.",
        "Forget the outline. Just feel it.",
        "Close your eyes, reset, start fresh.",
        "The overthinking is showing. Breathe.",
        "It's just a photo. You're already good at existing.",
        "Shake it out. Literally. Then try again.",
        "Here's a secret: nobody nails it first try.",
    )

    fun random(lines: List<String>): String =
        lines.random()
}
