package com.example.domain

data class SymbolGroup(
    val id: String,
    val title: String,
    val items: List<String>
)

data class DividerItem(
    val label: String,
    val category: String,
    val text: String
)

data class KaomojiItem(
    val label: String,
    val category: String,
    val text: String
)

object SymbolCatalog {

    val symbolGroups = listOf(
        SymbolGroup(
            id = "stars",
            title = "Stars & Sparkles",
            items = listOf(
                "✦", "✧", "★", "☆", "✪", "✫", "✬", "✭", "✮", "✯",
                "✰", "✱", "✲", "✳", "✴", "✵", "✶", "✷", "✸", "✹",
                "✺", "✻", "✼", "✽", "✾", "✿", "❀", "❁", "❂", "❃",
                "❄", "❅", "❆", "❇", "❈", "❉", "❊", "❋", "⋆", "˚",
                "⊹", "₊", "⁺", "˖", "°", "✩", "✨", "⚡", "☄", "☾", "☽"
            )
        ),
        SymbolGroup(
            id = "hearts",
            title = "Hearts & Coquette",
            items = listOf(
                "♡", "♥", "❤", "❥", "❣", "❦", "❧", "დ", "ღ", "۵",
                "ლ", "ଓ", "୨୧", "ʚ", "ɞ", "꒰", "꒱", "ೀ", "𐙚", "✿",
                "❀", "❁", "✾", "⚘", "☘", "❦", "💘", "🖤", "💜", "🤍"
            )
        ),
        SymbolGroup(
            id = "gaming",
            title = "Gaming & Crowns",
            items = listOf(
                "♛", "♕", "♚", "♔", "♜", "♞", "♝", "♟", "⚔", "🛡",
                "☠", "☢", "☣", "⚡", "🔥", "Ⓥ", "🆅", "✓", "✔", "メ",
                "乡", "ツ", "〆", "亗", "☬", "༒", "꧁", "꧂", "༺", "༻",
                "†", "‡", "✞", "✟", "✠", "❖", "◈", "◇", "◆", "⬟"
            )
        ),
        SymbolGroup(
            id = "arrows",
            title = "Arrows & Pointers",
            items = listOf(
                "→", "←", "↑", "↓", "↔", "↕", "↖", "↗", "↘", "↙",
                "➔", "➜", "➝", "➞", "➟", "➠", "➡", "➢", "➣", "➤",
                "➥", "➦", "➧", "➨", "➳", "➴", "➵", "➶", "➷", "➸",
                "↳", "↲", "↱", "↰", "»", "«", "›", "‹", "▸", "◂", "❯", "❮"
            )
        ),
        SymbolGroup(
            id = "brackets",
            title = "Brackets & Frames",
            items = listOf(
                "「", "」", "『", "』", "【", "】", "〔", "〕", "〖", "〗",
                "〚", "〛", "《", "》", "〈", "〉", "«", "»", "‹", "›",
                "╭", "╮", "╯", "╰", "┃", "┊", "║", "═", "╔", "╗",
                "╚", "╝", "◢", "◣", "◤", "◥", "▌", "▐", "▓", "▒"
            )
        ),
        SymbolGroup(
            id = "music_tech",
            title = "Music, Tech & Zodiac",
            items = listOf(
                "♩", "♪", "♫", "♬", "♭", "♮", "♯", "∞", "≈", "≠",
                "≤", "≥", "±", "×", "÷", "√", "∑", "∏", "∆", "Ω",
                "π", "µ", "§", "¶", "⌘", "⌥", "⇧", "⏎", "⌫", "⌚",
                "♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏", "♐", "♑", "♒", "♓"
            )
        )
    )

