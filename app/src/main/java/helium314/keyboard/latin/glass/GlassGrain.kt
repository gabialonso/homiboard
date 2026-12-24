// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.glass

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Shader
import kotlin.random.Random

/** Fine static noise on top of the blur, so the glass has some texture instead of looking like a flat tint. */
object GlassGrain {
    private const val SIZE = 128 // px, large enough for not seeing it repeat

    private val noise by lazy {
        val random = Random(1) // always the same grain
        val pixels = IntArray(SIZE * SIZE) {
            val level = if (random.nextBoolean()) 255 else 0
            Color.argb(random.nextInt(256), level, level, level)
        }
        Bitmap.createBitmap(pixels, SIZE, SIZE, Bitmap.Config.ARGB_8888)
    }

    /** [alpha] of the strongest dots */
    fun paint(alpha: Float) = Paint().apply {
        shader = BitmapShader(noise, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        this.alpha = (alpha * 255).toInt()
    }
}
