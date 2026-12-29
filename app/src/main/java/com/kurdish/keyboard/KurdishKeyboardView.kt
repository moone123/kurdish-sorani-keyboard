package com.kurdish.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import kotlin.math.abs
import kotlin.math.roundToInt

class KurdishKeyboardView(
    context: Context,
    private val prefs: Prefs,
    private val clipboardStore: ClipboardStore,
    private val listener: KeyboardListener
) : LinearLayout(context) {

    interface KeyboardListener {
        fun onCommitText(text: String)
        fun onBackspace()
        fun onEnter()
        fun onMoveCursor(delta: Int)
        fun onOpenSettings()
        fun onShowImePicker()
        fun onVoiceInput()
        fun onRefreshClipboard()
        fun onHaptic()
        fun onSound()
    }

    private val handler = Handler(Looper.getMainLooper())
    private var mode: KeyboardMode = resolveInitialMode()
    private var baseLanguageMode: KeyboardMode = mode
    private var shiftState: Int = 0 // 0=off, 1=single, 2=caps lock
    private var lastShiftTapTime: Long = 0L
    private var imeAction: Int = EditorInfo.IME_ACTION_NONE
    private var emojiCategoryIndex: Int = 0

    private var previewPopup: PopupWindow? = null
    private var previewTextView: TextView? = null
    private var altPopup: PopupWindow? = null
    private var altOptionViews: List<TextView> = emptyList()
    private var altOptionValues: List<String> = emptyList()
    private var selectedAltIndex: Int = -1

    private var backspaceRunnable: Runnable? = null
    private var longPressRunnable: Runnable? = null
    private var bottomInsetPx: Int = 0

    private val density = context.resources.displayMetrics.density

    init {
        orientation = VERTICAL
        layoutDirection = LAYOUT_DIRECTION_LTR
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        rebuild()
    }

    private fun resolveInitialMode(): KeyboardMode {
        return when (prefs.lastLanguage) {
            Prefs.LANG_ARABIC -> if (prefs.enableArabic) KeyboardMode.ARABIC else KeyboardMode.KURDISH
            Prefs.LANG_ENGLISH -> if (prefs.enableEnglish) KeyboardMode.ENGLISH else KeyboardMode.KURDISH
            else -> KeyboardMode.KURDISH
        }
    }

    fun setBottomInset(insetPx: Int) {
        if (bottomInsetPx != insetPx) {
            bottomInsetPx = insetPx
            applyContainerPadding()
        }
    }

    fun setImeAction(action: Int) {
        imeAction = action
        if (mode != KeyboardMode.EMOJI && mode != KeyboardMode.CLIPBOARD) {
            rebuild()
        }
    }

    fun refreshFromPrefs() {
        if (!prefs.enableArabic && baseLanguageMode == KeyboardMode.ARABIC) {
            baseLanguageMode = KeyboardMode.KURDISH
            if (mode == KeyboardMode.ARABIC) mode = KeyboardMode.KURDISH
        }
        if (!prefs.enableEnglish && baseLanguageMode == KeyboardMode.ENGLISH) {
            baseLanguageMode = KeyboardMode.KURDISH
            if (mode == KeyboardMode.ENGLISH) mode = KeyboardMode.KURDISH
        }
        rebuild()
    }

    fun notifyClipboardUpdated() {
        if (mode == KeyboardMode.CLIPBOARD || prefs.showToolbar) {
            rebuild()
        }
    }

    fun syncLanguageFromSubtype(locale: String?) {
        if (locale == null) return
        when {
            locale.startsWith("ar") && prefs.enableArabic -> {
                baseLanguageMode = KeyboardMode.ARABIC
                mode = KeyboardMode.ARABIC
                prefs.lastLanguage = Prefs.LANG_ARABIC
            }
            locale.startsWith("en") && prefs.enableEnglish -> {
                baseLanguageMode = KeyboardMode.ENGLISH
                mode = KeyboardMode.ENGLISH
                prefs.lastLanguage = Prefs.LANG_ENGLISH
            }
            locale.startsWith("ckb") || locale.startsWith("ku") -> {
                baseLanguageMode = KeyboardMode.KURDISH
                mode = KeyboardMode.KURDISH
                prefs.lastLanguage = Prefs.LANG_KURDISH
            }
        }
        rebuild()
    }

    fun resetToAlphaIfNeeded() {
        if (mode == KeyboardMode.EMOJI || mode == KeyboardMode.CLIPBOARD) {
            mode = baseLanguageMode
            rebuild()
        }
    }

    private fun dp(value: Float): Int = (value * density).roundToInt()

    private fun isDark() = prefs.darkTheme

    private fun bgColor() = ContextCompat.getColor(
        context,
        if (isDark()) R.color.kb_dark_bg else R.color.kb_light_bg
    )

    private fun keyColor() = ContextCompat.getColor(
        context,
        if (isDark()) R.color.kb_dark_key else R.color.kb_light_key
    )

    private fun keyPressedColor() = ContextCompat.getColor(
        context,
        if (isDark()) R.color.kb_dark_key_pressed else R.color.kb_light_key_pressed
    )

    private fun actionColor() = ContextCompat.getColor(
        context,
        if (isDark()) R.color.kb_dark_action else R.color.kb_light_action
    )

    private fun actionPressedColor() = ContextCompat.getColor(
        context,
        if (isDark()) R.color.kb_dark_action_pressed else R.color.kb_light_action_pressed
    )

    private fun textColor() = ContextCompat.getColor(
        context,
        if (isDark()) R.color.kb_dark_text else R.color.kb_light_text
    )

    private fun actionTextColor() = ContextCompat.getColor(
        context,
        if (isDark()) R.color.kb_dark_action_text else R.color.kb_light_action_text
    )

    private fun shadowColor() = ContextCompat.getColor(
        context,
        if (isDark()) R.color.kb_dark_shadow else R.color.kb_light_shadow
    )

    private fun primaryAccent() = ContextCompat.getColor(context, R.color.brand_primary)

    private fun hintColor(): Int {
        val base = actionTextColor()
        return Color.argb(195, Color.red(base), Color.green(base), Color.blue(base))
    }

    private fun mutedTextColor(): Int {
        val base = textColor()
        return Color.argb(150, Color.red(base), Color.green(base), Color.blue(base))
    }

    private fun applyContainerPadding() {
        setPadding(dp(4f), dp(4f), dp(4f), dp(6f) + bottomInsetPx)
    }

    private fun createKeyBackground(style: KeyStyle): Drawable? {
        if (style == KeyStyle.SUBTLE) {
            val pressed = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(9f).toFloat()
                setColor(keyPressedColor())
            }
            return StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_pressed), pressed)
                addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
            }
        }

        val normalFill = if (style == KeyStyle.ACTION) actionColor() else keyColor()
        val pressedFill = if (style == KeyStyle.ACTION) actionPressedColor() else keyPressedColor()
        val radius = dp(9f).toFloat()

        fun layered(fill: Int, withShadow: Boolean): Drawable {
            val top = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                setColor(fill)
            }
            if (!withShadow) return top
            val shadow = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                setColor(shadowColor())
            }
            return LayerDrawable(arrayOf(shadow, top)).apply {
                setLayerInset(0, 0, dp(1.5f), 0, 0)
                setLayerInset(1, 0, 0, 0, dp(1.2f))
            }
        }

        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), layered(pressedFill, false))
            addState(intArrayOf(), layered(normalFill, true))
        }
    }

    private fun createToolbarItemBg(active: Boolean): Drawable {
        val normal = if (active) {
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10f).toFloat()
                setColor(actionColor())
            }
        } else {
            ColorDrawable(Color.TRANSPARENT)
        }
        val pressed = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(10f).toFloat()
            setColor(keyPressedColor())
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressed)
            addState(intArrayOf(), normal)
        }
    }

    private fun tintedIcon(resId: Int, color: Int): Drawable? {
        val raw = ContextCompat.getDrawable(context, resId) ?: return null
        val wrapped = DrawableCompat.wrap(raw.mutate())
        DrawableCompat.setTint(wrapped, color)
        return wrapped
    }

    private fun keyHeightPx(isNumberRow: Boolean): Int {
        return when (prefs.keyboardSize) {
            0 -> if (isNumberRow) dp(36f) else dp(44f)
            2 -> if (isNumberRow) dp(45f) else dp(55f)
            else -> if (isNumberRow) dp(41f) else dp(50f)
        }
    }

    private fun enterIconRes(): Int {
        return when (imeAction) {
            EditorInfo.IME_ACTION_SEARCH -> R.drawable.ic_search
            EditorInfo.IME_ACTION_SEND -> R.drawable.ic_send
            EditorInfo.IME_ACTION_DONE -> R.drawable.ic_done
            EditorInfo.IME_ACTION_NEXT, EditorInfo.IME_ACTION_GO -> R.drawable.ic_next
            else -> R.drawable.ic_enter
        }
    }

    private fun rebuild() {
        dismissPopups()
        cancelRepeatAndLongPress()
        removeAllViews()
        setBackgroundColor(bgColor())
        applyContainerPadding()

        if (prefs.showToolbar) {
            addView(buildToolbar())
        }

        when (mode) {
            KeyboardMode.EMOJI -> {
                buildEmojiPanel()
                return
            }
            KeyboardMode.CLIPBOARD -> {
                buildClipboardPanel()
                return
            }
            else -> Unit
        }

        val rows = when (mode) {
            KeyboardMode.KURDISH -> KeyboardLayouts.kurdishRows(prefs.showNumberRow)
            KeyboardMode.ARABIC -> KeyboardLayouts.arabicRows(prefs.showNumberRow)
            KeyboardMode.ENGLISH -> KeyboardLayouts.englishRows(prefs.showNumberRow, shiftState)
            KeyboardMode.SYMBOLS_1 -> KeyboardLayouts.symbols1Rows(baseLanguageMode)
            KeyboardMode.SYMBOLS_2 -> KeyboardLayouts.symbols2Rows(baseLanguageMode)
            KeyboardMode.EMOJI, KeyboardMode.CLIPBOARD -> emptyList()
        }

        rows.forEachIndexed { rowIndex, row ->
            val isWideRow = row.size >= 11
            val rowLayout = LinearLayout(context).apply {
                orientation = HORIZONTAL
                layoutDirection = LAYOUT_DIRECTION_LTR
                val rowHeight = keyHeightPx(row.firstOrNull()?.isNumberRow == true)
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, rowHeight).apply {
                    topMargin = if (rowIndex == 0 && !prefs.showToolbar) 0 else dp(5f)
                }
                weightSum = row.sumOf { it.weight.toDouble() }.toFloat()
            }

            row.forEach { spec ->
                val keyView = buildKeyView(spec, isWideRow)
                rowLayout.addView(keyView)
            }
            addView(rowLayout)
        }
    }

    // Sleek toolbar matching the marked screenshot position:
    // [Settings]  [Cursor <->]  [Theme]  [Clipboard (marked spot)]  [Emoji]   [Language Pill]
    @SuppressLint("ClickableViewAccessibility")
    private fun buildToolbar(): View {
        val bar = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(38f)).apply {
                bottomMargin = dp(2f)
            }
            setPadding(dp(2f), 0, dp(2f), 0)
        }

        fun iconBtn(iconRes: Int, active: Boolean = false, badgeCount: Int = 0, onClick: () -> Unit): View {
            val frame = FrameLayout(context).apply {
                layoutParams = LayoutParams(0, dp(34f), 1f).apply {
                    marginStart = dp(2f)
                    marginEnd = dp(2f)
                }
                background = createToolbarItemBg(active)
                isClickable = true
                setOnClickListener {
                    listener.onHaptic()
                    onClick()
                }
            }
            val iv = ImageView(context).apply {
                val color = if (active) primaryAccent() else actionTextColor()
                setImageDrawable(tintedIcon(iconRes, color))
                layoutParams = FrameLayout.LayoutParams(dp(21f), dp(21f), Gravity.CENTER)
            }
            frame.addView(iv)

            if (badgeCount > 0) {
                val badgeText = if (badgeCount > 9) "9+" else badgeCount.toString()
                val badge = TextView(context).apply {
                    text = badgeText
                    setTextColor(Color.WHITE)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
                    typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    minWidth = dp(15f)
                    setPadding(dp(3f), 0, dp(3f), 0)
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(8f).toFloat()
                        setColor(primaryAccent())
                    }
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        dp(15f),
                        Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    ).apply {
                        topMargin = dp(2f)
                        marginStart = dp(10f)
                    }
                }
                frame.addView(badge)
            }
            return frame
        }

        // 1. Settings
        bar.addView(iconBtn(R.drawable.ic_settings) { listener.onOpenSettings() })

        // 2. Cursor drag handle
        val cursorBtn = FrameLayout(context).apply {
            layoutParams = LayoutParams(0, dp(34f), 1f).apply {
                marginStart = dp(2f)
                marginEnd = dp(2f)
            }
            background = createToolbarItemBg(false)
            isClickable = true
            addView(
                ImageView(context).apply {
                    setImageDrawable(tintedIcon(R.drawable.ic_cursor_arrows, actionTextColor()))
                    layoutParams = FrameLayout.LayoutParams(dp(21f), dp(21f), Gravity.CENTER)
                }
            )
            var lastX = 0f
            val stepPx = dp(14f).toFloat()
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.isPressed = true
                        lastX = event.rawX
                        listener.onHaptic()
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - lastX
                        if (abs(dx) >= stepPx) {
                            val steps = (dx / stepPx).toInt()
                            if (steps != 0) {
                                listener.onMoveCursor(steps)
                                lastX += steps * stepPx
                            }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.isPressed = false
                        true
                    }
                    else -> false
                }
            }
        }
        bar.addView(cursorBtn)

        // 3. Theme toggle (palette)
        bar.addView(iconBtn(R.drawable.ic_palette) {
            prefs.darkTheme = !prefs.darkTheme
            rebuild()
        })

        // 4. Clipboard history (marked spot in the user's screenshot!)
        val clipCount = if (prefs.clipboardHistoryEnabled) clipboardStore.getItems().size else 0
        bar.addView(
            iconBtn(
                iconRes = R.drawable.ic_clipboard,
                active = mode == KeyboardMode.CLIPBOARD,
                badgeCount = clipCount
            ) {
                listener.onRefreshClipboard()
                mode = if (mode == KeyboardMode.CLIPBOARD) baseLanguageMode else KeyboardMode.CLIPBOARD
                rebuild()
            }
        )

        // 5. Emoji panel
        bar.addView(
            iconBtn(
                iconRes = R.drawable.ic_emoji,
                active = mode == KeyboardMode.EMOJI
            ) {
                mode = if (mode == KeyboardMode.EMOJI) baseLanguageMode else KeyboardMode.EMOJI
                rebuild()
            }
        )

        // 6. Quick Language pill
        val langPill = TextView(context).apply {
            text = when (baseLanguageMode) {
                KeyboardMode.ARABIC -> "عربي"
                KeyboardMode.ENGLISH -> "EN"
                else -> "کوردی"
            }
            setTextColor(actionTextColor())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            includeFontPadding = false
            background = createToolbarItemBg(false)
            layoutParams = LayoutParams(0, dp(32f), 1.35f).apply {
                marginStart = dp(2f)
                marginEnd = dp(2f)
            }
            setOnClickListener {
                listener.onHaptic()
                toggleLanguage()
            }
        }
        bar.addView(langPill)

        return bar
    }

    private fun buildKeyView(spec: KeySpec, isWideRow: Boolean): View {
        val horizontalMargin = if (isWideRow) dp(1.5f) else dp(2.2f)
        val container = FrameLayout(context).apply {
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, spec.weight).apply {
                marginStart = horizontalMargin
                marginEnd = horizontalMargin
            }
            if (spec.action != KeyAction.NOOP) {
                background = createKeyBackground(spec.style)
                isClickable = true
                isFocusable = false
            }
        }

        if (spec.action == KeyAction.NOOP) {
            return container
        }

        val contentColor = if (spec.style == KeyStyle.ACTION || spec.style == KeyStyle.SUBTLE) {
            actionTextColor()
        } else {
            textColor()
        }

        if (spec.topLeftIconRes != 0) {
            val tinyGlobe = ImageView(context).apply {
                setImageDrawable(tintedIcon(spec.topLeftIconRes, hintColor()))
                layoutParams = FrameLayout.LayoutParams(dp(12f), dp(12f)).apply {
                    gravity = Gravity.TOP or Gravity.START
                    topMargin = dp(5f)
                    marginStart = dp(7f)
                }
            }
            container.addView(tinyGlobe)
        }

        val hasTopHint = spec.topHintIconRes != 0 || spec.topHintText.isNotEmpty()
        if (spec.topHintIconRes != 0) {
            val hintIcon = ImageView(context).apply {
                setImageDrawable(tintedIcon(spec.topHintIconRes, hintColor()))
                layoutParams = FrameLayout.LayoutParams(dp(13.5f), dp(13.5f)).apply {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    topMargin = dp(5f)
                }
            }
            container.addView(hintIcon)
        } else if (spec.topHintText.isNotEmpty()) {
            val hintTv = TextView(context).apply {
                text = spec.topHintText
                setTextColor(hintColor())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                includeFontPadding = false
                gravity = Gravity.CENTER
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    topMargin = dp(5f)
                }
            }
            container.addView(hintTv)
        }

        val resolvedIcon = if (spec.action == KeyAction.ENTER) enterIconRes() else spec.iconRes
        if (resolvedIcon != 0) {
            val iconSize = when (spec.action) {
                KeyAction.BACKSPACE -> dp(25f)
                KeyAction.ENTER -> dp(22f)
                KeyAction.SWITCH_LANG -> dp(24f)
                else -> dp(22f)
            }
            val iconView = ImageView(context).apply {
                setImageDrawable(tintedIcon(resolvedIcon, contentColor))
                layoutParams = FrameLayout.LayoutParams(iconSize, iconSize).apply {
                    gravity = if (hasTopHint) {
                        Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    } else {
                        Gravity.CENTER
                    }
                    if (hasTopHint) bottomMargin = dp(5.5f)
                }
            }
            container.addView(iconView)
        } else if (spec.label.isNotEmpty()) {
            val isScriptLetter = (mode == KeyboardMode.KURDISH || mode == KeyboardMode.ARABIC) &&
                !spec.isNumberRow && spec.action == KeyAction.CHAR
            val textView = TextView(context).apply {
                text = spec.label
                setTextColor(contentColor)
                includeFontPadding = false
                gravity = Gravity.CENTER
                val sizeSp = when {
                    spec.isNumberRow -> 22f
                    spec.action == KeyAction.SPACE -> 17f
                    spec.action == KeyAction.SWITCH_SYMBOLS_1 ||
                        spec.action == KeyAction.SWITCH_SYMBOLS_2 ||
                        spec.action == KeyAction.SWITCH_ALPHA -> 15.5f
                    spec.label == "." || spec.label == "," -> 22f
                    spec.label == "لا" -> 20f
                    spec.label.length == 1 && isScriptLetter && isWideRow -> 21.5f
                    spec.label.length == 1 && isScriptLetter -> 24f
                    spec.label.length == 1 -> 21f
                    else -> 16f
                }
                setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
                typeface = if (spec.isNumberRow) {
                    Typeface.create("sans-serif-medium", Typeface.NORMAL)
                } else {
                    Typeface.create("sans-serif", Typeface.NORMAL)
                }
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = if (hasTopHint) {
                        Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    } else {
                        Gravity.CENTER
                    }
                    if (hasTopHint) {
                        bottomMargin = if (spec.label == "." || spec.label == ",") dp(7f) else dp(6f)
                    } else if (isScriptLetter && spec.label.length == 1) {
                        bottomMargin = dp(1f)
                    }
                }
            }
            container.addView(textView)
        }

        attachTouchHandler(container, spec)
        return container
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachTouchHandler(view: View, spec: KeySpec) {
        var downX = 0f
        var lastCursorX = 0f
        var movedCursor = false
        var longPressTriggered = false
        val cursorStepPx = dp(14f).toFloat()

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    downX = event.rawX
                    lastCursorX = event.rawX
                    movedCursor = false
                    longPressTriggered = false
                    selectedAltIndex = -1

                    listener.onHaptic()
                    listener.onSound()

                    when (spec.action) {
                        KeyAction.BACKSPACE -> {
                            listener.onBackspace()
                            startBackspaceRepeat()
                        }
                        KeyAction.SPACE -> {
                            scheduleLongPress(500L) {
                                if (!movedCursor) {
                                    longPressTriggered = true
                                    listener.onShowImePicker()
                                }
                            }
                        }
                        KeyAction.SWITCH_SYMBOLS_1 -> {
                            scheduleLongPress(420L) {
                                longPressTriggered = true
                                listener.onOpenSettings()
                            }
                        }
                        KeyAction.SWITCH_LANG -> {
                            scheduleLongPress(420L) {
                                longPressTriggered = true
                                listener.onShowImePicker()
                            }
                        }
                        KeyAction.ENTER -> {
                            scheduleLongPress(400L) {
                                longPressTriggered = true
                                mode = KeyboardMode.EMOJI
                                rebuild()
                            }
                        }
                        KeyAction.COMMA_OR_MIC -> {
                            scheduleLongPress(420L) {
                                longPressTriggered = true
                                listener.onVoiceInput()
                            }
                        }
                        KeyAction.PERIOD_OR_QUESTION -> {
                            showPreview(v, spec.label)
                            scheduleLongPress(360L) {
                                longPressTriggered = true
                                dismissPreview()
                                if (spec.alternates.isNotEmpty()) {
                                    showAlternatesPopup(v, spec.alternates)
                                }
                            }
                        }
                        KeyAction.CHAR -> {
                            if (spec.label.isNotEmpty()) {
                                showPreview(v, spec.label)
                            }
                            if (spec.alternates.isNotEmpty()) {
                                scheduleLongPress(360L) {
                                    longPressTriggered = true
                                    dismissPreview()
                                    showAlternatesPopup(v, spec.alternates)
                                }
                            }
                        }
                        else -> Unit
                    }
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    if (spec.action == KeyAction.SPACE && !longPressTriggered) {
                        val dx = event.rawX - lastCursorX
                        if (abs(event.rawX - downX) > cursorStepPx) {
                            movedCursor = true
                            cancelScheduledLongPress()
                        }
                        if (movedCursor && abs(dx) >= cursorStepPx) {
                            val steps = (dx / cursorStepPx).toInt()
                            if (steps != 0) {
                                listener.onMoveCursor(steps)
                                lastCursorX += steps * cursorStepPx
                            }
                        }
                    } else if (altPopup?.isShowing == true) {
                        updateAlternateSelection(event.rawX)
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    cancelRepeatAndLongPress()
                    dismissPreview()

                    if (altPopup?.isShowing == true) {
                        val chosen = if (selectedAltIndex in altOptionValues.indices) {
                            altOptionValues[selectedAltIndex]
                        } else {
                            altOptionValues.firstOrNull()
                        }
                        dismissAlternates()
                        if (chosen != null) {
                            commitCharacterAndUpdateShift(chosen)
                        }
                        return@setOnTouchListener true
                    }

                    if (!longPressTriggered) {
                        when (spec.action) {
                            KeyAction.CHAR -> commitCharacterAndUpdateShift(spec.output)
                            KeyAction.COMMA_OR_MIC -> listener.onCommitText(spec.output)
                            KeyAction.PERIOD_OR_QUESTION -> listener.onCommitText(spec.output)
                            KeyAction.SPACE -> if (!movedCursor) listener.onCommitText(" ")
                            KeyAction.ENTER -> listener.onEnter()
                            KeyAction.SWITCH_SYMBOLS_1 -> {
                                mode = KeyboardMode.SYMBOLS_1
                                rebuild()
                            }
                            KeyAction.SWITCH_SYMBOLS_2 -> {
                                mode = KeyboardMode.SYMBOLS_2
                                rebuild()
                            }
                            KeyAction.SWITCH_ALPHA -> {
                                mode = baseLanguageMode
                                rebuild()
                            }
                            KeyAction.SWITCH_LANG -> toggleLanguage()
                            KeyAction.SHIFT -> handleShiftTap()
                            KeyAction.SETTINGS -> listener.onOpenSettings()
                            KeyAction.EMOJI_PANEL -> {
                                mode = KeyboardMode.EMOJI
                                rebuild()
                            }
                            KeyAction.CLIPBOARD_PANEL -> {
                                listener.onRefreshClipboard()
                                mode = KeyboardMode.CLIPBOARD
                                rebuild()
                            }
                            KeyAction.VOICE -> listener.onVoiceInput()
                            KeyAction.BACKSPACE, KeyAction.NOOP -> Unit
                        }
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    cancelRepeatAndLongPress()
                    dismissPopups()
                    true
                }

                else -> false
            }
        }
    }

    private fun commitCharacterAndUpdateShift(text: String) {
        listener.onCommitText(text)
        if (mode == KeyboardMode.ENGLISH && shiftState == 1) {
            shiftState = 0
            rebuild()
        }
    }

    private fun enabledLanguages(): List<KeyboardMode> {
        val list = mutableListOf(KeyboardMode.KURDISH)
        if (prefs.enableArabic) list.add(KeyboardMode.ARABIC)
        if (prefs.enableEnglish) list.add(KeyboardMode.ENGLISH)
        return list
    }

    private fun toggleLanguage() {
        val langs = enabledLanguages()
        if (langs.size <= 1) {
            listener.onShowImePicker()
            return
        }
        val currentIdx = langs.indexOf(baseLanguageMode).let { if (it < 0) 0 else it }
        val next = langs[(currentIdx + 1) % langs.size]
        baseLanguageMode = next
        prefs.lastLanguage = when (next) {
            KeyboardMode.ARABIC -> Prefs.LANG_ARABIC
            KeyboardMode.ENGLISH -> Prefs.LANG_ENGLISH
            else -> Prefs.LANG_KURDISH
        }
        mode = next
        shiftState = 0
        rebuild()
    }

    private fun handleShiftTap() {
        val now = System.currentTimeMillis()
        shiftState = when {
            shiftState == 2 -> 0
            shiftState == 1 && (now - lastShiftTapTime) < 350L -> 2
            shiftState == 1 -> 0
            else -> 1
        }
        lastShiftTapTime = now
        rebuild()
    }

    private fun startBackspaceRepeat() {
        cancelBackspaceRepeat()
        val runnable = object : Runnable {
            private var count = 0
            override fun run() {
                listener.onBackspace()
                count++
                val delay = if (count > 8) 38L else 58L
                handler.postDelayed(this, delay)
            }
        }
        backspaceRunnable = runnable
        handler.postDelayed(runnable, 420L)
    }

    private fun cancelBackspaceRepeat() {
        backspaceRunnable?.let { handler.removeCallbacks(it) }
        backspaceRunnable = null
    }

    private fun scheduleLongPress(delayMs: Long, action: () -> Unit) {
        cancelScheduledLongPress()
        val runnable = Runnable { action() }
        longPressRunnable = runnable
        handler.postDelayed(runnable, delayMs)
    }

    private fun cancelScheduledLongPress() {
        longPressRunnable?.let { handler.removeCallbacks(it) }
        longPressRunnable = null
    }

    private fun cancelRepeatAndLongPress() {
        cancelBackspaceRepeat()
        cancelScheduledLongPress()
    }

    private fun showPreview(anchor: View, text: String) {
        if (!prefs.popupEnabled) return
        val tv = previewTextView ?: TextView(context).apply {
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            previewTextView = this
        }
        tv.text = text
        tv.setTextColor(textColor())
        tv.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(10f).toFloat()
            setColor(keyColor())
            setStroke(dp(1f), shadowColor())
        }

        val width = maxOf(anchor.width + dp(12f), dp(48f))
        val height = dp(56f)
        val popup = previewPopup ?: PopupWindow(tv, width, height, false).apply {
            isTouchable = false
            isClippingEnabled = false
            elevation = dp(6f).toFloat()
            previewPopup = this
        }
        popup.width = width
        popup.height = height

        val loc = IntArray(2)
        anchor.getLocationInWindow(loc)
        val x = loc[0] + (anchor.width - width) / 2
        val y = loc[1] - height - dp(6f)
        if (popup.isShowing) {
            popup.update(x, y, width, height)
        } else {
            popup.showAtLocation(anchor, Gravity.NO_GRAVITY, x, y)
        }
    }

    private fun dismissPreview() {
        try {
            previewPopup?.dismiss()
        } catch (_: IllegalArgumentException) {
        }
    }

    private fun showAlternatesPopup(anchor: View, options: List<String>) {
        dismissAlternates()
        altOptionValues = options

        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER
            setPadding(dp(4f), dp(4f), dp(4f), dp(4f))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12f).toFloat()
                setColor(keyColor())
                setStroke(dp(1f), shadowColor())
            }
        }

        val itemWidth = dp(42f)
        val itemHeight = dp(46f)
        val views = options.mapIndexed { idx, value ->
            TextView(context).apply {
                text = value
                gravity = Gravity.CENTER
                includeFontPadding = false
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
                setTextColor(textColor())
                layoutParams = LayoutParams(itemWidth, itemHeight).apply {
                    marginStart = dp(1f)
                    marginEnd = dp(1f)
                }
                background = optionBackground(idx == 0)
            }.also { row.addView(it) }
        }
        altOptionViews = views
        selectedAltIndex = 0

        val totalWidth = options.size * (itemWidth + dp(2f)) + dp(8f)
        val totalHeight = itemHeight + dp(8f)

        val popup = PopupWindow(row, totalWidth, totalHeight, false).apply {
            isTouchable = false
            isClippingEnabled = true
            elevation = dp(8f).toFloat()
        }
        altPopup = popup

        val loc = IntArray(2)
        anchor.getLocationInWindow(loc)
        val screenWidth = context.resources.displayMetrics.widthPixels
        var x = loc[0] + (anchor.width - totalWidth) / 2
        x = x.coerceIn(dp(6f), maxOf(dp(6f), screenWidth - totalWidth - dp(6f)))
        val y = loc[1] - totalHeight - dp(6f)
        popup.showAtLocation(anchor, Gravity.NO_GRAVITY, x, y)
    }

    private fun optionBackground(selected: Boolean): Drawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(8f).toFloat()
            setColor(if (selected) actionColor() else Color.TRANSPARENT)
        }
    }

    private fun updateAlternateSelection(rawX: Float) {
        if (altOptionViews.isEmpty()) return
        val firstLoc = IntArray(2)
        altOptionViews.first().getLocationOnScreen(firstLoc)
        val relativeX = rawX - firstLoc[0]
        val step = altOptionViews.first().width + dp(2f)
        val index = if (step > 0) (relativeX / step).toInt().coerceIn(0, altOptionViews.lastIndex) else 0
        if (index != selectedAltIndex) {
            selectedAltIndex = index
            altOptionViews.forEachIndexed { idx, tv ->
                tv.background = optionBackground(idx == selectedAltIndex)
            }
            listener.onHaptic()
        }
    }

    private fun dismissAlternates() {
        try {
            altPopup?.dismiss()
        } catch (_: IllegalArgumentException) {
        }
        altPopup = null
        altOptionViews = emptyList()
        altOptionValues = emptyList()
        selectedAltIndex = -1
    }

    private fun dismissPopups() {
        dismissPreview()
        dismissAlternates()
    }

    private fun panelHeightPx(): Int {
        return keyHeightPx(false) * 4 + keyHeightPx(true) + dp(20f)
    }

    private fun buildClipboardPanel() {
        val items = if (prefs.clipboardHistoryEnabled) clipboardStore.getItems() else emptyList()
        val panel = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, panelHeightPx()).apply {
                topMargin = dp(4f)
            }
        }

        // Header bar
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(40f))
        }

        val backBtn = TextView(context).apply {
            text = KeyboardLayouts.alphaLabelFor(baseLanguageMode)
            setTextColor(actionTextColor())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            background = createKeyBackground(KeyStyle.ACTION)
            layoutParams = LayoutParams(dp(64f), dp(34f)).apply {
                marginStart = dp(2f)
                marginEnd = dp(6f)
            }
            setOnClickListener {
                listener.onHaptic()
                mode = baseLanguageMode
                rebuild()
            }
        }
        header.addView(backBtn)

        val title = TextView(context).apply {
            text = if (items.isEmpty()) "کلیپبۆرد" else "کلیپبۆرد (${items.size})"
            setTextColor(textColor())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }
        header.addView(title)

        val clearBtn = FrameLayout(context).apply {
            background = createKeyBackground(KeyStyle.ACTION)
            layoutParams = LayoutParams(dp(44f), dp(34f)).apply {
                marginStart = dp(6f)
                marginEnd = dp(2f)
            }
            addView(
                ImageView(context).apply {
                    setImageDrawable(tintedIcon(R.drawable.ic_delete, actionTextColor()))
                    layoutParams = FrameLayout.LayoutParams(dp(19f), dp(19f), Gravity.CENTER)
                }
            )
            alpha = if (items.any { !it.pinned }) 1f else 0.45f
            setOnClickListener {
                if (items.any { !it.pinned }) {
                    listener.onHaptic()
                    clipboardStore.clearUnpinned()
                    rebuild()
                }
            }
        }
        header.addView(clearBtn)
        panel.addView(header)

        if (!prefs.clipboardHistoryEnabled) {
            val disabledTv = TextView(context).apply {
                text = "پاشەکەوتکردنی کۆپی لە ڕێکخستنەکاندا ناچالاک کراوە."
                setTextColor(mutedTextColor())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = Gravity.CENTER
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
            }
            panel.addView(disabledTv)
            addView(panel)
            return
        }

        if (items.isEmpty()) {
            val emptyTv = TextView(context).apply {
                text = "هیچ دەقێک پاشەکەوت نەکراوە.\nهەر شتێک کۆپی بکەیت بە خۆکاری لێرە پاشەکەوت دەبێت."
                setTextColor(mutedTextColor())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setLineSpacing(0f, 1.25f)
                gravity = Gravity.CENTER
                setPadding(dp(20f), dp(16f), dp(20f), dp(16f))
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
            }
            panel.addView(emptyTv)
            addView(panel)
            return
        }

        val scroll = ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
                topMargin = dp(6f)
            }
            isVerticalScrollBarEnabled = true
        }

        val listLayout = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setPadding(dp(2f), 0, dp(2f), dp(4f))
        }

        items.forEach { item ->
            val card = LinearLayout(context).apply {
                orientation = HORIZONTAL
                layoutDirection = LAYOUT_DIRECTION_LTR
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10f), dp(8f), dp(6f), dp(8f))
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(5f)
                }
                background = StateListDrawable().apply {
                    addState(
                        intArrayOf(android.R.attr.state_pressed),
                        GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = dp(10f).toFloat()
                            setColor(keyPressedColor())
                        }
                    )
                    addState(
                        intArrayOf(),
                        GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = dp(10f).toFloat()
                            setColor(keyColor())
                            if (item.pinned) {
                                setStroke(dp(1.2f), primaryAccent())
                            } else {
                                setStroke(dp(0.8f), shadowColor())
                            }
                        }
                    )
                }
                isClickable = true
                setOnClickListener {
                    listener.onHaptic()
                    listener.onCommitText(item.text)
                    mode = baseLanguageMode
                    rebuild()
                }
            }

            // Delete single button (left)
            val deleteBtn = FrameLayout(context).apply {
                layoutParams = LayoutParams(dp(34f), dp(34f))
                addView(
                    ImageView(context).apply {
                        setImageDrawable(tintedIcon(R.drawable.ic_delete, mutedTextColor()))
                        layoutParams = FrameLayout.LayoutParams(dp(17f), dp(17f), Gravity.CENTER)
                    }
                )
                setOnClickListener {
                    listener.onHaptic()
                    clipboardStore.remove(item.text)
                    rebuild()
                }
            }
            card.addView(deleteBtn)

            // Pin button
            val pinBtn = FrameLayout(context).apply {
                layoutParams = LayoutParams(dp(34f), dp(34f))
                addView(
                    ImageView(context).apply {
                        val pinColor = if (item.pinned) primaryAccent() else mutedTextColor()
                        setImageDrawable(tintedIcon(R.drawable.ic_pin, pinColor))
                        layoutParams = FrameLayout.LayoutParams(dp(18f), dp(18f), Gravity.CENTER)
                    }
                )
                setOnClickListener {
                    listener.onHaptic()
                    clipboardStore.togglePin(item.text)
                    rebuild()
                }
            }
            card.addView(pinBtn)

            // Clip text
            val tv = TextView(context).apply {
                text = item.text
                setTextColor(textColor())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                textDirection = View.TEXT_DIRECTION_FIRST_STRONG
                gravity = Gravity.CENTER_VERTICAL or Gravity.END
                layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(6f)
                    marginEnd = dp(4f)
                }
            }
            card.addView(tv)

            listLayout.addView(card)
        }

        scroll.addView(listLayout)
        panel.addView(scroll)
        addView(panel)
    }

    private fun buildEmojiPanel() {
        val panel = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, panelHeightPx()).apply {
                topMargin = dp(4f)
            }
        }

        val tabBar = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(42f))
        }

        val backBtn = TextView(context).apply {
            text = KeyboardLayouts.alphaLabelFor(baseLanguageMode)
            setTextColor(actionTextColor())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            background = createKeyBackground(KeyStyle.ACTION)
            layoutParams = LayoutParams(0, dp(34f), 1.4f).apply {
                marginStart = dp(3f)
                marginEnd = dp(3f)
            }
            setOnClickListener {
                listener.onHaptic()
                mode = baseLanguageMode
                rebuild()
            }
        }
        tabBar.addView(backBtn)

        KeyboardLayouts.emojiCategories.forEachIndexed { idx, cat ->
            val tab = TextView(context).apply {
                text = cat.icon
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                gravity = Gravity.CENTER
                layoutParams = LayoutParams(0, dp(34f), 1f).apply {
                    marginStart = dp(2f)
                    marginEnd = dp(2f)
                }
                background = if (idx == emojiCategoryIndex) {
                    GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(8f).toFloat()
                        setColor(actionColor())
                    }
                } else {
                    null
                }
                setOnClickListener {
                    listener.onHaptic()
                    emojiCategoryIndex = idx
                    rebuild()
                }
            }
            tabBar.addView(tab)
        }

        val delBtn = FrameLayout(context).apply {
            background = createKeyBackground(KeyStyle.ACTION)
            layoutParams = LayoutParams(0, dp(34f), 1.2f).apply {
                marginStart = dp(3f)
                marginEnd = dp(3f)
            }
            addView(
                ImageView(context).apply {
                    setImageDrawable(tintedIcon(R.drawable.ic_backspace, actionTextColor()))
                    layoutParams = FrameLayout.LayoutParams(dp(22f), dp(22f), Gravity.CENTER)
                }
            )
            setOnClickListener {
                listener.onHaptic()
                listener.onBackspace()
            }
        }
        tabBar.addView(delBtn)
        panel.addView(tabBar)

        val scroll = ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
                topMargin = dp(4f)
            }
            isVerticalScrollBarEnabled = false
        }

        val grid = GridLayout(context).apply {
            columnCount = 8
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val screenW = context.resources.displayMetrics.widthPixels - dp(12f)
        val cellW = screenW / 8
        val cellH = dp(44f)
        val emojis = KeyboardLayouts.emojiCategories[emojiCategoryIndex].emojis

        emojis.forEach { emoji ->
            val tv = TextView(context).apply {
                text = emoji
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 25f)
                gravity = Gravity.CENTER
                layoutParams = GridLayout.LayoutParams().apply {
                    width = cellW
                    height = cellH
                }
                background = StateListDrawable().apply {
                    addState(
                        intArrayOf(android.R.attr.state_pressed),
                        GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = dp(8f).toFloat()
                            setColor(keyPressedColor())
                        }
                    )
                    addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
                }
                setOnClickListener {
                    listener.onHaptic()
                    listener.onCommitText(emoji)
                }
            }
            grid.addView(tv)
        }

        scroll.addView(grid)
        panel.addView(scroll)
        addView(panel)
    }

    override fun onDetachedFromWindow() {
        cancelRepeatAndLongPress()
        dismissPopups()
        super.onDetachedFromWindow()
    }
}