    val dividers = listOf(
        DividerItem("Sparkle Trail", "Aesthetic", "✧･ﾟ: *✧･ﾟ:* 　　 *:･ﾟ✧*:･ﾟ✧"),
        DividerItem("Diamond Bar", "Aesthetic", "━━━━━━ ◦ ❖ ◦ ━━━━━━"),
        DividerItem("Starlight Line", "Aesthetic", "────── ⋆⋅☆⋅⋆ ──────"),
        DividerItem("Coquette Ribbon", "Aesthetic", "・┆✦ʚ♡ɞ✦ ┆・"),
        DividerItem("Moon Phases", "Aesthetic", "· · ─────── ·☾· ─────── · ·"),
        DividerItem("Soft Floral", "Aesthetic", "❀。• *₊°。 ❀°。❀。• *₊°。 ❀°。"),
        DividerItem("Cloud Divider", "Aesthetic", "☁︎ ⋆ ˚｡⋆୨୧˚　˚୨୧⋆｡˚ ⋆ ☁︎"),
        DividerItem("Dotted Minimal", "Minimal", "• • • ━━━━━━━━━━━━ • • •"),
        DividerItem("Thin Dash", "Minimal", "────────── ∘◦✦◦∘ ──────────"),
        DividerItem("Clean Arrows", "Minimal", "»—————————–✄"),
        DividerItem("Double Rule", "Discord", "═══════════════════════════"),
        DividerItem("Discord Header", "Discord", "╔═══════ ≪ °❈° ≫ ═══════╗"),
        DividerItem("Discord Footer", "Discord", "╚═══════ ≪ °❈° ≫ ═══════╝"),
        DividerItem("Channel Tree Top", "Discord", "╭── ⋅ ⋅ ── ✩ ── ⋅ ⋅ ──╮"),
        DividerItem("Channel Tree End", "Discord", "╰── ⋅ ⋅ ── ✩ ── ⋅ ⋅ ──╯"),
        DividerItem("Cyber HUD Bar", "Gaming", "◢◤◢◤◢◤◢◤◢◤◢◤◢◤◢◤"),
        DividerItem("Pro Esports Line", "Gaming", "▀▄▀▄▀▄▀▄▀▄▀▄▀▄▀▄"),
        DividerItem("Gothic Crest", "Gaming", "꧁༺ ━━━━━━━━━━━━━━ ༻꧂"),
        DividerItem("Sword Divider", "Gaming", "═══════ ೋღ ⚔ ღೋ ═══════"),
        DividerItem("Audio Equalizer", "Music", "ılı.lıllılı.ıllı..ılı.lıllılı.ıllı"),
        DividerItem("Heartbeat", "Aesthetic", "───♡─────────────"),
        DividerItem("Wave Line", "Minimal", "〰〰〰〰〰〰〰〰〰〰〰〰"),
        DividerItem("Star Cluster", "Aesthetic", "⋆｡ﾟ☁︎｡⋆｡ ﾟ☾ ﾟ｡⋆"),
        DividerItem("Notion Minimal", "Minimal", "✦ ────────────────────── ✦")
    )

    val kaomojis = listOf(
        KaomojiItem("Sparkle Magic", "Cute", "(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧"),
        KaomojiItem("Happy Blush", "Cute", "(✿◠‿◠)"),
        KaomojiItem("Bear Hug", "Cute", "ʕ•ᴥ•ʔ"),
        KaomojiItem("Kitty Wave", "Cute", "(=^･ω･^=)"),
        KaomojiItem("Cozy Smile", "Cute", "(｡♥‿♥｡)"),
        KaomojiItem("Shy Peek", "Cute", "(⁄ ⁄•⁄ω⁄•⁄ ⁄)"),
        KaomojiItem("Flower Joy", "Cute", "(◕‿◕✿)"),
        KaomojiItem("Starry Eyes", "Happy", "(★ω★)"),
        KaomojiItem("Celebrate", "Happy", "\\( ﾟヮﾟ)/"),
        KaomojiItem("Dancing Vibe", "Happy", "♪┏(・o･)┛♪┗ ( ･o･) ┓♪"),
        KaomojiItem("Peace Sign", "Happy", "( ˘ ³˘)♥"),
        KaomojiItem("Wink Spark", "Happy", "(^_~)☆"),
        KaomojiItem("Classic Shrug", "Cool", "¯\\_(ツ)_/¯"),
        KaomojiItem("Sunglasses Pro", "Cool", "(▀̿Ĺ̯▀̿ ̿)"),
        KaomojiItem("Lenny Smirk", "Cool", "( ͡° ͜ʖ ͡°)"),
        KaomojiItem("Chill Vibes", "Cool", "(⌐■_■)"),
        KaomojiItem("Table Flip", "Gaming", "(╯°□°）╯︵ ┻━┻"),
        KaomojiItem("Put Table Back", "Gaming", "┬─┬ ノ( ゜-゜ノ)"),
        KaomojiItem("Boss Fight", "Gaming", "(ง'̀-'́)ง"),
        KaomojiItem("Magic Beam", "Gaming", "(∩｀-´)⊃━☆ﾟ.*･｡ﾟ"),
        KaomojiItem("GG Flex", "Gaming", "ᕙ(⇀‸↼‶)ᕗ"),
        KaomojiItem("Sniper Lock", "Gaming", "(҂‾ ▵‾)︻デ═一"),
        KaomojiItem("Soft Sad", "Mood", "(ಥ﹏ಥ)"),
        KaomojiItem("Tired Mode", "Mood", "(－_－) zzZ"),
        KaomojiItem("Confused", "Mood", "(・_・;)"),
        KaomojiItem("Blank Stare", "Mood", "(¬_¬ )")
    )
}
