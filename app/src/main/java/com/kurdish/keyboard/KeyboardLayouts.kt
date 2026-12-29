package com.kurdish.keyboard

enum class KeyboardMode {
    KURDISH,
    ENGLISH,
    SYMBOLS_1,
    SYMBOLS_2,
    EMOJI
}

enum class KeyStyle {
    NORMAL,
    ACTION,
    SUBTLE,
    SPACE
}

enum class KeyAction {
    CHAR,
    BACKSPACE,
    ENTER,
    SPACE,
    SWITCH_SYMBOLS_1,
    SWITCH_SYMBOLS_2,
    SWITCH_ALPHA,
    SWITCH_LANG,
    SHIFT,
    SETTINGS,
    EMOJI_PANEL,
    VOICE,
    COMMA_OR_MIC,
    PERIOD_OR_QUESTION,
    NOOP
}

data class KeySpec(
    val label: String = "",
    val output: String = label,
    val weight: Float = 1f,
    val action: KeyAction = KeyAction.CHAR,
    val style: KeyStyle = KeyStyle.NORMAL,
    val iconRes: Int = 0,
    val topHintIconRes: Int = 0,
    val topHintText: String = "",
    val topLeftIconRes: Int = 0,
    val alternates: List<String> = emptyList(),
    val isNumberRow: Boolean = false
)

data class EmojiCategory(
    val icon: String,
    val title: String,
    val emojis: List<String>
)

object KeyboardLayouts {

    val numberRow: List<KeySpec> = listOf(
        KeySpec("1", alternates = listOf("١", "¹", "½", "⅓")),
        KeySpec("2", alternates = listOf("٢", "²", "⅔")),
        KeySpec("3", alternates = listOf("٣", "³", "¾")),
        KeySpec("4", alternates = listOf("٤", "⁴", "¼")),
        KeySpec("5", alternates = listOf("٥", "⁵", "٪")),
        KeySpec("6", alternates = listOf("٦", "⁶")),
        KeySpec("7", alternates = listOf("٧", "⁷")),
        KeySpec("8", alternates = listOf("٨", "⁸")),
        KeySpec("9", alternates = listOf("٩", "⁹")),
        KeySpec("0", alternates = listOf("٠", "⁰", "°"))
    ).map { it.copy(isNumberRow = true) }

