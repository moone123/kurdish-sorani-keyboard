package com.kurdish.keyboard

import android.os.Bundle
import android.widget.RadioGroup
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val prefs = Prefs(this)

        findViewById<MaterialButton>(R.id.btnBack).setOnClickListener { finish() }

        findViewById<SwitchMaterial>(R.id.swToolbar).apply {
            isChecked = prefs.showToolbar
            setOnCheckedChangeListener { _, checked -> prefs.showToolbar = checked }
        }

        findViewById<SwitchMaterial>(R.id.swClipboard).apply {
            isChecked = prefs.clipboardHistoryEnabled
            setOnCheckedChangeListener { _, checked -> prefs.clipboardHistoryEnabled = checked }
        }

        findViewById<SwitchMaterial>(R.id.swArabic).apply {
            isChecked = prefs.enableArabic
            setOnCheckedChangeListener { _, checked -> prefs.enableArabic = checked }
        }

        findViewById<SwitchMaterial>(R.id.swEnglish).apply {
            isChecked = prefs.enableEnglish
            setOnCheckedChangeListener { _, checked -> prefs.enableEnglish = checked }
        }

        findViewById<SwitchMaterial>(R.id.swNumberRow).apply {
            isChecked = prefs.showNumberRow
            setOnCheckedChangeListener { _, checked -> prefs.showNumberRow = checked }
        }

        findViewById<SwitchMaterial>(R.id.swDarkTheme).apply {
            isChecked = prefs.darkTheme
            setOnCheckedChangeListener { _, checked -> prefs.darkTheme = checked }
        }

        findViewById<SwitchMaterial>(R.id.swPopup).apply {
            isChecked = prefs.popupEnabled
            setOnCheckedChangeListener { _, checked -> prefs.popupEnabled = checked }
        }

        findViewById<SwitchMaterial>(R.id.swHaptic).apply {
            isChecked = prefs.hapticEnabled
            setOnCheckedChangeListener { _, checked -> prefs.hapticEnabled = checked }
        }

        findViewById<SwitchMaterial>(R.id.swSound).apply {
            isChecked = prefs.soundEnabled
            setOnCheckedChangeListener { _, checked -> prefs.soundEnabled = checked }
        }

        val rgSize = findViewById<RadioGroup>(R.id.rgSize)
        when (prefs.keyboardSize) {
            0 -> rgSize.check(R.id.rbSmall)
            2 -> rgSize.check(R.id.rbLarge)
            else -> rgSize.check(R.id.rbMedium)
        }
        rgSize.setOnCheckedChangeListener { _, checkedId ->
            prefs.keyboardSize = when (checkedId) {
                R.id.rbSmall -> 0
                R.id.rbLarge -> 2
                else -> 1
            }
        }
    }
}
