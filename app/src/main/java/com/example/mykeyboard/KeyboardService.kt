package com.example.mykeyboard

import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.inputmethodservice.InputMethodService
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout

/**
 * Демо-клавиатура (InputMethodService) с цветами Material You (системная палитра Android 12+).
 * Собственный дизайн, не копия системной клавиатуры.
 */
class KeyboardService : InputMethodService() {

    private data class Palette(
        val keyBg: Int,
        val specialBg: Int,
        val text: Int,
        val accent: Int,
        val accentText: Int,
        val panel: Int
    )

    private lateinit var colors: Palette
    private lateinit var root: LinearLayout
    private var shift = false

    private val letterRows = listOf(
        "йцукенгшщзх",
        "фывапролдж",
        "ячсмитьбю"
    )

    override fun onCreateInputView(): View {
        colors = buildPalette()
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(colors.panel)
            setPadding(dp(4), dp(8), dp(4), dp(10))
        }
        buildKeyboard()
        return root
    }

    private fun buildKeyboard() {
        root.removeAllViews()

        letterRows.forEachIndexed { index, letters ->
            val row = newRow()
            if (index == 2) {
                row.addView(makeKey("⇧", special = shift, weight = 1.5f) {
                    shift = !shift
                    buildKeyboard()
                })
            }
            for (ch in letters) {
                val label = if (shift) ch.uppercaseChar().toString() else ch.toString()
                row.addView(makeKey(label) {
                    commit(label)
                    if (shift) {
                        shift = false
                        buildKeyboard()
                    }
                })
            }
            if (index == 2) {
                row.addView(makeKey("⌫", special = true, weight = 1.5f) { deleteBefore() })
            }
            root.addView(row)
        }

        val bottom = newRow()
        bottom.addView(makeKey(",", special = true) { commit(",") })
        bottom.addView(makeKey("пробел", weight = 4f) { commit(" ") })
        bottom.addView(makeKey(".", special = true) { commit(".") })
        bottom.addView(makeKey("↵", accent = true, weight = 1.5f) { performEnter() })
        root.addView(bottom)
    }

    private fun makeKey(
        label: String,
        special: Boolean = false,
        accent: Boolean = false,
        weight: Float = 1f,
        onClick: () -> Unit
    ): Button {
        val bg = when {
            accent -> colors.accent
            special -> colors.specialBg
            else -> colors.keyBg
        }
        val shape = GradientDrawable().apply {
            setColor(bg)
            cornerRadius = dp(12).toFloat()
        }
        val ripple = RippleDrawable(
            ColorStateList.valueOf(colors.accent and 0x66FFFFFF),
            shape,
            null
        )
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 17f
            setTextColor(if (accent) colors.accentText else colors.text)
            setPadding(0, 0, 0, 0)
            stateListAnimator = null
            background = ripple
            layoutParams = LinearLayout.LayoutParams(0, dp(50), weight).apply {
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun newRow() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    private fun commit(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    private fun deleteBefore() {
        currentInputConnection?.deleteSurroundingText(1, 0)
    }

    private fun performEnter() {
        val ic = currentInputConnection ?: return
        val action = currentInputEditorInfo.imeOptions and EditorInfo.IME_MASK_ACTION
        if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
    }

    private fun buildPalette(): Palette {
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        return if (night) {
            Palette(
                keyBg = getColor(android.R.color.system_neutral1_700),
                specialBg = getColor(android.R.color.system_accent1_700),
                text = getColor(android.R.color.system_neutral1_100),
                accent = getColor(android.R.color.system_accent1_200),
                accentText = getColor(android.R.color.system_accent1_900),
                panel = getColor(android.R.color.system_neutral1_900)
            )
        } else {
            Palette(
                keyBg = getColor(android.R.color.system_neutral1_0),
                specialBg = getColor(android.R.color.system_accent1_100),
                text = getColor(android.R.color.system_neutral1_900),
                accent = getColor(android.R.color.system_accent1_600),
                accentText = getColor(android.R.color.system_neutral1_0),
                panel = getColor(android.R.color.system_neutral2_50)
            )
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
}
