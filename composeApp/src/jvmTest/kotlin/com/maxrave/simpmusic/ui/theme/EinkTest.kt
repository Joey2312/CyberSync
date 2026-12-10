package com.maxrave.simpmusic.ui.theme

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import kotlin.math.abs
import kotlin.test.Test

class EinkTest {
    /** Draws [c] through the e-ink filter the way the app root does (saveLayer + colour filter) and reads it back. */
    private fun printed(c: Color): Color {
        val image = ImageBitmap(4, 4)
        val canvas = Canvas(image)
        canvas.saveLayer(Rect(0f, 0f, 4f, 4f), Paint().apply { colorFilter = ColorFilter.colorMatrix(Eink.matrix) })
        canvas.drawRect(Rect(0f, 0f, 4f, 4f), Paint().apply { color = c })
        canvas.restore()
        return image.toPixelMap()[1, 1]
    }

    private fun near(
        a: Color,
        b: Color,
    ) = abs(a.red - b.red) < 0.02f && abs(a.green - b.green) < 0.02f && abs(a.blue - b.blue) < 0.02f

    @Test
    fun blackStaysInkAndWhiteStaysPaper() {
        assert(near(printed(Color.Black), Eink.INK)) { "black printed as ${printed(Color.Black)}" }
        val white = printed(Color.White)
        assert(white.red > Eink.PAPER.red - 0.02f) { "white printed as $white" }
        // Colour is gone: bright cyan prints as a light grey, not a tint.
        val cyan = printed(Color(0xFF00F0FF))
        assert(cyan.red > 0.5f && kotlin.math.abs(cyan.red - cyan.blue) < 0.02f) { "cyan printed as $cyan" }
    }
}
