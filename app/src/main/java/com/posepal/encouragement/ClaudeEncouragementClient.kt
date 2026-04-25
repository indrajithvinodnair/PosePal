package com.posepal.encouragement

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Calls the Anthropic Messages API to generate context-aware encouragement lines.
 *
 * WHAT IS SENT TO THE API:
 *   A small JSON context object — trigger type, pose name, alignment score, attempt count.
 *   No images. No camera frames. No personal data. No location.
 *   See README.md for full privacy details.
 *
 * DEMO MODE:
 *   If [apiKey] is empty, this client is never called.
 *   [EncouragementEngine] falls back to [OfflineEncouragementBank] instead.
 *
 * RATE LIMITING:
 *   The engine debounces calls — max one per 4 seconds for NUDGE triggers,
 *   one call each for LOCKED and HESITATION.
 */
class ClaudeEncouragementClient(private val apiKey: String) {

    companion object {
        private const val API_URL = "https://api.anthropic.com/v1/messages"
        private const val MODEL   = "claude-haiku-4-5-20251001" // Fast + cheap for short responses

        private val SYSTEM_PROMPT = """
            You are a warm, funny best friend helping someone take great photos.
            
            Rules:
            - Maximum 12 words per response. No more.
            - Never say "amazing", "great job", "awesome", or "fantastic".
            - Be specific to the context given. Be real. Be slightly funny when it fits.
            - No emoji unless it genuinely fits.
            - No quotation marks in your response.
            - Respond with ONLY the encouragement line. Nothing else.
        """.trimIndent()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    /**
     * Generates one encouragement line for the given [context].
     * Returns null on any error — callers should fall back to offline bank.
     */
    suspend fun generate(context: EncouragementContext): String? = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext null

        val userMessage = buildUserMessage(context)

        val requestBody = ApiRequest(
            model    = MODEL,
            maxTokens = 60,  // 12 words max, 60 tokens is generous
            system   = SYSTEM_PROMPT,
            messages = listOf(ApiMessage(role = "user", content = userMessage))
        )

        val request = Request.Builder()
            .url(API_URL)
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .post(gson.toJson(requestBody).toRequestBody("application/json".toMediaType()))
            .build()

        try {
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return@withContext null

            val body = response.body?.string() ?: return@withContext null
            val parsed = gson.fromJson(body, ApiResponse::class.java)
            parsed.content.firstOrNull { it.type == "text" }?.text?.trim()

        } catch (e: Exception) {
            e.printStackTrace()
            null // Fall back to offline bank silently
        }
    }

    private fun buildUserMessage(ctx: EncouragementContext): String {
        return when (ctx.trigger) {
            EncouragementTrigger.OPENING ->
                "The user just opened the camera app. Give them a warm welcome line to loosen up."

            EncouragementTrigger.NUDGE ->
                "User is trying to match the '${ctx.poseName}' pose. Alignment score: ${(ctx.alignmentScore * 100).toInt()}%. " +
                "They've been trying for ${ctx.attempts} attempt(s). " +
                (ctx.weakestJoint?.let { "Their $it is the furthest off target. " } ?: "") +
                "Give a short guiding nudge."

            EncouragementTrigger.ALMOST ->
                "User is almost in the '${ctx.poseName}' pose — ${(ctx.alignmentScore * 100).toInt()}% there. Give an encouraging 'almost' line."

            EncouragementTrigger.LOCKED ->
                "User just perfectly matched the '${ctx.poseName}' pose. Celebrate it in one punchy line."

            EncouragementTrigger.HESITATION ->
                "User has been struggling with '${ctx.poseName}' for ${ctx.attempts} attempts. " +
                "They seem stuck. Give them a gentle reset line — funny or warm, not condescending."
        }
    }

    // ── API models ────────────────────────────────────────────────────────────

    private data class ApiRequest(
        @SerializedName("model")      val model: String,
        @SerializedName("max_tokens") val maxTokens: Int,
        @SerializedName("system")     val system: String,
        @SerializedName("messages")   val messages: List<ApiMessage>
    )

    private data class ApiMessage(
        @SerializedName("role")    val role: String,
        @SerializedName("content") val content: String
    )

    private data class ApiResponse(
        @SerializedName("content") val content: List<ContentBlock>
    )

    private data class ContentBlock(
        @SerializedName("type") val type: String,
        @SerializedName("text") val text: String = ""
    )
}
