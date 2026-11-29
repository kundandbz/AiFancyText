package com.example.data.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.domain.UnicodeFontEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiContentRepository"
private const val AI_MODEL_NAME = "gemini-3.8-flash"
private const val AI_TIMEOUT_MS = 60_000L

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

    // Lazy initialization per Firebase AI Logic contract
    private val bioModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AI_MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = bioResponseSchema
                temperature = 0.9f
            }
        )
    }

    private val gamerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AI_MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = gamerAliasSchema
                temperature = 0.95f
            }
        )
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
            val response = withTimeout(AI_TIMEOUT_MS) {
                bioModel.generateContent(prompt)
            }
            val rawJson = response.text
                ?: throw IllegalStateException("AI returned an empty response.")
            val root = JSONObject(rawJson)
            val arr = root.getJSONArray("bios")
            val result = mutableListOf<GeneratedBioItem>()
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val bio = item.getString("bioText").trim().take(platform.charLimit)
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
            item.copy(bioText = item.bioText.take(platform.charLimit))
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
            val response = withTimeout(AI_TIMEOUT_MS) {
                gamerModel.generateContent(prompt)
            }
            val rawJson = response.text
                ?: throw IllegalStateException("AI returned an empty response.")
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
