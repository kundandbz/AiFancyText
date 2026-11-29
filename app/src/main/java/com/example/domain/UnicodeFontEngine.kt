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

data class FontStyleDefinition(
    val id: String,
    val name: String,
    val category: FontCategory,
    val transform: (String) -> String
)

data class RenderedFontStyle(
    val id: String,
    val name: String,
    val category: FontCategory,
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

    // Helper for contiguous Mathematical Alphanumeric Symbols (handles BMP exceptions properly)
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

    private fun addCombining(input: String, combiningMark: String): String {
        val sb = StringBuilder(input.length * 3)
        for (ch in input) {
            sb.append(ch)
            if (!ch.isWhitespace()) {
                sb.append(combiningMark)
            }
        }
        return sb.toString()
    }

    private fun interleave(input: String, separator: String): String {
        if (input.isEmpty()) return input
        return input.toCharArray().joinToString(separator)
    }

    // Standard Mathematical Script exceptions in Unicode
    private val scriptUpperEx = mapOf(
        'B' to 0x212C, 'E' to 0x2130, 'F' to 0x2131, 'H' to 0x210B,
        'I' to 0x2110, 'L' to 0x2112, 'M' to 0x2133, 'R' to 0x211B
    )
    private val scriptLowerEx = mapOf('e' to 0x212F, 'g' to 0x210A, 'o' to 0x2134)

    // Mathematical Fraktur exceptions
    private val frakturUpperEx = mapOf(
        'C' to 0x212D, 'H' to 0x210C, 'I' to 0x2111, 'R' to 0x211C, 'Z' to 0x2128
    )

    // Mathematical Double-Struck exceptions
    private val doubleStruckUpperEx = mapOf(
        'C' to 0x2102, 'H' to 0x210D, 'N' to 0x2115, 'P' to 0x2119,
        'Q' to 0x211A, 'R' to 0x211D, 'Z' to 0x2124
    )

    // Italic lower 'h' exception
    private val italicLowerEx = mapOf('h' to 0x210E)

    private val smallCapsLower = listOf(
        "ᴀ", "ʙ", "ᴄ", "ᴅ", "ᴇ", "ғ", "ɢ", "ʜ", "ɪ", "ᴊ", "ᴋ", "ʟ", "ᴍ",
        "ɴ", "ᴏ", "ᴘ", "ǫ", "ʀ", "s", "ᴛ", "ᴜ", "ᴠ", "ᴡ", "x", "ʏ", "ᴢ"
    )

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

    // Core transforms reused in both standalone styles and signature framed presets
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
    fun parenthesized(s: String) = mapArray(s, parenLower, parenLower, parenDigits)
    fun fullwidth(s: String) = mapArray(s, fullwidthUpper, fullwidthLower, fullwidthDigits)
    fun aesthetic(s: String) = mapArray(s, aestheticUpper, aestheticLower)
    fun greekVibe(s: String) = mapArray(s, aestheticUpper, greekVibeLower)
    fun elderRunes(s: String) = mapArray(s, runeUpper, runeUpper)
    fun kawaiiScript(s: String) = mapArray(s, cuteLower, cuteLower)
    fun mangaBrush(s: String) = mapArray(s, mangaUpper, mangaUpper)
    fun currencyStyle(s: String) = mapArray(s, currencyUpper, currencyUpper)
    fun cyberStyle(s: String) = mapArray(s, cyberUpper, cyberUpper)
    fun upsideDown(s: String) = mapLookup(s.reversed(), upsideDownTable)
    fun mirrored(s: String) = mapLookup(s.reversed(), mirrorTable)

    val allStyles: List<FontStyleDefinition> = listOf(
        // Cursive & Script (10)
        FontStyleDefinition("bold_script", "Bold Cursive", FontCategory.CURSIVE, ::boldScript),
        FontStyleDefinition("royal_script", "Royal Script", FontCategory.CURSIVE, ::royalScript),
        FontStyleDefinition("kawaii_script", "Kawaii Soft", FontCategory.CURSIVE, ::kawaiiScript),
        FontStyleDefinition("italic_serif", "Editorial Italic", FontCategory.CURSIVE, ::italicSerif),
        FontStyleDefinition("bold_italic", "Bold Italic", FontCategory.CURSIVE, ::boldItalicSerif),
        FontStyleDefinition("sans_italic", "Sleek Italic", FontCategory.CURSIVE, ::sansItalic),
        FontStyleDefinition("sans_bold_italic", "Impact Italic", FontCategory.CURSIVE, ::sansBoldItalic),
        FontStyleDefinition("script_sparkle", "Sparkle Script", FontCategory.CURSIVE) { "✧ ${boldScript(it)} ✧" },
        FontStyleDefinition("script_heart", "Coquette Cursive", FontCategory.CURSIVE) { "୨୧ ${royalScript(it)} ୨୧" },
        FontStyleDefinition("script_butterfly", "Butterfly Script", FontCategory.CURSIVE) { "ʚ ${boldScript(it)} ɞ" },

        // Gothic & Medieval (8)
        FontStyleDefinition("bold_fraktur", "Bold Gothic", FontCategory.GOTHIC, ::boldFraktur),
        FontStyleDefinition("gothic_fraktur", "Classic Fraktur", FontCategory.GOTHIC, ::gothicFraktur),
        FontStyleDefinition("elder_runes", "Nordic Runes", FontCategory.GOTHIC, ::elderRunes),
        FontStyleDefinition("gothic_cross", "Dark Cathedral", FontCategory.GOTHIC) { "✞ ${boldFraktur(it)} ✞" },
        FontStyleDefinition("gothic_crown", "Gothic Crown", FontCategory.GOTHIC) { "♛ ${gothicFraktur(it)} ♛" },
        FontStyleDefinition("gothic_bat", "Vampire Wings", FontCategory.GOTHIC) { "꧁༺ ${boldFraktur(it)} ༻꧂" },
        FontStyleDefinition("gothic_rose", "Midnight Rose", FontCategory.GOTHIC) { "🥀 ${gothicFraktur(it)} 🥀" },
        FontStyleDefinition("gothic_blade", "Phantom Gothic", FontCategory.GOTHIC) { "† ${boldFraktur(it)} †" },

        // Bold & Display (10)
        FontStyleDefinition("bold_serif", "Bold Serif", FontCategory.BOLD, ::boldSerif),
        FontStyleDefinition("sans_bold", "Bold Sans", FontCategory.BOLD, ::sansBold),
        FontStyleDefinition("double_struck", "Double Struck", FontCategory.BOLD, ::doubleStruck),
        FontStyleDefinition("sans_clean", "Clean Sans", FontCategory.BOLD, ::sansRegular),
        FontStyleDefinition("monospace", "Mono Terminal", FontCategory.BOLD, ::monospace),
        FontStyleDefinition("currency", "Crypto Cash", FontCategory.BOLD, ::currencyStyle),
        FontStyleDefinition("bold_spaced", "Bold Spaced", FontCategory.BOLD) { interleave(sansBold(it), " ") },
        FontStyleDefinition("double_spaced", "Double Spaced", FontCategory.BOLD) { interleave(doubleStruck(it), " ") },
        FontStyleDefinition("mono_code", "Code Bracket", FontCategory.BOLD) { "</ ${monospace(it)} >" },
        FontStyleDefinition("bold_pill", "Bold Pill", FontCategory.BOLD) { "【${sansBold(it)}】" },

        // Bubble & Boxed (10)
        FontStyleDefinition("bubble", "Bubble Circled", FontCategory.BUBBLE, ::bubble),
        FontStyleDefinition("dark_bubble", "Dark Bubble", FontCategory.BUBBLE, ::darkBubbleStyle),
        FontStyleDefinition("square", "Square Outline", FontCategory.BUBBLE, ::squareStyle),
        FontStyleDefinition("filled_square", "Filled Square", FontCategory.BUBBLE, ::filledSquareStyle),
        FontStyleDefinition("parenthesized", "Parenthesized", FontCategory.BUBBLE, ::parenthesized),
        FontStyleDefinition("boxed_brackets", "Bracketed", FontCategory.BUBBLE) { it.map { c -> if (c == ' ') " " else "[$c]" }.joinToString("") },
        FontStyleDefinition("curly_boxed", "Curly Nodes", FontCategory.BUBBLE) { it.map { c -> if (c == ' ') " " else "{$c}" }.joinToString("") },
        FontStyleDefinition("diamond_bubble", "Diamond Bubble", FontCategory.BUBBLE) { "◈ ${bubble(it)} ◈" },
        FontStyleDefinition("dark_bubble_frame", "Orbital Dark", FontCategory.BUBBLE) { "✦ ${darkBubbleStyle(it)} ✦" },
        FontStyleDefinition("square_neon", "Cyber Blocks", FontCategory.BUBBLE) { "◢ ${filledSquareStyle(it)} ◣" },

        // Aesthetic & Vaporwave (12)
        FontStyleDefinition("fullwidth", "Vaporwave Wide", FontCategory.AESTHETIC, ::fullwidth),
        FontStyleDefinition("vapor_spaced", "Aesthetic Air", FontCategory.AESTHETIC) { interleave(fullwidth(it), " ") },
        FontStyleDefinition("aesthetic_mix", "Aesthetic Soft", FontCategory.AESTHETIC, ::aesthetic),
        FontStyleDefinition("greek_vibe", "Olympus Greek", FontCategory.AESTHETIC, ::greekVibe),
        FontStyleDefinition("manga_brush", "Manga Brush", FontCategory.AESTHETIC, ::mangaBrush),
        FontStyleDefinition("dot_spaced", "Dot Matrix", FontCategory.AESTHETIC) { interleave(smallCaps(it), "·") },
        FontStyleDefinition("star_spaced", "Starlight Chain", FontCategory.AESTHETIC) { interleave(smallCaps(it), "✦") },
        FontStyleDefinition("flower_vibe", "Blossom Aura", FontCategory.AESTHETIC) { "✿ ${aesthetic(it)} ✿" },
        FontStyleDefinition("moon_aesthetic", "Lunar Mist", FontCategory.AESTHETIC) { "☾ ⋆*･ﾟ:⋆*･ﾟ ${smallCaps(it)} ﾟ･*⋆:ﾟ･*⋆ ☽" },
        FontStyleDefinition("cloud_soft", "Cloud Nine", FontCategory.AESTHETIC) { "☁︎ ${kawaiiScript(it)} ☁︎" },
        FontStyleDefinition("wave_aesthetic", "Ocean Wave", FontCategory.AESTHETIC) { "〰 ${fullwidth(it)} 〰" },
        FontStyleDefinition("spark_dots", "Stardust", FontCategory.AESTHETIC) { "˚₊· ͟͟͞͞➳❥ ${sansItalic(it)}" },

        // Gaming & Esports (10)
        FontStyleDefinition("cyber_gamer", "Cyber Esports", FontCategory.GAMING, ::cyberStyle),
        FontStyleDefinition("pro_wings", "Legend Wings", FontCategory.GAMING) { "꧁༒☬${boldSerif(it)}☬༒꧂" },
        FontStyleDefinition("sniper_scope", "Sniper Tag", FontCategory.GAMING) { "▄︻デ${sansBold(it)}══━一" },
        FontStyleDefinition("clan_vbadge", "V-Badge Pro", FontCategory.GAMING) { "Ⓥ ${sansBold(it)} ツ" },
        FontStyleDefinition("katana_gamer", "Katana Clan", FontCategory.GAMING) { "メ ${cyberStyle(it)} メ" },
        FontStyleDefinition("toxic_fang", "Apex Fangs", FontCategory.GAMING) { "×º°”˜`”°º× ${smallCaps(it)} ×º°”˜`”°º×" },
        FontStyleDefinition("phoenix_wings", "Phoenix Aura", FontCategory.GAMING) { "『★』${boldFraktur(it)}『★』" },
        FontStyleDefinition("glitch_gamer", "Neon Glitch Tag", FontCategory.GAMING) { "⚡【${currencyStyle(it)}】⚡" },
        FontStyleDefinition("jp_gamer", "Ronin Tag", FontCategory.GAMING) { "乡 ${mangaBrush(it)} 乡" },
        FontStyleDefinition("skull_clan", "Reaper Squad", FontCategory.GAMING) { "☠︎︎ ${boldSerif(it)} ☠︎︎" },

        // Tiny & Small Caps (6)
        FontStyleDefinition("small_caps", "Small Caps", FontCategory.TINY, ::smallCaps),
        FontStyleDefinition("superscript", "Tiny Superscript", FontCategory.TINY, ::tinySuper),
        FontStyleDefinition("subscript", "Mini Subscript", FontCategory.TINY, ::tinySub),
        FontStyleDefinition("tiny_spaced", "Micro Spaced", FontCategory.TINY) { interleave(tinySuper(it), " ") },
        FontStyleDefinition("small_caps_arrows", "Minimal Pointer", FontCategory.TINY) { "↳ ${smallCaps(it)} ↲" },
        FontStyleDefinition("tiny_spark", "Whisper Tiny", FontCategory.TINY) { "˚ ${tinySuper(it)} ˚" },

        // Decorative Frames (10)
        FontStyleDefinition("frame_stars", "Star Banner", FontCategory.FRAMES) { "★彡[ ${sansBold(it)} ]彡★" },
        FontStyleDefinition("frame_jp", "Japanese Quote", FontCategory.FRAMES) { "『 ${smallCaps(it)} 』" },
        FontStyleDefinition("frame_corner", "Minimal Corner", FontCategory.FRAMES) { "「 ${sansRegular(it)} 」" },
        FontStyleDefinition("frame_royal", "Royal Crest", FontCategory.FRAMES) { "༺♡ ${boldScript(it)} ♡༻" },
        FontStyleDefinition("frame_double", "Double Bar", FontCategory.FRAMES) { "║▌│ ${monospace(it)} │▌║" },
        FontStyleDefinition("frame_diamond", "Diamond Cut", FontCategory.FRAMES) { "❖═══ ${sansBold(it)} ═══❖" },
        FontStyleDefinition("frame_ribbon", "Velvet Ribbon", FontCategory.FRAMES) { "⋆｡°✩ ${italicSerif(it)} ✩°｡⋆" },
        FontStyleDefinition("frame_music", "Audio Wave", FontCategory.FRAMES) { "♫♪.ılılıll ${smallCaps(it)} llılılı.♪♫" },
        FontStyleDefinition("frame_cyber", "HUD Frame", FontCategory.FRAMES) { "◢◤◢◤ ${cyberStyle(it)} ◥◣◥◣" },
        FontStyleDefinition("frame_bracket_lux", "Luxury Crest", FontCategory.FRAMES) { "꧁•⊹٭ ${royalScript(it)} ٭⊹•꧂" },

        // Effects & Combining Overlays (12)
        FontStyleDefinition("strikethrough", "Strikethrough", FontCategory.EFFECTS) { addCombining(it, "\u0336") },
        FontStyleDefinition("slash_through", "Diagonal Slash", FontCategory.EFFECTS) { addCombining(it, "\u0337") },
        FontStyleDefinition("underline", "Clean Underline", FontCategory.EFFECTS) { addCombining(it, "\u0332") },
        FontStyleDefinition("double_underline", "Double Underline", FontCategory.EFFECTS) { addCombining(it, "\u0333") },
        FontStyleDefinition("overline", "Top Overline", FontCategory.EFFECTS) { addCombining(it, "\u0305") },
        FontStyleDefinition("tilde_wave", "Wave Under", FontCategory.EFFECTS) { addCombining(it, "\u0330") },
        FontStyleDefinition("arrow_below", "Arrow Beneath", FontCategory.EFFECTS) { addCombining(it, "\u034E") },
        FontStyleDefinition("x_below", "Cross Below", FontCategory.EFFECTS) { addCombining(it, "\u0353") },
        FontStyleDefinition("ring_above", "Halo Ring", FontCategory.EFFECTS) { addCombining(it, "\u030A") },
        FontStyleDefinition("upside_down", "Upside Down", FontCategory.EFFECTS, ::upsideDown),
        FontStyleDefinition("mirrored", "Mirror Flip", FontCategory.EFFECTS, ::mirrored),
        FontStyleDefinition("alternating_case", "aLtErNaTiNg", FontCategory.EFFECTS) { text ->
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
                rendered = decorator.wrap(def.transform(text))
            )
        }
    }
}