    // Exact layout matching the user's attached screenshot (left to right):
    // Row 1 (numbers): 1 2 3 4 5 6 7 8 9 0
    // Row 2: چ پ ق ف غ ع ھ خ ح ج
    // Row 3: ش س ی ب ل ا ت ن م ک
    // Row 4: ئ ۆ ێ ر ڵ ە و ز ڤ گ
    // Row 5: ، ! ؟ ڕ د : - ژ [⌫]
    // Row 6: [١٢٣/⚙] [,/🎤] [🌐] [کوردی] [./؟] [↵/😊]
    fun kurdishRows(showNumberRow: Boolean): List<List<KeySpec>> {
        val rows = mutableListOf<List<KeySpec>>()
        if (showNumberRow) {
            rows.add(numberRow)
        }
        rows.add(
            listOf(
                KeySpec("چ", alternates = listOf("ج")),
                KeySpec("پ", alternates = listOf("ب")),
                KeySpec("ق", alternates = listOf("ك")),
                KeySpec("ف", alternates = listOf("ڤ")),
                KeySpec("غ", alternates = listOf("ع")),
                KeySpec("ع", alternates = listOf("غ")),
                KeySpec("\u06BE", alternates = listOf("ە", "ه", "ة", "ھ")), // ھ Heh Doachashmee
                KeySpec("خ", alternates = listOf("ح", "ج")),
                KeySpec("ح", alternates = listOf("خ", "ج")),
                KeySpec("ج", alternates = listOf("چ", "ح"))
            )
        )
        rows.add(
            listOf(
                KeySpec("ش", alternates = listOf("س", "ص", "ث")),
                KeySpec("س", alternates = listOf("ش", "ص", "ث")),
                KeySpec("ی", alternates = listOf("ێ", "ئ", "ي", "ى")),
                KeySpec("ب", alternates = listOf("پ")),
                KeySpec("ل", alternates = listOf("ڵ")),
                KeySpec("ا", alternates = listOf("آ", "أ", "إ", "ٱ")),
                KeySpec("ت", alternates = listOf("ط", "ة", "ث")),
                KeySpec("ن", alternates = listOf("ں")),
                KeySpec("م"),
                KeySpec("ک", alternates = listOf("ك", "گ"))
            )
        )
        rows.add(
            listOf(
                KeySpec("ئ", alternates = listOf("ء", "أ", "إ", "ؤ", "ئ")),
                KeySpec("ۆ", alternates = listOf("و", "ؤ", "وو")),
                KeySpec("ێ", alternates = listOf("ی", "ي", "ى", "ئ")),
                KeySpec("ر", alternates = listOf("ڕ")),
                KeySpec("ڵ", alternates = listOf("ل")),
                KeySpec("ە", alternates = listOf("ه", "\u06BE", "ة")),
                KeySpec("و", alternates = listOf("ۆ", "ؤ", "وو")),
                KeySpec("ز", alternates = listOf("ژ", "ذ", "ظ", "ض")),
                KeySpec("ڤ", alternates = listOf("ف")),
                KeySpec("گ", alternates = listOf("ک", "ك"))
            )
        )
        rows.add(
            listOf(
                KeySpec("،", alternates = listOf(",", "؛", ";", "«", "»")),
                KeySpec("!", alternates = listOf("¡", "؟", "?")),
                KeySpec("؟", alternates = listOf("?", "؛", "!")),
                KeySpec("ڕ", alternates = listOf("ر")),
                KeySpec("د", alternates = listOf("ذ", "ض")),
                KeySpec(":", alternates = listOf(";", "؛")),
                KeySpec("-", alternates = listOf("_", "–", "—", "/")),
                KeySpec("ژ", alternates = listOf("ز", "ذ")),
                KeySpec(
                    label = "",
                    weight = 2.0f,
                    action = KeyAction.BACKSPACE,
                    style = KeyStyle.ACTION,
                    iconRes = R.drawable.ic_backspace
                )
            )
        )
        rows.add(
            listOf(
                KeySpec(
                    label = "١٢٣",
                    weight = 1.45f,
                    action = KeyAction.SWITCH_SYMBOLS_1,
                    style = KeyStyle.ACTION,
                    topHintIconRes = R.drawable.ic_settings
                ),
                KeySpec(
                    label = ",",
                    output = ",",
                    weight = 1.0f,
                    action = KeyAction.COMMA_OR_MIC,
                    style = KeyStyle.ACTION,
                    topHintIconRes = R.drawable.ic_mic,
                    alternates = listOf("،", "؛", ";")
                ),
                KeySpec(
                    label = "",
                    weight = 1.0f,
                    action = KeyAction.SWITCH_LANG,
                    style = KeyStyle.SUBTLE,
                    iconRes = R.drawable.ic_lang_switch
                ),
                KeySpec(
                    label = "کوردی",
                    output = " ",
                    weight = 3.95f,
                    action = KeyAction.SPACE,
                    style = KeyStyle.SPACE,
                    topLeftIconRes = R.drawable.ic_globe
                ),
                KeySpec(
                    label = ".",
                    output = ".",
                    weight = 1.0f,
                    action = KeyAction.PERIOD_OR_QUESTION,
                    style = KeyStyle.ACTION,
                    topHintText = "؟",
                    alternates = listOf("؟", "،", "!", ":", ";", "…", "/", "@")
                ),
                KeySpec(
                    label = "",
                    weight = 1.6f,
                    action = KeyAction.ENTER,
                    style = KeyStyle.ACTION,
                    iconRes = R.drawable.ic_enter,
                    topHintIconRes = R.drawable.ic_emoji
                )
            )
        )
        return rows
    }

