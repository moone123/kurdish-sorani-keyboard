package com.kurdish.keyboard

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("kurdish_keyboard_prefs", Context.MODE_PRIVATE)

    var hapticEnabled: Boolean
        get() = sp.getBoolean(KEY_HAPTIC, true)
        set(value) = sp.edit().putBoolean(KEY_HAPTIC, value).apply()

    var soundEnabled: Boolean
        get() = sp.getBoolean(KEY_SOUND, false)
        set(value) = sp.edit().putBoolean(KEY_SOUND, value).apply()

    var popupEnabled: Boolean
        get() = sp.getBoolean(KEY_POPUP, true)
        set(value) = sp.edit().putBoolean(KEY_POPUP, value).apply()

    var darkTheme: Boolean
        get() = sp.getBoolean(KEY_DARK_THEME, false)
        set(value) = sp.edit().putBoolean(KEY_DARK_THEME, value).apply()

    var showNumberRow: Boolean
        get() = sp.getBoolean(KEY_NUMBER_ROW, true)
        set(value) = sp.edit().putBoolean(KEY_NUMBER_ROW, value).apply()

    var showToolbar: Boolean
        get() = sp.getBoolean(KEY_SHOW_TOOLBAR, true)
        set(value) = sp.edit().putBoolean(KEY_SHOW_TOOLBAR, value).apply()

    var enableArabic: Boolean
        get() = sp.getBoolean(KEY_ENABLE_ARABIC, true)
        set(value) = sp.edit().putBoolean(KEY_ENABLE_ARABIC, value).apply()

    var enableEnglish: Boolean
        get() = sp.getBoolean(KEY_ENABLE_ENGLISH, true)
        set(value) = sp.edit().putBoolean(KEY_ENABLE_ENGLISH, value).apply()

    var clipboardHistoryEnabled: Boolean
        get() = sp.getBoolean(KEY_CLIPBOARD_HISTORY, true)
        set(value) = sp.edit().putBoolean(KEY_CLIPBOARD_HISTORY, value).apply()

    /** 0 = compact, 1 = normal (default), 2 = tall */
    var keyboardSize: Int
        get() = sp.getInt(KEY_SIZE, 1).coerceIn(0, 2)
        set(value) = sp.edit().putInt(KEY_SIZE, value.coerceIn(0, 2)).apply()

    var lastLanguage: String
        get() = sp.getString(KEY_LAST_LANG, LANG_KURDISH) ?: LANG_KURDISH
        set(value) = sp.edit().putString(KEY_LAST_LANG, value).apply()

    companion object {
        const val LANG_KURDISH = "ckb"
        const val LANG_ARABIC = "ar"
        const val LANG_ENGLISH = "en"

        private const val KEY_HAPTIC = "haptic_enabled"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_POPUP = "popup_enabled"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_NUMBER_ROW = "show_number_row"
        private const val KEY_SHOW_TOOLBAR = "show_toolbar"
        private const val KEY_ENABLE_ARABIC = "enable_arabic"
        private const val KEY_ENABLE_ENGLISH = "enable_english"
        private const val KEY_CLIPBOARD_HISTORY = "clipboard_history_enabled"
        private const val KEY_SIZE = "keyboard_size"
        private const val KEY_LAST_LANG = "last_language"
    }
}
