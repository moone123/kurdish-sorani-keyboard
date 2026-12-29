package com.kurdish.keyboard

enum class KeyboardMode {
    KURDISH,
    ARABIC,
    ENGLISH,
    SYMBOLS_1,
    SYMBOLS_2,
    EMOJI,
    CLIPBOARD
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
    CLIPBOARD_PANEL,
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
        rows.add(bottomBar(alphaMode = KeyboardMode.KURDISH, symbolsLabel = "١٢٣", spaceLabel = "کوردی", questionHint = "؟"))
        return rows
    }

    // Complete standard Arabic layout containing all 28 Arabic letters + ئ ء ؤ لا ى ة + tashkeel:
    // Row 1 (numbers): 1 2 3 4 5 6 7 8 9 0
    // Row 2: ض ص ث ق ف غ ع ه خ ح ج
    // Row 3: ش س ي ب ل ا ت ن م ك ط
    // Row 4: ئ ء ؤ ر لا ى ة و ز ظ
    // Row 5: ، ! ؟ د ذ : - ّ [⌫]
    // Row 6: [١٢٣/⚙] [,/🎤] [🌐] [العربية] [./؟] [↵/😊]
    fun arabicRows(showNumberRow: Boolean): List<List<KeySpec>> {
        val rows = mutableListOf<List<KeySpec>>()
        if (showNumberRow) {
            rows.add(numberRow)
        }
        rows.add(
            listOf(
                KeySpec("ض", alternates = listOf("ص", "ظ")),
                KeySpec("ص", alternates = listOf("ض", "س")),
                KeySpec("ث", alternates = listOf("ت", "س")),
                KeySpec("ق", alternates = listOf("ڨ", "ك")),
                KeySpec("ف", alternates = listOf("ڤ")),
                KeySpec("غ", alternates = listOf("ع")),
                KeySpec("ع", alternates = listOf("غ")),
                KeySpec("ه", alternates = listOf("ة", "ھ", "ە")),
                KeySpec("خ", alternates = listOf("ح", "ج")),
                KeySpec("ح", alternates = listOf("خ", "ج")),
                KeySpec("ج", alternates = listOf("چ", "ح"))
            )
        )
        rows.add(
            listOf(
                KeySpec("ش", alternates = listOf("س", "ث")),
                KeySpec("س", alternates = listOf("ش", "ص")),
                KeySpec("ي", alternates = listOf("ى", "ئ", "ی", "ێ")),
                KeySpec("ب", alternates = listOf("پ")),
                KeySpec("ل", alternates = listOf("لا", "لأ", "لإ", "لآ", "ڵ")),
                KeySpec("ا", alternates = listOf("أ", "إ", "آ", "ٱ")),
                KeySpec("ت", alternates = listOf("ة", "ط", "ث")),
                KeySpec("ن", alternates = listOf("ں")),
                KeySpec("م"),
                KeySpec("ك", alternates = listOf("ک", "گ")),
                KeySpec("ط", alternates = listOf("ظ", "ت"))
            )
        )
        rows.add(
            listOf(
                KeySpec("ئ", alternates = listOf("ي", "ى", "ء")),
                KeySpec("ء", alternates = listOf("أ", "إ", "ئ", "ؤ")),
                KeySpec("ؤ", alternates = listOf("و", "ء")),
                KeySpec("ر", alternates = listOf("ڕ", "ز")),
                KeySpec("لا", "لا", alternates = listOf("لأ", "لإ", "لآ")),
                KeySpec("ى", alternates = listOf("ي", "ئ", "أ")),
                KeySpec("ة", alternates = listOf("ه", "ت")),
                KeySpec("و", alternates = listOf("ؤ", "ۆ")),
                KeySpec("ز", alternates = listOf("ذ", "ژ", "ظ")),
                KeySpec("ظ", alternates = listOf("ض", "ذ", "ط"))
            )
        )
        rows.add(
            listOf(
                KeySpec("،", alternates = listOf(",", "؛", ";", "«", "»")),
                KeySpec("!", alternates = listOf("¡", "؟", "?")),
                KeySpec("؟", alternates = listOf("?", "؛", "!")),
                KeySpec("د", alternates = listOf("ذ", "ض")),
                KeySpec("ذ", alternates = listOf("د", "ز")),
                KeySpec(":", alternates = listOf(";", "؛")),
                KeySpec("-", alternates = listOf("_", "ـ", "–", "—")),
                KeySpec("ّ", alternates = listOf("َ", "ُ", "ِ", "ً", "ٌ", "ٍ", "ْ", "ـ")),
                KeySpec(
                    label = "",
                    weight = 2.0f,
                    action = KeyAction.BACKSPACE,
                    style = KeyStyle.ACTION,
                    iconRes = R.drawable.ic_backspace
                )
            )
        )
        rows.add(bottomBar(alphaMode = KeyboardMode.ARABIC, symbolsLabel = "١٢٣", spaceLabel = "العربية", questionHint = "؟"))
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
        rows.add(bottomBar(alphaMode = KeyboardMode.ENGLISH, symbolsLabel = "123", spaceLabel = "English", questionHint = "?"))
        return rows
    }

    private fun bottomBar(
        alphaMode: KeyboardMode,
        symbolsLabel: String,
        spaceLabel: String,
        questionHint: String
    ): List<KeySpec> {
        val periodAlternates = if (alphaMode == KeyboardMode.ENGLISH) {
            listOf("?", "!", ",", ":", ";", "@", "/", "-")
        } else {
            listOf("؟", "،", "!", ":", ";", "…", "/", "@")
        }
        val commaAlternates = if (alphaMode == KeyboardMode.ENGLISH) {
            listOf(";", ":", "!")
        } else {
            listOf("،", "؛", ";")
        }
        return listOf(
            KeySpec(
                label = symbolsLabel,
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
                alternates = commaAlternates
            ),
            KeySpec(
                label = "",
                weight = 1.0f,
                action = KeyAction.SWITCH_LANG,
                style = KeyStyle.SUBTLE,
                iconRes = R.drawable.ic_lang_switch
            ),
            KeySpec(
                label = spaceLabel,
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
                topHintText = questionHint,
                alternates = periodAlternates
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
    }

    fun symbols1Rows(baseMode: KeyboardMode): List<List<KeySpec>> {
        val alphaLabel = alphaLabelFor(baseMode)
        val spaceLabel = spaceLabelFor(baseMode)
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
                    label = spaceLabel,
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

    fun symbols2Rows(baseMode: KeyboardMode): List<List<KeySpec>> {
        val alphaLabel = alphaLabelFor(baseMode)
        val spaceLabel = spaceLabelFor(baseMode)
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
                    label = spaceLabel,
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

    fun alphaLabelFor(mode: KeyboardMode): String = when (mode) {
        KeyboardMode.ARABIC -> "عربي"
        KeyboardMode.ENGLISH -> "ABC"
        else -> "کوردی"
    }

    fun spaceLabelFor(mode: KeyboardMode): String = when (mode) {
        KeyboardMode.ARABIC -> "العربية"
        KeyboardMode.ENGLISH -> "English"
        else -> "کوردی"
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
