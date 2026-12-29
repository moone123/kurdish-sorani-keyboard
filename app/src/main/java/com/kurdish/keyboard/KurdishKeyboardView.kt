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
        fun onHaptic()
        fun onSound()
    }

    private val handler = Handler(Looper.getMainLooper())
    private var mode: KeyboardMode =
        if (prefs.lastLanguage == Prefs.LANG_ENGLISH && prefs.enableEnglish) KeyboardMode.ENGLISH
        else KeyboardMode.KURDISH
    private var baseLanguageMode: KeyboardMode =
        if (mode == KeyboardMode.ENGLISH) KeyboardMode.ENGLISH else KeyboardMode.KURDISH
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
    private var altPopupAnchorX: Float = 0f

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

    fun setBottomInset(insetPx: Int) {
        if (bottomInsetPx != insetPx) {
            bottomInsetPx = insetPx
            applyContainerPadding()
        }
    }

    fun setImeAction(action: Int) {
        imeAction = action
        if (mode != KeyboardMode.EMOJI) {
            rebuild()
        }
    }

    fun refreshFromPrefs() {
        if (!prefs.enableEnglish && baseLanguageMode == KeyboardMode.ENGLISH) {
            baseLanguageMode = KeyboardMode.KURDISH
            if (mode == KeyboardMode.ENGLISH) mode = KeyboardMode.KURDISH
        }
        rebuild()
    }

    fun syncLanguageFromSubtype(locale: String?) {
        if (locale != null && locale.startsWith("en") && prefs.enableEnglish) {
            baseLanguageMode = KeyboardMode.ENGLISH
            mode = KeyboardMode.ENGLISH
            prefs.lastLanguage = Prefs.LANG_ENGLISH
        } else if (locale != null && (locale.startsWith("ckb") || locale.startsWith("ku"))) {
            baseLanguageMode = KeyboardMode.KURDISH
            mode = KeyboardMode.KURDISH
            prefs.lastLanguage = Prefs.LANG_KURDISH
        }
        rebuild()
    }

    fun resetToAlphaIfNeeded() {
        if (mode == KeyboardMode.EMOJI) {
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

    private fun hintColor(): Int {
        val base = actionTextColor()
        return Color.argb(195, Color.red(base), Color.green(base), Color.blue(base))
    }

    private fun applyContainerPadding() {
        setPadding(dp(4f), dp(7f), dp(4f), dp(6f) + bottomInsetPx)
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

        if (mode == KeyboardMode.EMOJI) {
            buildEmojiPanel()
            return
        }

        val rows = when (mode) {
            KeyboardMode.KURDISH -> KeyboardLayouts.kurdishRows(prefs.showNumberRow)
            KeyboardMode.ENGLISH -> KeyboardLayouts.englishRows(prefs.showNumberRow, shiftState)
            KeyboardMode.SYMBOLS_1 -> KeyboardLayouts.symbols1Rows(baseLanguageMode == KeyboardMode.KURDISH)
            KeyboardMode.SYMBOLS_2 -> KeyboardLayouts.symbols2Rows(baseLanguageMode == KeyboardMode.KURDISH)
            KeyboardMode.EMOJI -> emptyList()
        }

        rows.forEachIndexed { rowIndex, row ->
            val rowLayout = LinearLayout(context).apply {
                orientation = HORIZONTAL
                layoutDirection = LAYOUT_DIRECTION_LTR
                val rowHeight = keyHeightPx(row.firstOrNull()?.isNumberRow == true)
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, rowHeight).apply {
                    topMargin = if (rowIndex == 0) 0 else dp(5.5f)
                }
                weightSum = row.sumOf { it.weight.toDouble() }.toFloat()
            }

            row.forEach { spec ->
                val keyView = buildKeyView(spec)
                rowLayout.addView(keyView)
            }
            addView(rowLayout)
        }
    }

    private fun buildKeyView(spec: KeySpec): View {
        val container = FrameLayout(context).apply {
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, spec.weight).apply {
                marginStart = dp(2.2f)
                marginEnd = dp(2.2f)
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

        // Top-left globe hint on spacebar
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

        // Small top hint icon (settings gear, mic, emoji smiley)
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

        // Main icon or text label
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
                    spec.label.length == 1 && mode == KeyboardMode.KURDISH -> 24f
                    spec.label.length == 1 -> 21f
                    else -> 16f
                }
                setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
                typeface = when {
                    spec.isNumberRow -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    spec.action == KeyAction.SPACE -> Typeface.create("sans-serif", Typeface.NORMAL)
                    else -> Typeface.create("sans-serif", Typeface.NORMAL)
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
                    } else if (mode == KeyboardMode.KURDISH && spec.label.length == 1 && !spec.isNumberRow) {
                        // Optical vertical centering for Arabic/Kurdish ascenders/descenders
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
                                    showAlternatesPopup(v, spec.alternates, event.rawX)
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
                                    showAlternatesPopup(v, spec.alternates, event.rawX)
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

    private fun toggleLanguage() {
        if (!prefs.enableEnglish) {
            listener.onShowImePicker()
            return
        }
        baseLanguageMode = if (baseLanguageMode == KeyboardMode.KURDISH) {
            prefs.lastLanguage = Prefs.LANG_ENGLISH
            KeyboardMode.ENGLISH
        } else {
            prefs.lastLanguage = Prefs.LANG_KURDISH
            KeyboardMode.KURDISH
        }
        mode = baseLanguageMode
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

    private fun showAlternatesPopup(anchor: View, options: List<String>, touchRawX: Float) {
        dismissAlternates()
        altOptionValues = options
        altPopupAnchorX = touchRawX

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

        val itemWidth = dp(44f)
        val itemHeight = dp(46f)
        val views = options.mapIndexed { idx, value ->
            TextView(context).apply {
                text = value
                gravity = Gravity.CENTER
                includeFontPadding = false
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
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

    private fun buildEmojiPanel() {
        val totalHeight = keyHeightPx(false) * 4 + keyHeightPx(true) + dp(22f)
        val panel = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, totalHeight)
        }

        // Category tabs bar
        val tabBar = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutDirection = LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(42f))
        }

        val backBtn = TextView(context).apply {
            text = if (baseLanguageMode == KeyboardMode.KURDISH) "کوردی" else "ABC"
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

        // Scrollable emoji grid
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
