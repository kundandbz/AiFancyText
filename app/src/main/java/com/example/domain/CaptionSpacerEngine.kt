package com.example.domain

data class CaptionAnalysis(
    val charCount: Int,
    val wordCount: Int,
    val hashtagCount: Int,
    val emptyLineCount: Int,
    val beforeFoldPreview: String,
    val isFolded: Boolean,
    val exceedsInstagramLimit: Boolean,
    val exceedsHashtagLimit: Boolean
)

object CaptionSpacerEngine {

    const val INSTAGRAM_CAPTION_LIMIT = 2200
    const val INSTAGRAM_FOLD_LIMIT = 125
    const val INSTAGRAM_HASHTAG_LIMIT = 30
    private const val INVISIBLE_LINE_CHAR = "\u2800"

    /**
     * Strips trailing spaces that cause Instagram/TikTok to collapse line breaks,
     * and injects Braille Pattern Blank (U+2800) onto empty lines so spacing stays intact.
     */
    fun formatForSocial(rawCaption: String): String {
        if (rawCaption.isBlank()) return ""
        val normalized = rawCaption.replace("\r\n", "\n").replace("\r", "\n")
        val lines = normalized.split("\n")
        return lines.joinToString("\n") { line ->
            val trimmedEnd = line.trimEnd()
            if (trimmedEnd.isEmpty()) INVISIBLE_LINE_CHAR else trimmedEnd
        }
    }

    fun analyze(rawCaption: String): CaptionAnalysis {
        val normalized = rawCaption.replace("\r\n", "\n").replace("\r", "\n")
        val lines = normalized.split("\n")
        val emptyLines = lines.count { it.trim().isEmpty() }
        val words = normalized.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        val hashtags = Regex("#[\\p{L}\\p{N}_]+").findAll(normalized).count()
        val charLen = UnicodeFontEngine.codePointLength(normalized)
        val isFolded = charLen > INSTAGRAM_FOLD_LIMIT
        val beforeFold = if (isFolded) {
            UnicodeFontEngine.takeCodePoints(normalized, INSTAGRAM_FOLD_LIMIT).trimEnd()
        } else {
            normalized
        }

        return CaptionAnalysis(
            charCount = charLen,
            wordCount = words,
            hashtagCount = hashtags,
            emptyLineCount = emptyLines,
            beforeFoldPreview = beforeFold,
            isFolded = isFolded,
            exceedsInstagramLimit = charLen > INSTAGRAM_CAPTION_LIMIT,
            exceedsHashtagLimit = hashtags > INSTAGRAM_HASHTAG_LIMIT
        )
    }

    /**
     * Styles only the opening hook line so captions grab attention while keeping
     * the rest of the body accessible to screen readers and platform search.
     * Normalizes previously styled Unicode letters back to plain ASCII first so
     * tapping different hook styles always updates cleanly.
     */
    fun styleOpeningHook(rawCaption: String, styleId: String): String {
        if (rawCaption.isBlank()) return rawCaption
        val normalized = rawCaption.replace("\r\n", "\n").replace("\r", "\n")
        val lines = normalized.split("\n").toMutableList()
        val firstNonBlank = lines.indexOfFirst { it.isNotBlank() }
        if (firstNonBlank == -1) return rawCaption

        val plainFirst = UnicodeFontEngine.toPlainAscii(lines[firstNonBlank])
        lines[firstNonBlank] = when (styleId) {
            "bold" -> UnicodeFontEngine.sansBold(plainFirst)
            "italic" -> UnicodeFontEngine.sansItalic(plainFirst)
            "small_caps" -> UnicodeFontEngine.smallCaps(plainFirst)
            "script" -> UnicodeFontEngine.boldScript(plainFirst)
            else -> plainFirst
        }
        return lines.joinToString("\n")
    }

    fun appendCleanDivider(rawCaption: String, divider: String): String {
        val base = rawCaption.trimEnd()
        return if (base.isEmpty()) divider else "$base\n\n$divider\n\n"
    }
}
