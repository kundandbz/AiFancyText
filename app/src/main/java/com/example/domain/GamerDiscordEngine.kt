package com.example.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class GamePlatformSpec(
    val id: String,
    val name: String,
    val maxChars: Int,
    val maxUtf8Bytes: Int,
    val note: String
)

data class ByteCheckResult(
    val charCount: Int,
    val utf8Bytes: Int,
    val isCharValid: Boolean,
    val isByteValid: Boolean
) {
    val isValid: Boolean get() = isCharValid && isByteValid
}

data class StyledGamerTag(
    val styleName: String,
    val tag: String
)

data class DiscordStyledItem(
    val label: String,
    val formatted: String
)

data class DiscordTimestampItem(
    val flag: String,
    val label: String,
    val code: String,
    val preview: String
)

object GamerDiscordEngine {

    val gamePlatforms = listOf(
        GamePlatformSpec("freefire", "Free Fire", 12, 36, "Supports Unicode symbols & V-Badge up to 12 chars"),
        GamePlatformSpec("valorant", "Valorant", 16, 32, "Riot ID max 16 chars (plus #TAG)"),
        GamePlatformSpec("fortnite", "Fortnite", 16, 32, "Epic Display Name up to 16 chars"),
        GamePlatformSpec("bgmi", "PUBG / BGMI", 14, 28, "Clan & player nicknames up to 14 chars"),
        GamePlatformSpec("roblox", "Roblox", 20, 20, "Display name up to 20 standard chars"),
        GamePlatformSpec("steam", "Steam", 32, 64, "Full Unicode support up to 32 chars"),
        GamePlatformSpec("discord", "Discord", 32, 64, "Display & server nicknames up to 32 chars")
    )

    val vBadges = listOf("Ⓥ", "🆅", "✓", "✔", "☑", "♛")

    fun checkBytes(text: String, platform: GamePlatformSpec): ByteCheckResult {
        val codePoints = text.codePointCount(0, text.length)
        val bytes = text.toByteArray(Charsets.UTF_8).size
        return ByteCheckResult(
            charCount = codePoints,
            utf8Bytes = bytes,
            isCharValid = codePoints <= platform.maxChars,
            isByteValid = bytes <= platform.maxUtf8Bytes
        )
    }

    fun generateGamerTags(
        rawName: String,
        clanTag: String,
        includeVBadge: Boolean,
        vBadgeSymbol: String
    ): List<StyledGamerTag> {
        val base = rawName.ifBlank { "ShadowX" }.trim()
        val clan = clanTag.trim()
        val badgePrefix = if (includeVBadge) "$vBadgeSymbol " else ""
        val clanPrefix = if (clan.isNotEmpty()) "${UnicodeFontEngine.smallCaps(clan)}・" else ""
        val clanBracket = if (clan.isNotEmpty()) "『${clan.uppercase()}』" else ""

        return listOf(
            StyledGamerTag("Pro Wings", "${badgePrefix}꧁༒$clanPrefix${UnicodeFontEngine.boldSerif(base)}༒꧂"),
            StyledGamerTag("Esports Clean", "$badgePrefix$clanBracket${UnicodeFontEngine.sansBold(base)} ツ"),
            StyledGamerTag("Katana Clan", "${badgePrefix}メ $clanPrefix${UnicodeFontEngine.cyberStyle(base)} メ"),
            StyledGamerTag("V-Badge Elite", "${badgePrefix}『${UnicodeFontEngine.boldFraktur(base)}』"),
            StyledGamerTag("Sniper Rifle", "${badgePrefix}▄︻デ${UnicodeFontEngine.sansBold(base)}══━一"),
            StyledGamerTag("Ronin Slash", "${badgePrefix}乡$clanPrefix${UnicodeFontEngine.mangaBrush(base)}乡"),
            StyledGamerTag("Crown King", "${badgePrefix}♛ ${UnicodeFontEngine.smallCaps(base)} ♛"),
            StyledGamerTag("Lightning Squad", "${badgePrefix}⚡${clanBracket}${UnicodeFontEngine.currencyStyle(base)}⚡"),
            StyledGamerTag("Phantom Gothic", "${badgePrefix}† ${UnicodeFontEngine.boldFraktur(base)} †"),
            StyledGamerTag("Cyber HUD", "${badgePrefix}◢◤ ${UnicodeFontEngine.doubleStruck(base)} ◥◣"),
            StyledGamerTag("Dark Bubble", "${badgePrefix}${UnicodeFontEngine.darkBubbleStyle(base)}"),
            StyledGamerTag("Star Striker", "${badgePrefix}★彡${UnicodeFontEngine.boldScript(base)}彡★"),
            StyledGamerTag("Venom Fangs", "${badgePrefix}× ${UnicodeFontEngine.aesthetic(base)} ×"),
            StyledGamerTag("Reaper Crest", "${badgePrefix}☠︎ ${UnicodeFontEngine.sansBoldItalic(base)} ☠︎"),
            StyledGamerTag("Minimal Pro", "${badgePrefix}${clanPrefix}${UnicodeFontEngine.smallCaps(base)}〆"),
            StyledGamerTag("Nordic Warrior", "${badgePrefix}⚔ ${UnicodeFontEngine.elderRunes(base)} ⚔"),
            StyledGamerTag("Nova Frame", "${badgePrefix}【${UnicodeFontEngine.fullwidth(base)}】"),
            StyledGamerTag("Stealth Mono", "${badgePrefix}▸ ${UnicodeFontEngine.monospace(base)} ◂")
        )
    }

