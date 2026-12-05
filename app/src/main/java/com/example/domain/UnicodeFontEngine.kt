package com.example.domain

enum class FontCategory(val label: String) {
    ALL("All"),
    CURSIVE("Cursive"),
    GOTHIC("Gothic"),
    BOLD("Bold"),
    BUBBLE("Bubble"),
    AESTHETIC("Aesthetic"),
    GAMING("Gaming"),
    TINY("Tiny"),
    FRAMES("Frames"),
    EFFECTS("Effects")
}

/**
 * Communicates cross-device glyph rendering safety to prevent "tofu box" (□□) issues
 * and broken profile search/screen-reader rendering.
 */
enum class CompatibilityTier(val label: String, val isSafeDefault: Boolean) {
    UNIVERSAL("Universal Safe", true),
    SOCIAL_SAFE("Social Safe", true),
    DECORATIVE("Decorative", false),
    EXPERIMENTAL("May Clip", false)
}

data class FontStyleDefinition(
    val id: String,
    val name: String,
    val category: FontCategory,
    val compatibility: CompatibilityTier = CompatibilityTier.SOCIAL_SAFE,
    val transform: (String) -> String
)

data class RenderedFontStyle(
    val id: String,
    val name: String,
    val category: FontCategory,
    val compatibility: CompatibilityTier,
    val rendered: String
)

data class TextDecorator(
    val id: String,
    val label: String,
    val prefix: String,
    val suffix: String
) {
    fun wrap(text: String): String {
        if (text.isBlank()) return text
        if (prefix.isEmpty() && suffix.isEmpty()) return text
        return "$prefix$text$suffix"
    }
}

object UnicodeFontEngine {

    val defaultShowcasePhrases = listOf(
        "AI Fancy Text",
        "Neon Vibes",
        "Stay Creative"
    )

    val quickSamples = listOf(
        "AI Fancy Text",
        "Aesthetic Bio",
        "ShadowX Pro",
        "Neon Dreams",
        "Midnight Studio"
    )

    val decorators = listOf(
        TextDecorator("none", "Clean", "", ""),
        TextDecorator("sparkles", "Sparkles", "✧･ﾟ: *✧･ﾟ:* ", " *:･ﾟ✧*:･ﾟ✧"),
        TextDecorator("wings", "Wings", "꧁༒ ", " ༒꧂"),
        TextDecorator("crown", "Royal", "♛ ", " ♛"),
        TextDecorator("cyber", "Cyber", "◢◤ ", " ◥◣"),
        TextDecorator("jp_brackets", "Manga", "「 ", " 」"),
        TextDecorator("heavy_brackets", "Bold 【】", "【 ", " 】"),
        TextDecorator("hearts", "Hearts", "♡₊˚ ", " ˚₊♡"),
        TextDecorator("stars", "Stars", "★彡 ", " 彡★"),
        TextDecorator("swords", "Gamer", "⚔️ ", " ⚔️"),
        TextDecorator("ribbon", "Coquette", "୨୧ ", " ୨୧"),
        TextDecorator("lightning", "Bolt", "⚡ ", " ⚡")
    )

