package com.kurdish.keyboard

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognizerIntent
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class KurdishInputMethodService : InputMethodService(), KurdishKeyboardView.KeyboardListener {

    private lateinit var prefs: Prefs
    private lateinit var clipboardStore: ClipboardStore
    private var clipboardManager: ClipboardManager? = null
    private var keyboardView: KurdishKeyboardView? = null
    private var currentImeAction: Int = EditorInfo.IME_ACTION_NONE

    private val clipChangedListener = ClipboardManager.OnPrimaryClipChangedListener {
        if (captureCurrentClip()) {
            keyboardView?.notifyClipboardUpdated()
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        clipboardStore = ClipboardStore(this)
        clipboardManager = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager
        try {
            clipboardManager?.addPrimaryClipChangedListener(clipChangedListener)
        } catch (_: Exception) {
        }
        captureCurrentClip()
    }

    override fun onDestroy() {
        try {
            clipboardManager?.removePrimaryClipChangedListener(clipChangedListener)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val view = KurdishKeyboardView(this, prefs, clipboardStore, this)
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val navInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            (v as? KurdishKeyboardView)?.setBottomInset(navInset)
            insets
        }
        keyboardView = view
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        currentImeAction = resolveImeAction(info)
        captureCurrentClip()
        keyboardView?.let { kv ->
            kv.setImeAction(currentImeAction)
            kv.refreshFromPrefs()
            kv.resetToAlphaIfNeeded()
        }
    }

    override fun onCurrentInputMethodSubtypeChanged(newSubtype: InputMethodSubtype?) {
        super.onCurrentInputMethodSubtypeChanged(newSubtype)
        val locale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            newSubtype?.languageTag?.ifEmpty { newSubtype.locale }
        } else {
            @Suppress("DEPRECATION")
            newSubtype?.locale
        }
        keyboardView?.syncLanguageFromSubtype(locale)
    }

    override fun onRefreshClipboard() {
        captureCurrentClip()
    }

    private fun captureCurrentClip(): Boolean {
        if (!prefs.clipboardHistoryEnabled) return false
        val cm = clipboardManager ?: return false
        return try {
            val clip = cm.primaryClip ?: return false
            if (clip.itemCount <= 0) return false

            val desc = clip.description
            if (desc != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val isSensitive = desc.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true
                if (isSensitive) return false
            }

            val text = clip.getItemAt(0)?.coerceToText(this)?.toString() ?: return false
            clipboardStore.addClip(text)
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveImeAction(info: EditorInfo?): Int {
        if (info == null) return EditorInfo.IME_ACTION_NONE
        val action = info.imeOptions and EditorInfo.IME_MASK_ACTION
        val noEnterAction = (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        return if (noEnterAction) EditorInfo.IME_ACTION_NONE else action
    }

    override fun onCommitText(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    override fun onBackspace() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            return
        }
        val before = ic.getTextBeforeCursor(2, 0)
        if (before.isNullOrEmpty()) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
            return
        }
        val deleteLen = if (before.length >= 2 && Character.isSurrogatePair(before[before.length - 2], before[before.length - 1])) {
            2
        } else {
            1
        }
        ic.deleteSurroundingText(deleteLen, 0)
    }

    override fun onEnter() {
        val ic = currentInputConnection ?: return
        when (currentImeAction) {
            EditorInfo.IME_ACTION_SEARCH,
            EditorInfo.IME_ACTION_SEND,
            EditorInfo.IME_ACTION_DONE,
            EditorInfo.IME_ACTION_NEXT,
            EditorInfo.IME_ACTION_GO,
            EditorInfo.IME_ACTION_PREVIOUS -> {
                ic.performEditorAction(currentImeAction)
            }
            else -> {
                ic.commitText("\n", 1)
            }
        }
    }

    override fun onMoveCursor(delta: Int) {
        val ic = currentInputConnection ?: return
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
        if (extracted != null) {
            val newPos = (extracted.selectionStart + delta).coerceIn(0, extracted.text.length)
            ic.setSelection(newPos, newPos)
        } else {
            val keyCode = if (delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
            val count = kotlin.math.abs(delta)
            repeat(count) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            }
        }
    }

    override fun onOpenSettings() {
        val intent = Intent(this, SettingsActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    override fun onShowImePicker() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    override fun onVoiceInput() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ckb-IQ")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(packageManager) != null) {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showInputMethodPicker()
                return
            }
        } catch (_: Exception) {
        }
        Toast.makeText(this, "بۆ نووسین بە دەنگ کیبۆردێکی دەنگی هەڵبژێرە", Toast.LENGTH_SHORT).show()
    }

    override fun onHaptic() {
        if (!prefs.hapticEnabled) return
        val view = keyboardView
        if (view != null) {
            val performed = view.performHapticFeedback(
                HapticFeedbackConstants.KEYBOARD_TAP,
                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
            )
            if (performed) return
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(18L)
                }
            }
        } catch (_: Exception) {
        }
    }

    override fun onSound() {
        if (!prefs.soundEnabled) return
        val am = getSystemService(AUDIO_SERVICE) as? AudioManager
        am?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.5f)
    }
}
