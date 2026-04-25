package com.posepal.recommendation

/**
 * Selects the most appropriate pose template for the current context.
 *
 * Strategy:
 *   1. Filter templates by camera direction (front/rear)
 *   2. Score each template by scene tag overlap with ML Kit labels
 *   3. Return the best match, cycling through difficulty levels on each call
 *      so users get variety across a session
 */
class PoseRecommender(private val library: PoseLibrary) {

    // Tracks which pose index we're at per scene to avoid always suggesting the same one
    private val sessionRotation = mutableMapOf<String, Int>()

    /**
     * Returns the best pose template for the given context.
     *
     * @param sceneLabels   Labels from ML Kit image classifier (e.g. ["outdoor", "sky", "beach"])
     * @param isFrontCamera Whether the front camera is active
     * @param forceRefresh  If true, advances to the next pose in the rotation
     */
    fun recommend(
        sceneLabels: List<String>,
        isFrontCamera: Boolean,
        forceRefresh: Boolean = false
    ): PoseTemplate? {
        val sceneTags = mapLabelsToTags(sceneLabels, isFrontCamera)
        val candidates = library.forScene(sceneTags, isFrontCamera)
            .ifEmpty { library.forScene(emptyList(), isFrontCamera) } // fallback: any pose

        if (candidates.isEmpty()) return null

        // Build a rotation key from the scene context
        val rotationKey = sceneTags.sorted().joinToString("+") + if (isFrontCamera) "_front" else "_rear"

        val currentIndex = sessionRotation.getOrDefault(rotationKey, 0)
        if (forceRefresh) {
            sessionRotation[rotationKey] = (currentIndex + 1) % candidates.size
        }

        return candidates[sessionRotation.getOrDefault(rotationKey, 0) % candidates.size]
    }

    /**
     * Maps raw ML Kit image labels to our scene tag vocabulary.
     * ML Kit returns labels like "Sky", "Tree", "Person", "Beach" — we map these
     * to our internal SceneTag constants.
     */
    private fun mapLabelsToTags(labels: List<String>, isFrontCamera: Boolean): List<String> {
        val tags = mutableListOf<String>()

        val lowerLabels = labels.map { it.lowercase() }

        if (isFrontCamera) tags.add(SceneTag.SELFIE)

        for (label in lowerLabels) {
            when {
                label.contains("beach") || label.contains("sea") || label.contains("ocean")
                                          -> tags.add(SceneTag.BEACH)
                label.contains("outdoor") || label.contains("sky") || label.contains("tree") || label.contains("nature")
                                          -> tags.add(SceneTag.OUTDOOR)
                label.contains("indoor") || label.contains("room") || label.contains("building") || label.contains("wall")
                                          -> tags.add(SceneTag.INDOOR)
                label.contains("street") || label.contains("city") || label.contains("urban") || label.contains("road")
                                          -> tags.add(SceneTag.URBAN)
                label.contains("portrait") || label.contains("face") || label.contains("person")
                                          -> tags.add(SceneTag.PORTRAIT)
                label.contains("action") || label.contains("sport") || label.contains("run")
                                          -> tags.add(SceneTag.ACTION)
            }
        }

        // Deduplicate
        return tags.distinct().ifEmpty { listOf(if (isFrontCamera) SceneTag.SELFIE else SceneTag.PORTRAIT) }
    }
}