    fun generateDiscordChannels(rawName: String, emoji: String): List<DiscordStyledItem> {
        val clean = rawName.ifBlank { "announcements" }.trim()
        val small = UnicodeFontEngine.smallCaps(clean)
        val bold = UnicodeFontEngine.sansBold(clean)
        val mono = UnicodeFontEngine.monospace(clean)
        val italic = UnicodeFontEngine.sansItalic(clean)
        return listOf(
            DiscordStyledItem("Top Tree", "╭・$emoji・$small"),
            DiscordStyledItem("Mid Tree", "┃・$emoji・$small"),
            DiscordStyledItem("Bottom Tree", "╰・$emoji・$small"),
            DiscordStyledItem("Aesthetic Pipe", "✧┊$emoji・$small"),
            DiscordStyledItem("Cyber Arrow", "▸ $emoji┃$bold"),
            DiscordStyledItem("Minimal Dot", "$emoji・$small"),
            DiscordStyledItem("Double Frame", "╔═╡$emoji $bold"),
            DiscordStyledItem("Sparkle Bar", "✦・$emoji $italic"),
            DiscordStyledItem("Terminal Channel", "❯_$emoji-$mono"),
            DiscordStyledItem("Bracketed", "『$emoji』$small"),
            DiscordStyledItem("Crown VIP", "♛┊$emoji・$bold"),
            DiscordStyledItem("Divider Header", "━━ $emoji $bold ━━")
        )
    }

    fun generateDiscordRoles(rawName: String): List<DiscordStyledItem> {
        val clean = rawName.ifBlank { "Neon VIP" }.trim()
        return listOf(
            DiscordStyledItem("Founder Crest", "♛ • ${UnicodeFontEngine.boldSerif(clean)}"),
            DiscordStyledItem("Mod Shield", "❖ ${UnicodeFontEngine.sansBold(clean)}"),
            DiscordStyledItem("Sparkle Role", "✧ ${UnicodeFontEngine.smallCaps(clean)} ✧"),
            DiscordStyledItem("Cyber Tag", "◢ ${UnicodeFontEngine.cyberStyle(clean)} ◣"),
            DiscordStyledItem("Bracket Role", "【${UnicodeFontEngine.sansBold(clean)}】"),
            DiscordStyledItem("Minimal Dot", "◦ ${UnicodeFontEngine.monospace(clean)} ◦"),
            DiscordStyledItem("Gothic Elite", "✞ ${UnicodeFontEngine.boldFraktur(clean)}"),
            DiscordStyledItem("Script Luxe", "✦ ${UnicodeFontEngine.boldScript(clean)}")
        )
    }

    fun buildDiscordTimestamps(epochSeconds: Long, nowEpochSeconds: Long): List<DiscordTimestampItem> {
        val date = Date(epochSeconds * 1000L)
        val locale = Locale.getDefault()
        val shortTime = SimpleDateFormat("h:mm a", locale).format(date)
        val longTime = SimpleDateFormat("h:mm:ss a", locale).format(date)
        val shortDate = SimpleDateFormat("MM/dd/yyyy", locale).format(date)
        val longDate = SimpleDateFormat("MMMM d, yyyy", locale).format(date)
        val shortDateTime = SimpleDateFormat("MMMM d, yyyy h:mm a", locale).format(date)
        val longDateTime = SimpleDateFormat("EEEE, MMMM d, yyyy h:mm a", locale).format(date)
        val relative = formatRelative(epochSeconds - nowEpochSeconds)

        return listOf(
            DiscordTimestampItem("R", "Relative Time", "<t:$epochSeconds:R>", relative),
            DiscordTimestampItem("f", "Short Date & Time", "<t:$epochSeconds:f>", shortDateTime),
            DiscordTimestampItem("F", "Full Date & Time", "<t:$epochSeconds:F>", longDateTime),
            DiscordTimestampItem("t", "Short Time", "<t:$epochSeconds:t>", shortTime),
            DiscordTimestampItem("T", "Long Time", "<t:$epochSeconds:T>", longTime),
            DiscordTimestampItem("d", "Short Date", "<t:$epochSeconds:d>", shortDate),
            DiscordTimestampItem("D", "Long Date", "<t:$epochSeconds:D>", longDate)
        )
    }

    private fun formatRelative(deltaSeconds: Long): String {
        val absSec = abs(deltaSeconds)
        val isFuture = deltaSeconds >= 0
        val phrase = when {
            absSec < 45 -> "a few seconds"
            absSec < 3600 -> "${(absSec / 60).coerceAtLeast(1)} minutes"
            absSec < 86400 -> "${(absSec / 3600).coerceAtLeast(1)} hours"
            else -> "${(absSec / 86400).coerceAtLeast(1)} days"
        }
        return if (isFuture) "in $phrase" else "$phrase ago"
    }
}
