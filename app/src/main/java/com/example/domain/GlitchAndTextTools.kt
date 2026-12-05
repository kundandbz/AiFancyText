package com.example.domain

import kotlin.random.Random

enum class GlitchPreset(
    val label: String,
    val up: Int,
    val mid: Int,
    val down: Int
) {
    WHISPER("Whisper", 1, 1, 1),
    STATIC("Static", 3, 2, 3),
    HAUNTED("Haunted", 5, 2, 6),
    CORRUPTED("Corrupted", 7, 4, 7),
    VOID("Void Max", 10, 5, 10)
}

data class InvisibleCharOption(
    val id: String,
    val name: String,
    val codePointLabel: String,
    val description: String,
    val charValue: String
)

object GlitchAndTextTools {

    private val zalgoUp = charArrayOf(
        '\u030d', '\u030e', '\u0304', '\u0305', '\u033f', '\u0311', '\u0306', '\u0310',
        '\u0352', '\u0357', '\u0351', '\u0307', '\u0308', '\u030a', '\u0342', '\u0343',
        '\u0344', '\u034a', '\u034b', '\u034c', '\u0303', '\u0302', '\u030c', '\u0350',
        '\u0300', '\u0301', '\u030b', '\u030f', '\u0312', '\u0313', '\u0314', '\u033d',
        '\u0309', '\u0363', '\u0364', '\u0365', '\u0366', '\u0367', '\u0368', '\u0369',
        '\u036a', '\u036b', '\u036c', '\u036d', '\u036e', '\u036f', '\u033e', '\u035b'
    )

    private val zalgoMid = charArrayOf(
        '\u0315', '\u031b', '\u0340', '\u0341', '\u0358', '\u0321', '\u0322', '\u0327',
        '\u0328', '\u0334', '\u0335', '\u0336', '\u034f', '\u035c', '\u035d', '\u035e',
        '\u035f', '\u0360', '\u0362', '\u0338', '\u0337', '\u0361', '\u0489'
    )

    private val zalgoDown = charArrayOf(
        '\u0316', '\u0317', '\u0318', '\u0319', '\u031c', '\u031d', '\u031e', '\u031f',
        '\u0320', '\u0324', '\u0325', '\u0326', '\u0329', '\u032a', '\u032b', '\u032c',
        '\u032d', '\u032e', '\u032f', '\u0330', '\u0331', '\u0332', '\u0333', '\u0339',
        '\u033a', '\u033b', '\u033c', '\u0345', '\u0347', '\u0348', '\u0349', '\u034d',
        '\u034e', '\u0353', '\u0354', '\u0355', '\u0356', '\u0359', '\u035a', '\u0323'
    )

    fun generateZalgo(
        text: String,
        upLevel: Int,
        midLevel: Int,
        downLevel: Int,
        seed: Int = 42
    ): String {
        val source = text.ifBlank { "GLITCH MODE" }
        val rng = Random(seed)
        val sb = StringBuilder(source.length * (1 + upLevel + midLevel + downLevel))
        var i = 0
        while (i < source.length) {
            val cp = source.codePointAt(i)
            val charCount = Character.charCount(cp)
            sb.append(source, i, i + charCount)
            if (!Character.isWhitespace(cp)) {
                repeat(upLevel.coerceIn(0, 12)) {
                    sb.append(zalgoUp[rng.nextInt(zalgoUp.size)])
                }
                repeat(midLevel.coerceIn(0, 8)) {
                    sb.append(zalgoMid[rng.nextInt(zalgoMid.size)])
                }
                repeat(downLevel.coerceIn(0, 12)) {
                    sb.append(zalgoDown[rng.nextInt(zalgoDown.size)])
                }
            }
            i += charCount
        }
        return sb.toString()
    }

    fun repeatText(
        text: String,
        count: Int,
        newLine: Boolean
    ): String {
        val clean = text.ifBlank { "✨ Neon Vibes" }
        val safeCount = count.coerceIn(1, 50)
        val sep = if (newLine) "\n" else " "
        return List(safeCount) { clean }.joinToString(sep)
    }

    fun reverseText(text: String): String =
        UnicodeFontEngine.reverseCodePoints(text.ifBlank { "AI Fancy Text" })

    fun flipText(text: String): String = UnicodeFontEngine.upsideDown(text.ifBlank { "AI Fancy Text" })

    val invisibleOptions = listOf(
        InvisibleCharOption(
            id = "hangul_filler",
            name = "Hangul Filler",
            codePointLabel = "U+3164",
            description = "Best for blank Free Fire, PUBG, Discord & Instagram bios",
            charValue = "\u3164"
        ),
        InvisibleCharOption(
            id = "braille_blank",
            name = "Braille Pattern Blank",
            codePointLabel = "U+2800",
            description = "Ideal for WhatsApp blank messages & Instagram line breaks",
            charValue = "\u2800"
        ),
        InvisibleCharOption(
            id = "zero_width",
            name = "Zero-Width Space",
            codePointLabel = "U+200B",
            description = "Invisible zero-width splitter for hidden spacers & handles",
            charValue = "\u200B"
        ),
        InvisibleCharOption(
            id = "invisible_sep",
            name = "Invisible Separator",
            codePointLabel = "U+2063",
            description = "Compact invisible separator accepted by strict username filters",
            charValue = "\u2063"
        )
    )

    fun buildInvisibleString(option: InvisibleCharOption, count: Int): String {
        return option.charValue.repeat(count.coerceIn(1, 50))
    }
}