    private fun mapMath(
        input: String,
        upperStart: Int,
        lowerStart: Int,
        digitStart: Int? = null,
        upperExceptions: Map<Char, Int> = emptyMap(),
        lowerExceptions: Map<Char, Int> = emptyMap()
    ): String {
        val sb = StringBuilder(input.length * 2)
        for (ch in input) {
            when (ch) {
                in 'A'..'Z' -> {
                    val cp = upperExceptions[ch] ?: (upperStart + (ch - 'A'))
                    sb.append(Character.toChars(cp))
                }
                in 'a'..'z' -> {
                    val cp = lowerExceptions[ch] ?: (lowerStart + (ch - 'a'))
                    sb.append(Character.toChars(cp))
                }
                in '0'..'9' -> {
                    if (digitStart != null) {
                        sb.append(Character.toChars(digitStart + (ch - '0')))
                    } else {
                        sb.append(ch)
                    }
                }
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun mapLookup(input: String, table: Map<Char, String>): String {
        val sb = StringBuilder(input.length * 2)
        for (ch in input) {
            sb.append(table[ch] ?: ch.toString())
        }
        return sb.toString()
    }

    private fun mapArray(
        input: String,
        upper: List<String>,
        lower: List<String>,
        digits: List<String>? = null
    ): String {
        val sb = StringBuilder(input.length * 2)
        for (ch in input) {
            when (ch) {
                in 'A'..'Z' -> sb.append(upper[ch - 'A'])
                in 'a'..'z' -> sb.append(lower[ch - 'a'])
                in '0'..'9' -> sb.append(digits?.get(ch - '0') ?: ch.toString())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Returns the true Unicode code-point length so supplementary characters
     * (fancy Unicode alphabets and emojis) are counted as 1 character instead of 2 UTF-16 chars.
     */
    fun codePointLength(text: String): Int = text.codePointCount(0, text.length)

    /**
     * Safely truncates [text] to at most [maxCodePoints] Unicode code points without ever
     * slicing a UTF-16 surrogate pair in half.
     */
    fun takeCodePoints(text: String, maxCodePoints: Int): String {
        if (maxCodePoints <= 0 || text.isEmpty()) return ""
        val total = text.codePointCount(0, text.length)
        if (total <= maxCodePoints) return text
        val endIndex = text.offsetByCodePoints(0, maxCodePoints)
        return text.substring(0, endIndex)
    }

    /** Splits a string into individual Unicode code points preserving surrogate pairs. */
    fun codePointStrings(text: String): List<String> {
        if (text.isEmpty()) return emptyList()
        val result = ArrayList<String>(text.codePointCount(0, text.length))
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            val charCount = Character.charCount(cp)
            result.add(text.substring(i, i + charCount))
            i += charCount
        }
        return result
    }

    /** Reverses a string by Unicode code points without corrupting surrogate pairs. */
    fun reverseCodePoints(text: String): String {
        val cps = codePointStrings(text)
        return cps.asReversed().joinToString("")
    }

    /**
     * Converts common styled mathematical/small-caps Unicode letters back to plain ASCII
     * so users can seamlessly re-style an already-styled line (e.g. Caption Opening Hook).
     */
    fun toPlainAscii(text: String): String {
        if (text.isEmpty()) return text
        val sb = StringBuilder(text.length)
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            val charCount = Character.charCount(cp)
            val mapped = reverseMathOrSmallCapsChar(cp)
            if (mapped != null) {
                sb.append(mapped)
            } else {
                sb.append(text, i, i + charCount)
            }
            i += charCount
        }
        return sb.toString()
    }

    private fun reverseMathOrSmallCapsChar(cp: Int): Char? {
        return when (cp) {
            // Bold Sans, Sans Italic, Bold Script, Bold Serif, Italic Serif, Bold Italic, Mono, Fraktur, Double Struck
            in 0x1D5D4..0x1D5ED -> ('A' + (cp - 0x1D5D4))
            in 0x1D5EE..0x1D607 -> ('a' + (cp - 0x1D5EE))
            in 0x1D7EC..0x1D7F5 -> ('0' + (cp - 0x1D7EC))
            in 0x1D608..0x1D621 -> ('A' + (cp - 0x1D608))
            in 0x1D622..0x1D63B -> ('a' + (cp - 0x1D622))
            in 0x1D4D0..0x1D4E9 -> ('A' + (cp - 0x1D4D0))
            in 0x1D4EA..0x1D503 -> ('a' + (cp - 0x1D4EA))
            in 0x1D400..0x1D419 -> ('A' + (cp - 0x1D400))
            in 0x1D41A..0x1D433 -> ('a' + (cp - 0x1D41A))
            in 0x1D434..0x1D44D -> ('A' + (cp - 0x1D434))
            in 0x1D44E..0x1D467 -> ('a' + (cp - 0x1D44E))
            in 0x1D468..0x1D481 -> ('A' + (cp - 0x1D468))
            in 0x1D482..0x1D49B -> ('a' + (cp - 0x1D482))
            in 0x1D5A0..0x1D5B9 -> ('A' + (cp - 0x1D5A0))
            in 0x1D5BA..0x1D5D3 -> ('a' + (cp - 0x1D5BA))
            in 0x1D63C..0x1D655 -> ('A' + (cp - 0x1D63C))
            in 0x1D656..0x1D66F -> ('a' + (cp - 0x1D656))
            0x210E -> 'h'
            else -> smallCapsReverseMap[String(Character.toChars(cp))]
        }
    }

    private fun addCombining(input: String, combiningMark: String): String {
        val sb = StringBuilder(input.length * 3)
        var i = 0
        while (i < input.length) {
            val cp = input.codePointAt(i)
            val charCount = Character.charCount(cp)
            sb.append(input, i, i + charCount)
            if (!Character.isWhitespace(cp)) {
                sb.append(combiningMark)
            }
            i += charCount
        }
        return sb.toString()
    }

    private fun interleave(input: String, separator: String): String {
        if (input.isEmpty()) return input
        return codePointStrings(input).joinToString(separator)
    }

    private val scriptUpperEx = mapOf(
        'B' to 0x212C, 'E' to 0x2130, 'F' to 0x2131, 'H' to 0x210B,
        'I' to 0x2110, 'L' to 0x2112, 'M' to 0x2133, 'R' to 0x211B
    )
    private val scriptLowerEx = mapOf('e' to 0x212F, 'g' to 0x210A, 'o' to 0x2134)

    private val frakturUpperEx = mapOf(
        'C' to 0x212D, 'H' to 0x210C, 'I' to 0x2111, 'R' to 0x211C, 'Z' to 0x2128
    )

    private val doubleStruckUpperEx = mapOf(
        'C' to 0x2102, 'H' to 0x210D, 'N' to 0x2115, 'P' to 0x2119,
        'Q' to 0x211A, 'R' to 0x211D, 'Z' to 0x2124
    )

    private val italicLowerEx = mapOf('h' to 0x210E)

    private val smallCapsLower = listOf(
        "ᴀ", "ʙ", "ᴄ", "ᴅ", "ᴇ", "ғ", "ɢ", "ʜ", "ɪ", "ᴊ", "ᴋ", "ʟ", "ᴍ",
        "ɴ", "ᴏ", "ᴘ", "ǫ", "ʀ", "s", "ᴛ", "ᴜ", "ᴠ", "ᴡ", "x", "ʏ", "ᴢ"
    )
    private val smallCapsReverseMap: Map<String, Char> = smallCapsLower
        .mapIndexed { idx, sym -> sym to ('a' + idx) }
        .filter { (sym, ch) -> sym != ch.toString() }
        .toMap()

    private val superscriptLower = listOf(
        "ᵃ", "ᵇ", "ᶜ", "ᵈ", "ᵉ", "ᶠ", "ᵍ", "ʰ", "ⁱ", "ʲ", "ᵏ", "ˡ", "ᵐ",
        "ⁿ", "ᵒ", "ᵖ", "ᑫ", "ʳ", "ˢ", "ᵗ", "ᵘ", "ᵛ", "ʷ", "ˣ", "ʸ", "ᶻ"
    )
    private val superscriptUpper = listOf(
        "ᴬ", "ᴮ", "ᶜ", "ᴰ", "ᴱ", "ᶠ", "ᴳ", "ᴴ", "ᴵ", "ᴶ", "ᴷ", "ᴸ", "ᴹ",
        "ᴺ", "ᴼ", "ᴾ", "Q", "ᴿ", "ˢ", "ᵀ", "ᵁ", "ⱽ", "ᵂ", "ˣ", "ʸ", "ᶻ"
    )
    private val superscriptDigits = listOf("⁰", "¹", "²", "³", "⁴", "⁵", "⁶", "⁷", "⁸", "⁹")

    private val subscriptLower = listOf(
        "ₐ", "₆", "𝒸", "𝒹", "ₑ", "𝒻", "₉", "ₕ", "ᵢ", "ⱼ", "ₖ", "ₗ", "ₘ",
        "ₙ", "ₒ", "ₚ", "ᵩ", "ᵣ", "ₛ", "ₜ", "ᵤ", "ᵥ", "𝓌", "ₓ", "ᵧ", "𝓏"
    )
    private val subscriptDigits = listOf("₀", "₁", "₂", "₃", "₄", "₅", "₆", "₇", "₈", "₉")

    private val bubbleUpper = (0x24B6..0x24CF).map { String(Character.toChars(it)) }
    private val bubbleLower = (0x24D0..0x24E9).map { String(Character.toChars(it)) }
    private val bubbleDigits = listOf("⓪", "①", "②", "③", "④", "⑤", "⑥", "⑦", "⑧", "⑨")

    private val darkBubble = (0x1F150..0x1F169).map { String(Character.toChars(it)) }
    private val darkBubbleDigits = listOf("⓿", "❶", "❷", "❸", "❹", "❺", "❻", "❼", "❽", "❾")

    private val squareLetters = (0x1F130..0x1F149).map { String(Character.toChars(it)) }
    private val filledSquareLetters = (0x1F170..0x1F189).map { String(Character.toChars(it)) }
    private val regionalIndicators = (0x1F1E6..0x1F1FF).map { String(Character.toChars(it)) + "\u200B" }
    private val parenLower = (0x249C..0x24B5).map { String(Character.toChars(it)) }
    private val parenDigits = listOf("0", "⑴", "⑵", "⑶", "⑷", "⑸", "⑹", "⑺", "⑻", "⑼")

    private val fullwidthUpper = (0xFF21..0xFF3A).map { String(Character.toChars(it)) }
    private val fullwidthLower = (0xFF41..0xFF5A).map { String(Character.toChars(it)) }
    private val fullwidthDigits = (0xFF10..0xFF19).map { String(Character.toChars(it)) }

    private val aestheticUpper = listOf(
        "Λ", "Ɓ", "Ƈ", "Ɗ", "Є", "Ƒ", "Ɠ", "Ӈ", "Ɩ", "ʆ", "Ƙ", "Լ", "M",
        "Ɲ", "Ơ", "Ƥ", "Ƣ", "Ʀ", "Ƨ", "Ƭ", "Ʋ", "Ѵ", "Ɯ", "Ҳ", "Ƴ", "Ȥ"
    )
    private val aestheticLower = listOf(
        "α", "в", "¢", "∂", "є", "ƒ", "g", "н", "ι", "נ", "к", "ℓ", "м",
        "η", "σ", "ρ", "q", "я", "ѕ", "т", "υ", "ν", "ω", "χ", "у", "z"
    )

    private val greekVibeLower = listOf(
        "α", "β", "ς", "δ", "ε", "ƒ", "ϑ", "η", "ι", "ϳ", "κ", "λ", "μ",
        "η", "σ", "ρ", "φ", "я", "ς", "τ", "υ", "ν", "ω", "χ", "ψ", "ζ"
    )

    private val runeUpper = listOf(
        "ᚨ", "ᛒ", "ᚲ", "ᛞ", "ᛖ", "ᚠ", "ᚷ", "ᚺ", "ᛁ", "ᛃ", "ᚴ", "ᛚ", "ᛗ",
        "ᚾ", "ᛟ", "ᛈ", "ᛩ", "ᚱ", "ᛊ", "ᛏ", "ᚢ", "ᚡ", "ᚹ", "ᛪ", "ᛦ", "ᛉ"
    )

    private val cuteLower = listOf(
        "ค", "๒", "ς", "๔", "є", "Ŧ", "ﻮ", "ђ", "เ", "ן", "к", "ɭ", "๓",
        "ภ", "๏", "ק", "ợ", "г", "ร", "Շ", "ย", "ש", "ฬ", "א", "ץ", "չ"
    )

    private val mangaUpper = listOf(
        "卂", "乃", "匚", "刀", "乇", "下", "ム", "卄", "工", "丁", "长", "乚", "爪",
        "几", "口", "尸", "Ɋ", "尺", "丂", "ㄒ", "ㄩ", "ᐯ", "山", "乂", "ㄚ", "乙"
    )

    private val currencyUpper = listOf(
        "₳", "฿", "₵", "Đ", "Ɇ", "₣", "₲", "Ⱨ", "ł", "J", "₭", "Ⱡ", "₥",
        "₦", "Ø", "₱", "Q", "Ɽ", "₴", "₮", "Ʉ", "V", "₩", "Ӿ", "Ɏ", "Ⱬ"
    )

    private val cyberUpper = listOf(
        "Δ", "β", "ᄃ", "D", "Σ", "F", "G", "Ή", "I", "J", "K", "ᄂ", "M",
        "П", "Ө", "P", "Q", "Я", "Ƨ", "Ƭ", "Ц", "V", "Щ", "X", "Y", "Z"
    )

    private val upsideDownTable = mapOf(
        'a' to "ɐ", 'b' to "q", 'c' to "ɔ", 'd' to "p", 'e' to "ǝ", 'f' to "ɟ",
        'g' to "ƃ", 'h' to "ɥ", 'i' to "ᴉ", 'j' to "ɾ", 'k' to "ʞ", 'l' to "l",
        'm' to "ɯ", 'n' to "u", 'o' to "o", 'p' to "d", 'q' to "b", 'r' to "ɹ",
        's' to "s", 't' to "ʇ", 'u' to "n", 'v' to "ʌ", 'w' to "ʍ", 'x' to "x",
        'y' to "ʎ", 'z' to "z", 'A' to "∀", 'B' to "𐐒", 'C' to "Ɔ", 'D' to "ᗡ",
        'E' to "Ǝ", 'F' to "Ⅎ", 'G' to "פ", 'H' to "H", 'I' to "I", 'J' to "ſ",
        'K' to "ʞ", 'L' to "˥", 'M' to "W", 'N' to "N", 'O' to "O", 'P' to "Ԁ",
        'Q' to "Ό", 'R' to "ᴚ", 'S' to "S", 'T' to "⊥", 'U' to "∩", 'V' to "Λ",
        'W' to "M", 'X' to "X", 'Y' to "⅄", 'Z' to "Z", '1' to "Ɩ", '2' to "ᄅ",
        '3' to "Ɛ", '4' to "ㄣ", '5' to "ϛ", '6' to "9", '7' to "ㄥ", '8' to "8",
        '9' to "6", '0' to "0", '.' to "˙", ',' to "'", '?' to "¿", '!' to "¡",
        '(' to ")", ')' to "(", '[' to "]", ']' to "["
    )

    private val mirrorTable = mapOf(
        'a' to "ɒ", 'b' to "d", 'c' to "ɔ", 'd' to "b", 'e' to "ɘ", 'f' to "Ꮈ",
        'g' to "ǫ", 'h' to "ʜ", 'i' to "i", 'j' to "ꞁ", 'k' to "ʞ", 'l' to "l",
        'm' to "m", 'n' to "n", 'o' to "o", 'p' to "q", 'q' to "p", 'r' to "ɿ",
        's' to "ꙅ", 't' to "ƚ", 'u' to "u", 'v' to "v", 'w' to "w", 'x' to "x",
        'y' to "ʏ", 'z' to "z", 'A' to "A", 'B' to "ᙠ", 'C' to "Ɔ", 'D' to "ᗡ",
        'E' to "Ǝ", 'F' to "ꟻ", 'G' to "Ә", 'H' to "H", 'I' to "I", 'J' to "Ⴑ",
        'K' to "ꓘ", 'L' to "⅃", 'M' to "M", 'N' to "И", 'O' to "O", 'P' to "ꟼ",
        'Q' to "Ọ", 'R' to "Я", 'S' to "Ꙅ", 'T' to "T", 'U' to "U", 'V' to "V",
        'W' to "W", 'X' to "X", 'Y' to "Y", 'Z' to "Z"
    )

    // Core transforms
    fun cleanSpaced(s: String) = interleave(s.lowercase(), " ")
    fun boldScript(s: String) = mapMath(s, 0x1D4D0, 0x1D4EA)
    fun royalScript(s: String) = mapMath(s, 0x1D49C, 0x1D4B6, null, scriptUpperEx, scriptLowerEx)
    fun gothicFraktur(s: String) = mapMath(s, 0x1D504, 0x1D51E, null, frakturUpperEx)
    fun boldFraktur(s: String) = mapMath(s, 0x1D56C, 0x1D586)
    fun boldSerif(s: String) = mapMath(s, 0x1D400, 0x1D41A, 0x1D7CE)
    fun italicSerif(s: String) = mapMath(s, 0x1D434, 0x1D44E, null, emptyMap(), italicLowerEx)
    fun boldItalicSerif(s: String) = mapMath(s, 0x1D468, 0x1D482)
    fun sansRegular(s: String) = mapMath(s, 0x1D5A0, 0x1D5BA, 0x1D7E2)
    fun sansBold(s: String) = mapMath(s, 0x1D5D4, 0x1D5EE, 0x1D7EC)
    fun sansItalic(s: String) = mapMath(s, 0x1D608, 0x1D622)
    fun sansBoldItalic(s: String) = mapMath(s, 0x1D63C, 0x1D656)
    fun doubleStruck(s: String) = mapMath(s, 0x1D538, 0x1D552, 0x1D7D8, doubleStruckUpperEx)
    fun monospace(s: String) = mapMath(s, 0x1D670, 0x1D68A, 0x1D7F6)
    fun smallCaps(s: String) = mapArray(s, ('A'..'Z').map { it.toString() }, smallCapsLower)
    fun tinySuper(s: String) = mapArray(s, superscriptUpper, superscriptLower, superscriptDigits)
    fun tinySub(s: String) = mapArray(s, subscriptLower, subscriptLower, subscriptDigits)
    fun bubble(s: String) = mapArray(s, bubbleUpper, bubbleLower, bubbleDigits)
    fun darkBubbleStyle(s: String) = mapArray(s, darkBubble, darkBubble, darkBubbleDigits)
    fun squareStyle(s: String) = mapArray(s, squareLetters, squareLetters)
    fun filledSquareStyle(s: String) = mapArray(s, filledSquareLetters, filledSquareLetters)
    fun emojiBlocks(s: String) = mapArray(s, regionalIndicators, regionalIndicators)
    fun parenthesized(s: String) = mapArray(s, parenLower, parenLower, parenDigits)
    fun fullwidth(s: String) = mapArray(s, fullwidthUpper, fullwidthLower, fullwidthDigits)
    fun aesthetic(s: String) = mapArray(s, aestheticUpper, aestheticLower)
    fun greekVibe(s: String) = mapArray(s, aestheticUpper, greekVibeLower)
    fun elderRunes(s: String) = mapArray(s, runeUpper, runeUpper)
    fun kawaiiScript(s: String) = mapArray(s, cuteLower, cuteLower)
    fun mangaBrush(s: String) = mapArray(s, mangaUpper, mangaUpper)
    fun currencyStyle(s: String) = mapArray(s, currencyUpper, currencyUpper)
    fun cyberStyle(s: String) = mapArray(s, cyberUpper, cyberUpper)
    fun upsideDown(s: String) = codePointStrings(s).asReversed().joinToString("") { cpStr ->
        if (cpStr.length == 1) upsideDownTable[cpStr[0]] ?: cpStr else cpStr
    }
    fun mirrored(s: String) = codePointStrings(s).asReversed().joinToString("") { cpStr ->
        if (cpStr.length == 1) mirrorTable[cpStr[0]] ?: cpStr else cpStr
    }

    val allStyles: List<FontStyleDefinition> = listOf(
        // Cursive & Script
        FontStyleDefinition("bold_script", "Bold Cursive", FontCategory.CURSIVE, CompatibilityTier.SOCIAL_SAFE, ::boldScript),
        FontStyleDefinition("royal_script", "Royal Script", FontCategory.CURSIVE, CompatibilityTier.SOCIAL_SAFE, ::royalScript),
        FontStyleDefinition("kawaii_script", "Kawaii Soft", FontCategory.CURSIVE, CompatibilityTier.DECORATIVE, ::kawaiiScript),
        FontStyleDefinition("italic_serif", "Editorial Italic", FontCategory.CURSIVE, CompatibilityTier.UNIVERSAL, ::italicSerif),
        FontStyleDefinition("bold_italic", "Bold Italic", FontCategory.CURSIVE, CompatibilityTier.UNIVERSAL, ::boldItalicSerif),
        FontStyleDefinition("sans_italic", "Sleek Italic", FontCategory.CURSIVE, CompatibilityTier.UNIVERSAL, ::sansItalic),
        FontStyleDefinition("sans_bold_italic", "Impact Italic", FontCategory.CURSIVE, CompatibilityTier.UNIVERSAL, ::sansBoldItalic),
        FontStyleDefinition("script_sparkle", "Sparkle Script", FontCategory.CURSIVE, CompatibilityTier.SOCIAL_SAFE) { "✧ ${boldScript(it)} ✧" },
        FontStyleDefinition("script_heart", "Coquette Cursive", FontCategory.CURSIVE, CompatibilityTier.DECORATIVE) { "୨୧ ${royalScript(it)} ୨୧" },
        FontStyleDefinition("script_butterfly", "Butterfly Script", FontCategory.CURSIVE, CompatibilityTier.DECORATIVE) { "ʚ ${boldScript(it)} ɞ" },

        // Gothic & Medieval
        FontStyleDefinition("bold_fraktur", "Bold Gothic", FontCategory.GOTHIC, CompatibilityTier.SOCIAL_SAFE, ::boldFraktur),
        FontStyleDefinition("gothic_fraktur", "Classic Fraktur", FontCategory.GOTHIC, CompatibilityTier.SOCIAL_SAFE, ::gothicFraktur),
        FontStyleDefinition("elder_runes", "Nordic Runes", FontCategory.GOTHIC, CompatibilityTier.DECORATIVE, ::elderRunes),
        FontStyleDefinition("gothic_cross", "Dark Cathedral", FontCategory.GOTHIC, CompatibilityTier.SOCIAL_SAFE) { "✞ ${boldFraktur(it)} ✞" },
        FontStyleDefinition("gothic_crown", "Gothic Crown", FontCategory.GOTHIC, CompatibilityTier.SOCIAL_SAFE) { "♛ ${gothicFraktur(it)} ♛" },
        FontStyleDefinition("gothic_bat", "Vampire Wings", FontCategory.GOTHIC, CompatibilityTier.DECORATIVE) { "꧁༺ ${boldFraktur(it)} ༻꧂" },
        FontStyleDefinition("gothic_rose", "Midnight Rose", FontCategory.GOTHIC, CompatibilityTier.SOCIAL_SAFE) { "🥀 ${gothicFraktur(it)} 🥀" },
        FontStyleDefinition("gothic_blade", "Phantom Gothic", FontCategory.GOTHIC, CompatibilityTier.SOCIAL_SAFE) { "† ${boldFraktur(it)} †" },

        // Bold & Display
        FontStyleDefinition("bold_serif", "Bold Serif", FontCategory.BOLD, CompatibilityTier.UNIVERSAL, ::boldSerif),
        FontStyleDefinition("sans_bold", "Bold Sans", FontCategory.BOLD, CompatibilityTier.UNIVERSAL, ::sansBold),
        FontStyleDefinition("double_struck", "Double Struck", FontCategory.BOLD, CompatibilityTier.SOCIAL_SAFE, ::doubleStruck),
        FontStyleDefinition("sans_clean", "Clean Sans", FontCategory.BOLD, CompatibilityTier.UNIVERSAL, ::sansRegular),
        FontStyleDefinition("monospace", "Mono Terminal", FontCategory.BOLD, CompatibilityTier.UNIVERSAL, ::monospace),
        FontStyleDefinition("currency", "Crypto Cash", FontCategory.BOLD, CompatibilityTier.DECORATIVE, ::currencyStyle),
        FontStyleDefinition("bold_spaced", "Bold Spaced", FontCategory.BOLD, CompatibilityTier.UNIVERSAL) { interleave(sansBold(it), " ") },
        FontStyleDefinition("double_spaced", "Double Spaced", FontCategory.BOLD, CompatibilityTier.SOCIAL_SAFE) { interleave(doubleStruck(it), " ") },
        FontStyleDefinition("mono_code", "Code Bracket", FontCategory.BOLD, CompatibilityTier.UNIVERSAL) { "</ ${monospace(it)} >" },
        FontStyleDefinition("bold_pill", "Bold Pill", FontCategory.BOLD, CompatibilityTier.UNIVERSAL) { "【${sansBold(it)}】" },

        // Bubble, Boxed & Emoji Blocks
        FontStyleDefinition("bubble", "Bubble Circled", FontCategory.BUBBLE, CompatibilityTier.UNIVERSAL, ::bubble),
        FontStyleDefinition("dark_bubble", "Dark Bubble", FontCategory.BUBBLE, CompatibilityTier.SOCIAL_SAFE, ::darkBubbleStyle),
        FontStyleDefinition("square", "Square Outline", FontCategory.BUBBLE, CompatibilityTier.SOCIAL_SAFE, ::squareStyle),
        FontStyleDefinition("filled_square", "Filled Square", FontCategory.BUBBLE, CompatibilityTier.SOCIAL_SAFE, ::filledSquareStyle),
        FontStyleDefinition("emoji_blocks", "Blue Emoji Blocks", FontCategory.BUBBLE, CompatibilityTier.UNIVERSAL, ::emojiBlocks),
        FontStyleDefinition("parenthesized", "Parenthesized", FontCategory.BUBBLE, CompatibilityTier.UNIVERSAL, ::parenthesized),
        FontStyleDefinition("boxed_brackets", "Bracketed", FontCategory.BUBBLE, CompatibilityTier.UNIVERSAL) { codePointStrings(it).joinToString("") { c -> if (c == " ") " " else "[$c]" } },
        FontStyleDefinition("curly_boxed", "Curly Nodes", FontCategory.BUBBLE, CompatibilityTier.UNIVERSAL) { codePointStrings(it).joinToString("") { c -> if (c == " ") " " else "{$c}" } },
        FontStyleDefinition("diamond_bubble", "Diamond Bubble", FontCategory.BUBBLE, CompatibilityTier.SOCIAL_SAFE) { "◈ ${bubble(it)} ◈" },
        FontStyleDefinition("dark_bubble_frame", "Orbital Dark", FontCategory.BUBBLE, CompatibilityTier.SOCIAL_SAFE) { "✦ ${darkBubbleStyle(it)} ✦" },
        FontStyleDefinition("square_neon", "Cyber Blocks", FontCategory.BUBBLE, CompatibilityTier.SOCIAL_SAFE) { "◢ ${filledSquareStyle(it)} ◣" },

        // Aesthetic & Vaporwave
        FontStyleDefinition("clean_spaced", "Clean Pro Spaced", FontCategory.AESTHETIC, CompatibilityTier.UNIVERSAL, ::cleanSpaced),
        FontStyleDefinition("fullwidth", "Vaporwave Wide", FontCategory.AESTHETIC, CompatibilityTier.UNIVERSAL, ::fullwidth),
        FontStyleDefinition("vapor_spaced", "Aesthetic Air", FontCategory.AESTHETIC, CompatibilityTier.UNIVERSAL) { interleave(fullwidth(it), " ") },
        FontStyleDefinition("aesthetic_mix", "Aesthetic Soft", FontCategory.AESTHETIC, CompatibilityTier.DECORATIVE, ::aesthetic),
        FontStyleDefinition("greek_vibe", "Olympus Greek", FontCategory.AESTHETIC, CompatibilityTier.DECORATIVE, ::greekVibe),
        FontStyleDefinition("manga_brush", "Manga Brush", FontCategory.AESTHETIC, CompatibilityTier.DECORATIVE, ::mangaBrush),
        FontStyleDefinition("dot_spaced", "Dot Matrix", FontCategory.AESTHETIC, CompatibilityTier.UNIVERSAL) { interleave(smallCaps(it), "·") },
        FontStyleDefinition("star_spaced", "Starlight Chain", FontCategory.AESTHETIC, CompatibilityTier.UNIVERSAL) { interleave(smallCaps(it), "✦") },
        FontStyleDefinition("flower_vibe", "Blossom Aura", FontCategory.AESTHETIC, CompatibilityTier.DECORATIVE) { "✿ ${aesthetic(it)} ✿" },
        FontStyleDefinition("moon_aesthetic", "Lunar Mist", FontCategory.AESTHETIC, CompatibilityTier.DECORATIVE) { "☾ ⋆*･ﾟ:⋆*･ﾟ ${smallCaps(it)} ﾟ･*⋆:ﾟ･*⋆ ☽" },
        FontStyleDefinition("cloud_soft", "Cloud Nine", FontCategory.AESTHETIC, CompatibilityTier.DECORATIVE) { "☁︎ ${kawaiiScript(it)} ☁︎" },
        FontStyleDefinition("wave_aesthetic", "Ocean Wave", FontCategory.AESTHETIC, CompatibilityTier.UNIVERSAL) { "〰 ${fullwidth(it)} 〰" },
        FontStyleDefinition("spark_dots", "Stardust", FontCategory.AESTHETIC, CompatibilityTier.EXPERIMENTAL) { "˚₊· ͟͟͞͞➳❥ ${sansItalic(it)}" },

        // Gaming & Esports
        FontStyleDefinition("cyber_gamer", "Cyber Esports", FontCategory.GAMING, CompatibilityTier.DECORATIVE, ::cyberStyle),
        FontStyleDefinition("pro_wings", "Legend Wings", FontCategory.GAMING, CompatibilityTier.DECORATIVE) { "꧁༒☬${boldSerif(it)}☬༒꧂" },
        FontStyleDefinition("sniper_scope", "Sniper Tag", FontCategory.GAMING, CompatibilityTier.DECORATIVE) { "▄︻デ${sansBold(it)}══━一" },
        FontStyleDefinition("clan_vbadge", "V-Badge Pro", FontCategory.GAMING, CompatibilityTier.SOCIAL_SAFE) { "Ⓥ ${sansBold(it)} ツ" },
        FontStyleDefinition("katana_gamer", "Katana Clan", FontCategory.GAMING, CompatibilityTier.SOCIAL_SAFE) { "メ ${cyberStyle(it)} メ" },
        FontStyleDefinition("toxic_fang", "Apex Fangs", FontCategory.GAMING, CompatibilityTier.DECORATIVE) { "×º°”˜`”°º× ${smallCaps(it)} ×º°”˜`”°º×" },
        FontStyleDefinition("phoenix_wings", "Phoenix Aura", FontCategory.GAMING, CompatibilityTier.SOCIAL_SAFE) { "『★』${boldFraktur(it)}『★』" },
        FontStyleDefinition("glitch_gamer", "Neon Glitch Tag", FontCategory.GAMING, CompatibilityTier.DECORATIVE) { "⚡【${currencyStyle(it)}】⚡" },
        FontStyleDefinition("jp_gamer", "Ronin Tag", FontCategory.GAMING, CompatibilityTier.DECORATIVE) { "乡 ${mangaBrush(it)} 乡" },
        FontStyleDefinition("skull_clan", "Reaper Squad", FontCategory.GAMING, CompatibilityTier.SOCIAL_SAFE) { "☠︎︎ ${boldSerif(it)} ☠︎︎" },

        // Tiny & Small Caps
        FontStyleDefinition("small_caps", "Small Caps", FontCategory.TINY, CompatibilityTier.UNIVERSAL, ::smallCaps),
        FontStyleDefinition("superscript", "Tiny Superscript", FontCategory.TINY, CompatibilityTier.SOCIAL_SAFE, ::tinySuper),
        FontStyleDefinition("subscript", "Mini Subscript", FontCategory.TINY, CompatibilityTier.DECORATIVE, ::tinySub),
        FontStyleDefinition("tiny_spaced", "Micro Spaced", FontCategory.TINY, CompatibilityTier.SOCIAL_SAFE) { interleave(tinySuper(it), " ") },
        FontStyleDefinition("small_caps_arrows", "Minimal Pointer", FontCategory.TINY, CompatibilityTier.UNIVERSAL) { "↳ ${smallCaps(it)} ↲" },
        FontStyleDefinition("tiny_spark", "Whisper Tiny", FontCategory.TINY, CompatibilityTier.SOCIAL_SAFE) { "˚ ${tinySuper(it)} ˚" },

        // Decorative Frames
        FontStyleDefinition("frame_stars", "Star Banner", FontCategory.FRAMES, CompatibilityTier.SOCIAL_SAFE) { "★彡[ ${sansBold(it)} ]彡★" },
        FontStyleDefinition("frame_jp", "Japanese Quote", FontCategory.FRAMES, CompatibilityTier.UNIVERSAL) { "『 ${smallCaps(it)} 』" },
        FontStyleDefinition("frame_corner", "Minimal Corner", FontCategory.FRAMES, CompatibilityTier.UNIVERSAL) { "「 ${sansRegular(it)} 」" },
        FontStyleDefinition("frame_royal", "Royal Crest", FontCategory.FRAMES, CompatibilityTier.DECORATIVE) { "༺♡ ${boldScript(it)} ♡༻" },
        FontStyleDefinition("frame_double", "Double Bar", FontCategory.FRAMES, CompatibilityTier.SOCIAL_SAFE) { "║▌│ ${monospace(it)} │▌║" },
        FontStyleDefinition("frame_diamond", "Diamond Cut", FontCategory.FRAMES, CompatibilityTier.UNIVERSAL) { "❖═══ ${sansBold(it)} ═══❖" },
        FontStyleDefinition("frame_ribbon", "Velvet Ribbon", FontCategory.FRAMES, CompatibilityTier.SOCIAL_SAFE) { "⋆｡°✩ ${italicSerif(it)} ✩°｡⋆" },
        FontStyleDefinition("frame_music", "Audio Wave", FontCategory.FRAMES, CompatibilityTier.SOCIAL_SAFE) { "♫♪.ılılıll ${smallCaps(it)} llılılı.♪♫" },
        FontStyleDefinition("frame_cyber", "HUD Frame", FontCategory.FRAMES, CompatibilityTier.SOCIAL_SAFE) { "◢◤◢◤ ${cyberStyle(it)} ◥◣◥◣" },
        FontStyleDefinition("frame_bracket_lux", "Luxury Crest", FontCategory.FRAMES, CompatibilityTier.DECORATIVE) { "꧁•⊹٭ ${royalScript(it)} ٭⊹•꧂" },

        // Effects & Combining Overlays
        FontStyleDefinition("strikethrough", "Strikethrough", FontCategory.EFFECTS, CompatibilityTier.EXPERIMENTAL) { addCombining(it, "\u0336") },
        FontStyleDefinition("slash_through", "Diagonal Slash", FontCategory.EFFECTS, CompatibilityTier.EXPERIMENTAL) { addCombining(it, "\u0337") },
        FontStyleDefinition("underline", "Clean Underline", FontCategory.EFFECTS, CompatibilityTier.EXPERIMENTAL) { addCombining(it, "\u0332") },
        FontStyleDefinition("double_underline", "Double Underline", FontCategory.EFFECTS, CompatibilityTier.EXPERIMENTAL) { addCombining(it, "\u0333") },
        FontStyleDefinition("overline", "Top Overline", FontCategory.EFFECTS, CompatibilityTier.EXPERIMENTAL) { addCombining(it, "\u0305") },
        FontStyleDefinition("tilde_wave", "Wave Under", FontCategory.EFFECTS, CompatibilityTier.EXPERIMENTAL) { addCombining(it, "\u0330") },
        FontStyleDefinition("arrow_below", "Arrow Beneath", FontCategory.EFFECTS, CompatibilityTier.EXPERIMENTAL) { addCombining(it, "\u034E") },
        FontStyleDefinition("x_below", "Cross Below", FontCategory.EFFECTS, CompatibilityTier.EXPERIMENTAL) { addCombining(it, "\u0353") },
        FontStyleDefinition("ring_above", "Halo Ring", FontCategory.EFFECTS, CompatibilityTier.EXPERIMENTAL) { addCombining(it, "\u030A") },
        FontStyleDefinition("upside_down", "Upside Down", FontCategory.EFFECTS, CompatibilityTier.DECORATIVE, ::upsideDown),
        FontStyleDefinition("mirrored", "Mirror Flip", FontCategory.EFFECTS, CompatibilityTier.DECORATIVE, ::mirrored),
        FontStyleDefinition("alternating_case", "aLtErNaTiNg", FontCategory.EFFECTS, CompatibilityTier.UNIVERSAL) { text ->
            text.mapIndexed { idx, c -> if (idx % 2 == 0) c.lowercaseChar() else c.uppercaseChar() }.joinToString("")
        }
    )

    fun renderAll(
        rawText: String,
        decorator: TextDecorator = decorators.first()
    ): List<RenderedFontStyle> {
        val text = rawText.ifBlank { "AI Fancy Text" }
        return allStyles.map { def ->
            RenderedFontStyle(
                id = def.id,
                name = def.name,
                category = def.category,
                compatibility = def.compatibility,
                rendered = decorator.wrap(def.transform(text))
            )
        }
    }
}
