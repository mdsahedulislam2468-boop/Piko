package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.PikoLanguage
import com.example.model.SocialPlatform
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiPostSuggestion(
    val title: String,
    val caption: String,
    val description: String,
    val hashtags: List<String>,
    val bestTimeHint: String
)

class PikoAiService {

    private val postSuggestionSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy concise post or video title (max 90 chars)"),
            "caption" to Schema.string(description = "Engaging social media caption tailored to target platforms"),
            "description" to Schema.string(description = "Extended description suitable for YouTube or Facebook"),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "5 to 10 relevant hashtags starting with #"
            ),
            "bestTimeHint" to Schema.string(description = "Recommended posting window and short rationale")
        )
    )

    private fun structuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = postSuggestionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryStructuredModel,
        fallback: GenerativeModel = fallbackStructuredModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generatePostSuggestion(
        topic: String,
        platforms: List<SocialPlatform>,
        language: PikoLanguage,
        imageBitmap: Bitmap? = null
    ): Result<AiPostSuggestion> {
        return try {
            val targetLanguage = if (language == PikoLanguage.BN) "Bengali (বাংলা)" else "English"
            val platformNames = platforms.joinToString(", ") { it.displayName }
                .ifBlank { "Facebook, Instagram, TikTok, YouTube" }
            val promptText = """
                You are PIKO, an expert social media strategist.
                Craft a high-converting post for platforms: $platformNames.
                Output language: $targetLanguage.
                Topic / context: ${topic.ifBlank { "Analyze the attached visual and write an engaging creator post." }}
                Respect character limits and include relevant hashtags starting with #.
            """.trimIndent()

            val promptContent = content {
                if (imageBitmap != null) {
                    image(imageBitmap)
                }
                text(promptText)
            }

            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty response."))
            }

            val json = JSONObject(jsonString)
            val hashtagsArr = json.optJSONArray("hashtags")
            val hashtags = buildList {
                if (hashtagsArr != null) {
                    for (i in 0 until hashtagsArr.length()) {
                        val tag = hashtagsArr.optString(i).trim()
                        if (tag.isNotBlank()) {
                            add(if (tag.startsWith("#")) tag else "#$tag")
                        }
                    }
                }
            }

            Result.success(
                AiPostSuggestion(
                    title = json.optString("title", "").trim(),
                    caption = json.optString("caption", "").trim(),
                    description = json.optString("description", "").trim(),
                    hashtags = hashtags,
                    bestTimeHint = json.optString("bestTimeHint", "").trim()
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI generation timed out after fallback attempt", e)
            Result.failure(IllegalStateException("AI request timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI generation failed", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "PikoAiService"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }
}
