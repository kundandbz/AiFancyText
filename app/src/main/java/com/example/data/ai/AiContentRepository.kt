package com.example.data.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.domain.UnicodeFontEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiContentRepository"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class SocialPlatformSpec(
    val id: String,
    val name: String,
    val handlePrefix: String,
    val charLimit: Int
)

data class GeneratedBioItem(
    val title: String,
    val bioText: String,
    val vibeLabel: String,
    val isFromAi: Boolean
)

data class AiGamerAliasItem(
    val name: String,
    val styleHint: String,
    val isFromAi: Boolean
)

class AiContentRepository(
    private val context: Context
) {
    companion object {
        val socialPlatforms = listOf(
            SocialPlatformSpec("instagram", "Instagram", "@", 150),
            SocialPlatformSpec("tiktok", "TikTok", "@", 80),
            SocialPlatformSpec("threads", "Threads", "@", 160),
            SocialPlatformSpec("x", "X / Twitter", "@", 160),
            SocialPlatformSpec("discord", "Discord", "", 190)
        )

        val bioVibes = listOf(
            "Aesthetic",
            "Creator",
            "Gamer",
            "Minimalist",
            "Business",
            "Developer",
            "Music",
            "Fitness"
        )
    }

    private val bioResponseSchema = Schema.obj(
        properties = mapOf(
            "bios" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short 2-3 word label for this bio variation"),
                        "bioText" to Schema.string(description = "Complete social media bio strictly within character limit"),
                        "vibeLabel" to Schema.string(description = "1-2 word tone tag such as Clean, Bold, Dreamy")
                    )
                ),
                description = "Exactly 4 distinct, creative social media bio variations"
            )
        )
    )

    private val gamerAliasSchema = Schema.obj(
        properties = mapOf(
            "aliases" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Creative stylized gamer nickname ready to copy"),
                        "styleHint" to Schema.string(description = "Short style tag like Esports, Cyber, Stealth")
                    )
                ),
                description = "Exactly 6 creative gamer tags"
            )
        )
    )

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        temp: Float
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            temperature = temp
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    // Lazy initialization with primary (gemini-4-hydrogen, LOW) + fallback (gemini-3.5-flash-lite, MINIMAL)
    private val primaryBioModel by lazy {
        createStructuredModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, bioResponseSchema, 0.9f)
    }
    private val fallbackBioModel by lazy {
        createStructuredModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, bioResponseSchema, 0.9f)
    }

    private val primaryGamerModel by lazy {
        createStructuredModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, gamerAliasSchema, 0.95f)
    }
    private val fallbackGamerModel by lazy {
        createStructuredModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, gamerAliasSchema, 0.95f)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun streamJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        suspend fun collectStream(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            return buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { collectStream(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { collectStream(fallback) }
    }

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun generateLiveBios(
        platform: SocialPlatformSpec,
        vibe: String,
        keywords: String,
        includeEmojis: Boolean,
        useFancyFont: Boolean
    ): List<GeneratedBioItem> {
        val topic = keywords.ifBlank { "$vibe lifestyle & creativity" }
        val prompt = buildString {
            appendLine("Create 4 standout, original ${platform.name} bios.")
            appendLine("Vibe/Niche: $vibe")
            appendLine("Keywords/Details: $topic")
            appendLine("Strict maximum length per bio: ${platform.charLimit} characters.")
            appendLine(
                if (includeEmojis) {
                    "Include tasteful aesthetic Unicode symbols (like ✦, ✧, ↳, ⋆) or minimal emojis."
                } else {
                    "Do NOT include emojis. Keep punctuation crisp and minimal."
                }
            )
            appendLine(
                if (useFancyFont) {
                    "Accentuate key headline words with stylish copy-paste Unicode fonts (such as Small Caps or Bold Sans)."
                } else {
                    "Use standard clean characters without fancy Unicode alphabet substitutions."
                }
            )
            appendLine("Use clean line breaks where appropriate for ${platform.name}.")
        }

        try {
            val rawJson = streamJsonWithFallback(primaryBioModel, fallbackBioModel, prompt)
            if (rawJson.isBlank()) {
                throw IllegalStateException("AI returned an empty response.")
            }
            val root = JSONObject(rawJson)
            val arr = root.getJSONArray("bios")
            val result = mutableListOf<GeneratedBioItem>()
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val bio = UnicodeFontEngine.takeCodePoints(item.getString("bioText").trim(), platform.charLimit)
                if (bio.isNotBlank()) {
                    result.add(
                        GeneratedBioItem(
                            title = item.optString("title", "Variation ${i + 1}"),
                            bioText = bio,
                            vibeLabel = item.optString("vibeLabel", vibe),
                            isFromAi = true
                        )
                    )
                }
            }
            if (result.isEmpty()) {
                throw IllegalStateException("No bio variations were returned.")
            }
            return result
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Live AI bio generation timed out after fallback", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Live AI bio generation failed", e)
            throw e
        }
    }

    fun generateOfflineBios(
        platform: SocialPlatformSpec,
        vibe: String,
        keywords: String,
        includeEmojis: Boolean,
        useFancyFont: Boolean
    ): List<GeneratedBioItem> {
        val cleanKeywords = keywords.trim()
        val parts = cleanKeywords.split(",", "/", "•", "|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val primary = parts.getOrNull(0) ?: vibe
        val secondary = parts.getOrNull(1) ?: "Creating daily"
        val tertiary = parts.getOrNull(2) ?: "Worldwide"

        fun styleHeadline(text: String): String =
            if (useFancyFont) UnicodeFontEngine.sansBold(text) else text

        fun styleSub(text: String): String =
            if (useFancyFont) UnicodeFontEngine.smallCaps(text) else text

        val s1 = if (includeEmojis) "✦ " else ""
        val s2 = if (includeEmojis) "✧ " else ""
        val s3 = if (includeEmojis) "↳ " else "-> "
        val s4 = if (includeEmojis) "⚡ " else ""

        val candidates = listOf(
            GeneratedBioItem(
                title = "Studio Signature",
                bioText = "${s1}${styleHeadline(primary)}\n${s2}${styleSub(secondary)}\n${s3}$tertiary",
                vibeLabel = vibe,
                isFromAi = false
            ),
            GeneratedBioItem(
                title = "Minimalist Line",
                bioText = "${styleHeadline(vibe.uppercase())} • $primary\n$secondary | $tertiary",
                vibeLabel = "Clean",
                isFromAi = false
            ),
            GeneratedBioItem(
                title = "Aesthetic Frame",
                bioText = "「 ${styleHeadline(primary)} 」\n${s2}$secondary\n${s3}DM for collabs",
                vibeLabel = "Aesthetic",
                isFromAi = false
            ),
            GeneratedBioItem(
                title = "Short Impact",
                bioText = "${s4}${styleHeadline(primary)} · ${styleSub(secondary)}",
                vibeLabel = "Punchy",
                isFromAi = false
            )
        )

        return candidates.map { item ->
            item.copy(bioText = UnicodeFontEngine.takeCodePoints(item.bioText, platform.charLimit))
        }
    }

    suspend fun generateLiveGamerAliases(
        baseName: String,
        gameName: String,
        includeVBadge: Boolean
    ): List<AiGamerAliasItem> {
        val seed = baseName.ifBlank { "Shadow" }
        val prompt = buildString {
            appendLine("Generate 6 pro esports / gaming nicknames inspired by '$seed' for $gameName.")
            appendLine("Keep each name punchy, memorable, and stylized with clean Unicode gaming accents (like ツ, メ, 乡, ♛, ꧁꧂).")
            if (includeVBadge) {
                appendLine("Include a Ⓥ badge accent in at least half of the suggestions.")
            }
            appendLine("Keep names short enough for in-game display.")
        }

        try {
            val rawJson = streamJsonWithFallback(primaryGamerModel, fallbackGamerModel, prompt)
            if (rawJson.isBlank()) {
                throw IllegalStateException("AI returned an empty response.")
            }
            val root = JSONObject(rawJson)
            val arr = root.getJSONArray("aliases")
            val result = mutableListOf<AiGamerAliasItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val name = obj.getString("name").trim()
                if (name.isNotBlank()) {
                    result.add(
                        AiGamerAliasItem(
                            name = name,
                            styleHint = obj.optString("styleHint", "Pro"),
                            isFromAi = true
                        )
                    )
                }
            }
            if (result.isEmpty()) {
                throw IllegalStateException("No gamer aliases returned.")
            }
            return result
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Live AI gamer alias generation timed out after fallback", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Live AI gamer alias generation failed", e)
            throw e
        }
    }

    fun generateOfflineGamerAliases(
        baseName: String,
        includeVBadge: Boolean
    ): List<AiGamerAliasItem> {
        val base = baseName.ifBlank { "Vortex" }.trim()
        val badge = if (includeVBadge) "Ⓥ " else ""
        return listOf(
            AiGamerAliasItem("${badge}メ ${UnicodeFontEngine.cyberStyle(base)}X メ", "Esports", false),
            AiGamerAliasItem("${badge}꧁${UnicodeFontEngine.boldSerif(base)}ツ꧂", "Wings", false),
            AiGamerAliasItem("${badge}乡${UnicodeFontEngine.smallCaps(base)}〆", "Ronin", false),
            AiGamerAliasItem("${badge}♛ ${UnicodeFontEngine.boldFraktur(base)}", "Royal", false),
            AiGamerAliasItem("${badge}⚡${UnicodeFontEngine.sansBold(base)}Pro", "Turbo", false),
            AiGamerAliasItem("${badge}『${UnicodeFontEngine.currencyStyle(base)}』", "Clan", false)
        )
    }
}
