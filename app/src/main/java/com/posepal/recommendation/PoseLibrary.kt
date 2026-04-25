package com.posepal.recommendation

import android.content.Context
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import com.posepal.model.PoseLandmark

/**
 * Loads all pose templates from assets/poses/.
 * Each .json file in that directory is parsed and added to the library.
 *
 * This is loaded once at startup. Templates are immutable at runtime.
 */
class PoseLibrary(private val context: Context) {

    private val gson = Gson()

    val allPoses: List<PoseTemplate> by lazy { loadAll() }

    private fun loadAll(): List<PoseTemplate> {
        val results = mutableListOf<PoseTemplate>()
        val poseFiles = context.assets.list("poses") ?: return emptyList()

        for (filename in poseFiles) {
            if (!filename.endsWith(".json")) continue
            try {
                val json = context.assets.open("poses/$filename")
                    .bufferedReader().readText()
                val raw = gson.fromJson(json, RawPoseTemplate::class.java)
                results.add(raw.toDomain())
            } catch (e: Exception) {
                e.printStackTrace() // Skip malformed templates, don't crash
            }
        }

        return results.sortedBy { it.difficulty } // easy first
    }

    /** Returns all templates matching ANY of the given scene tags. */
    fun forScene(tags: List<String>, isFrontCamera: Boolean): List<PoseTemplate> {
        val cameraFilter = if (isFrontCamera) listOf("front", "both") else listOf("rear", "both")
        return allPoses.filter { template ->
            cameraFilter.contains(template.camera) &&
            (template.sceneTags.isEmpty() || template.sceneTags.any { it in tags })
        }
    }

    // ── Raw JSON model (Gson deserialization) ─────────────────────────────────

    private data class RawLandmark(
        @SerializedName("x") val x: Float,
        @SerializedName("y") val y: Float,
        @SerializedName("visibility") val visibility: Float = 1f
    )

    private data class RawPoseTemplate(
        @SerializedName("id")          val id: String,
        @SerializedName("name")        val name: String,
        @SerializedName("sceneTags")   val sceneTags: List<String>,
        @SerializedName("camera")      val camera: String,
        @SerializedName("difficulty")  val difficulty: String,
        @SerializedName("landmarks")   val landmarks: Map<String, RawLandmark>,
        @SerializedName("nudgeHints")  val nudgeHints: Map<String, String>?
    ) {
        fun toDomain() = PoseTemplate(
            id         = id,
            name       = name,
            sceneTags  = sceneTags,
            camera     = camera,
            difficulty = difficulty,
            landmarks  = landmarks.mapValues { (_, v) -> PoseLandmark(v.x, v.y, v.visibility) },
            nudgeHints = nudgeHints ?: emptyMap()
        )
    }
}
