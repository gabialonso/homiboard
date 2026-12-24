// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import android.widget.EditText

/** Known backgrounds for measuring translucent surfaces: `am start -n <package>/helium314.keyboard.CalibrationActivity -e pattern edge` */
class CalibrationActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        val pattern = intent.getStringExtra("pattern")
        val view = object : EditText(this) {
            override fun onDraw(canvas: Canvas) = when (pattern) {
                "white" -> canvas.drawColor(Color.WHITE)
                "edge" -> { // black on the left, white on the right
                    canvas.drawColor(Color.BLACK)
                    canvas.clipRect(width / 2, 0, width, height)
                    canvas.drawColor(Color.WHITE)
                }
                "stripes" -> for (i in 0 until 12) {
                    canvas.save()
                    canvas.clipRect(0, height * i / 12, width, height * (i + 1) / 12)
                    canvas.drawColor(Color.HSVToColor(floatArrayOf(i * 30f, 0.8f, 0.95f)))
                    canvas.restore()
                }
                else -> canvas.drawColor(Color.BLACK)
            }
        }
        view.background = null
        view.isCursorVisible = false
        if (intent.getBooleanExtra("single", false)) view.setSingleLine() // a field that does not ask for autocorrection
        setContentView(view)
        if (intent.getBooleanExtra("keyboard", false)) view.requestFocus() else view.isFocusable = false
        if (intent.getBooleanExtra("keyboard", false))
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
    }
}