    fun englishRows(showNumberRow: Boolean, shiftState: Int): List<List<KeySpec>> {
        fun caseOf(s: String) = if (shiftState > 0) s.uppercase() else s
        val rows = mutableListOf<List<KeySpec>>()
        if (showNumberRow) {
            rows.add(numberRow)
        }
        rows.add(
            listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").map { ch ->
                val c = caseOf(ch)
                KeySpec(c, c, alternates = englishAlternates(ch, shiftState > 0))
            }
        )
        rows.add(
            listOf(KeySpec("", weight = 0.45f, action = KeyAction.NOOP, style = KeyStyle.SUBTLE)) +
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").map { ch ->
                    val c = caseOf(ch)
                    KeySpec(c, c, alternates = englishAlternates(ch, shiftState > 0))
                } +
                listOf(KeySpec("", weight = 0.45f, action = KeyAction.NOOP, style = KeyStyle.SUBTLE))
        )
        rows.add(
            listOf(
                KeySpec(
                    label = "",
                    weight = 1.5f,
                    action = KeyAction.SHIFT,
                    style = KeyStyle.ACTION,
                    iconRes = if (shiftState > 0) R.drawable.ic_shift_filled else R.drawable.ic_shift
                )
            ) +
                listOf("z", "x", "c", "v", "b", "n", "m").map { ch ->
                    val c = caseOf(ch)
                    KeySpec(c, c, alternates = englishAlternates(ch, shiftState > 0))
                } +
                listOf(
                    KeySpec(
                        label = "",
                        weight = 1.5f,
                        action = KeyAction.BACKSPACE,
                        style = KeyStyle.ACTION,
                        iconRes = R.drawable.ic_backspace
                    )
                )
        )
        rows.add(
            listOf(
                KeySpec(
                    label = "123",
                    weight = 1.45f,
                    action = KeyAction.SWITCH_SYMBOLS_1,
                    style = KeyStyle.ACTION,
                    topHintIconRes = R.drawable.ic_settings
                ),
                KeySpec(
                    label = ",",
                    output = ",",
                    weight = 1.0f,
                    action = KeyAction.COMMA_OR_MIC,
                    style = KeyStyle.ACTION,
                    topHintIconRes = R.drawable.ic_mic,
                    alternates = listOf(";", ":", "!")
                ),
                KeySpec(
                    label = "",
                    weight = 1.0f,
                    action = KeyAction.SWITCH_LANG,
                    style = KeyStyle.SUBTLE,
                    iconRes = R.drawable.ic_lang_switch
                ),
                KeySpec(
                    label = "English",
                    output = " ",
                    weight = 3.95f,
                    action = KeyAction.SPACE,
                    style = KeyStyle.SPACE,
                    topLeftIconRes = R.drawable.ic_globe
                ),
                KeySpec(
                    label = ".",
                    output = ".",
                    weight = 1.0f,
                    action = KeyAction.PERIOD_OR_QUESTION,
                    style = KeyStyle.ACTION,
                    topHintText = "?",
                    alternates = listOf("?", "!", ",", ":", ";", "@", "/", "-")
                ),
                KeySpec(
                    label = "",
                    weight = 1.6f,
                    action = KeyAction.ENTER,
                    style = KeyStyle.ACTION,
                    iconRes = R.drawable.ic_enter,
                    topHintIconRes = R.drawable.ic_emoji
                )
            )
        )
        return rows
    }

    fun symbols1Rows(isKurdishBase: Boolean): List<List<KeySpec>> {
        val alphaLabel = if (isKurdishBase) "کوردی" else "ABC"
        return listOf(
            listOf("١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "٠").mapIndexed { idx, ar ->
                val west = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")[idx]
                KeySpec(ar, ar, alternates = listOf(west), isNumberRow = true)
            },
            listOf("@", "#", "$", "%", "&", "*", "-", "+", "(", ")").map { KeySpec(it) },
            listOf("=", "/", "\\", "|", "_", "~", "<", ">", "\"", "'").map { KeySpec(it) },
            listOf(
                KeySpec("=\\<", weight = 1.5f, action = KeyAction.SWITCH_SYMBOLS_2, style = KeyStyle.ACTION)
            ) +
                listOf("،", "؛", ":", "!", "؟", "«", "»").map { KeySpec(it) } +
                listOf(
                    KeySpec(
                        label = "",
                        weight = 1.5f,
                        action = KeyAction.BACKSPACE,
                        style = KeyStyle.ACTION,
                        iconRes = R.drawable.ic_backspace
                    )
                ),
            listOf(
                KeySpec(alphaLabel, weight = 1.55f, action = KeyAction.SWITCH_ALPHA, style = KeyStyle.ACTION),
                KeySpec(",", output = ",", weight = 1.0f, style = KeyStyle.ACTION),
                KeySpec(
                    label = "",
                    weight = 1.0f,
                    action = KeyAction.SWITCH_LANG,
                    style = KeyStyle.SUBTLE,
                    iconRes = R.drawable.ic_lang_switch
                ),
                KeySpec(
                    label = if (isKurdishBase) "کوردی" else "English",
                    output = " ",
                    weight = 3.85f,
                    action = KeyAction.SPACE,
                    style = KeyStyle.SPACE,
                    topLeftIconRes = R.drawable.ic_globe
                ),
                KeySpec(".", output = ".", weight = 1.0f, style = KeyStyle.ACTION, alternates = listOf("…", "?", "؟")),
                KeySpec(
                    label = "",
                    weight = 1.6f,
                    action = KeyAction.ENTER,
                    style = KeyStyle.ACTION,
                    iconRes = R.drawable.ic_enter,
                    topHintIconRes = R.drawable.ic_emoji
                )
            )
        )
    }

    fun symbols2Rows(isKurdishBase: Boolean): List<List<KeySpec>> {
        val alphaLabel = if (isKurdishBase) "کوردی" else "ABC"
        return listOf(
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { KeySpec(it, isNumberRow = true) },
            listOf("€", "£", "¥", "₹", "°", "•", "✓", "×", "÷", "٪").map { KeySpec(it) },
            listOf("©", "®", "™", "§", "¶", "^", "±", "≠", "≈", "∞").map { KeySpec(it) },
            listOf(
                KeySpec("١٢٣", weight = 1.5f, action = KeyAction.SWITCH_SYMBOLS_1, style = KeyStyle.ACTION)
            ) +
                listOf("[", "]", "{", "}", "‹", "›", "…").map { KeySpec(it) } +
                listOf(
                    KeySpec(
                        label = "",
                        weight = 1.5f,
                        action = KeyAction.BACKSPACE,
                        style = KeyStyle.ACTION,
                        iconRes = R.drawable.ic_backspace
                    )
                ),
            listOf(
                KeySpec(alphaLabel, weight = 1.55f, action = KeyAction.SWITCH_ALPHA, style = KeyStyle.ACTION),
                KeySpec("؟", weight = 1.0f, style = KeyStyle.ACTION),
                KeySpec(
                    label = "",
                    weight = 1.0f,
                    action = KeyAction.SWITCH_LANG,
                    style = KeyStyle.SUBTLE,
                    iconRes = R.drawable.ic_lang_switch
                ),
                KeySpec(
                    label = if (isKurdishBase) "کوردی" else "English",
                    output = " ",
                    weight = 3.85f,
                    action = KeyAction.SPACE,
                    style = KeyStyle.SPACE,
                    topLeftIconRes = R.drawable.ic_globe
                ),
                KeySpec(".", output = ".", weight = 1.0f, style = KeyStyle.ACTION),
                KeySpec(
                    label = "",
                    weight = 1.6f,
                    action = KeyAction.ENTER,
                    style = KeyStyle.ACTION,
                    iconRes = R.drawable.ic_enter,
                    topHintIconRes = R.drawable.ic_emoji
                )
            )
        )
    }

    private fun englishAlternates(lower: String, upper: Boolean): List<String> {
        val list = when (lower) {
            "a" -> listOf("à", "á", "â", "ä", "æ", "ã", "å")
            "e" -> listOf("è", "é", "ê", "ë", "ē")
            "i" -> listOf("ì", "í", "î", "ï", "ī")
            "o" -> listOf("ò", "ó", "ô", "ö", "ø", "õ")
            "u" -> listOf("ù", "ú", "û", "ü", "ū")
            "c" -> listOf("ç", "ć", "č")
            "n" -> listOf("ñ", "ń")
            "s" -> listOf("ş", "š", "ß")
            "q" -> listOf("1")
            "w" -> listOf("2")
            "r" -> listOf("4")
            "t" -> listOf("5")
            "y" -> listOf("6")
            "p" -> listOf("0")
            else -> emptyList()
        }
        return if (upper) list.map { it.uppercase() } else list
    }

    val emojiCategories: List<EmojiCategory> = listOf(
        EmojiCategory(
            icon = "😀",
            title = "Smileys",
            emojis = listOf(
                "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂",
                "🙂", "😉", "😊", "😇", "🥰", "😍", "🤩", "😘",
                "😋", "😜", "🤪", "🤗", "🤭", "🤔", "🤫", "😐",
                "😑", "😶", "😏", "😒", "🙄", "😬", "😌", "😔",
                "😴", "😷", "🤒", "🥳", "😎", "🤓", "😕", "😢",
                "😭", "😤", "😠", "😡", "😱", "😳", "🥺", "🙏"
            )
        ),
        EmojiCategory(
            icon = "❤️",
            title = "Hearts",
            emojis = listOf(
                "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
                "🤎", "💔", "❣️", "💕", "💞", "💓", "💗", "💖",
                "💘", "💝", "💟", "✨", "⭐", "🌟", "💫", "🔥",
                "💯", "✅", "❌", "⭕", "🎉", "🎊", "🎈", "🎁"
            )
        ),
        EmojiCategory(
            icon = "👍",
            title = "Hands",
            emojis = listOf(
                "👍", "👎", "👌", "✌️", "🤞", "🤟", "🤘", "🤙",
                "👈", "👉", "👆", "👇", "☝️", "✋", "🤚", "🖐️",
                "👋", "👏", "🙌", "👐", "🤲", "🤝", "🙏", "💪"
            )
        ),
        EmojiCategory(
            icon = "🌹",
            title = "Nature",
            emojis = listOf(
                "🌹", "🌷", "🌸", "🌺", "🌻", "🌼", "🌿", "🍀",
                "☀️", "🌙", "⭐", "🌈", "☁️", "🌧️", "❄️", "💧",
                "☕", "🍵", "🍎", "🍊", "🍇", "🍉", "🍕", "🍰",
                "🚗", "✈️", "🏠", "📱", "💻", "🎵", "📸", "⚽"
            )
        )
    )
}
