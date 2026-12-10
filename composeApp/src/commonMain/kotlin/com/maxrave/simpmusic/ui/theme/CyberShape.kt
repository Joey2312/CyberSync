package com.maxrave.simpmusic.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/** Set by AppTheme: true while the app runs its dark (cyber) theme. Read at draw time by [cyber]. */
object CyberLook {
    @kotlin.concurrent.Volatile
    var on: Boolean = true

    /** Focus mode: the plain Apple-style look, with the app's own motion and effects switched off. */
    @kotlin.concurrent.Volatile
    var focus: Boolean = false

    /** The neon accent picked in Settings (cyan by default). Snapshot state, so every reader redraws when it changes. */
    var accent: Color by mutableStateOf(NeonAccent.CYAN.color)

    /** E-ink (see [Eink]); set by SharedViewModel from the stored setting. Snapshot state, like [accent]. */
    var eink: Boolean by mutableStateOf(false)

    /** Dark e-ink (black page, white ink): follows the Theme setting. Published by AppTheme. */
    var einkDark: Boolean by mutableStateOf(false)

    /** E-ink cannot animate: continuous motion (circuit, sound bar, indicators, loaders, scrolling titles) stops. */
    val still: Boolean get() = eink
}

/**
 * A rounded shape that turns into the cyber chamfer while the dark theme is on: the top-start and
 * bottom-end corners are cut by the size they were rounded by (capped at 30%, so circles become
 * slanted hexagons rather than slivers); the other two go square. Light theme draws [base] as is.
 */
private data class CyberizedShape(
    private val base: CornerBasedShape,
) : Shape {
    private val cut: CornerBasedShape =
        run {
            // The first rounded corner leads; a shape rounded only along its top (sheets) keeps a square bottom.
            val lead = listOf(base.topStart, base.topEnd, base.bottomStart, base.bottomEnd).firstOrNull { it != ZERO } ?: ZERO
            val tail = listOf(base.bottomEnd, base.bottomStart).firstOrNull { it != ZERO } ?: ZERO
            CutCornerShape(topStart = Capped(lead), topEnd = ZERO, bottomEnd = Capped(tail), bottomStart = ZERO)
        }

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = current.createOutline(size, layoutDirection, density)

    /** The shape drawn right now. Both are CornerBasedShapes, which glass lenses need (they reject other Shapes). */
    val current: CornerBasedShape get() = if (CyberLook.on) cut else base

    private class Capped(
        private val inner: CornerSize,
    ) : CornerSize {
        override fun toPx(
            shapeSize: Size,
            density: Density,
        ): Float = inner.toPx(shapeSize, density).coerceAtMost(shapeSize.minDimension * 0.3f)
    }

    private companion object {
        val ZERO = CornerSize(0)
    }
}

/** See [CyberizedShape]. */
fun CornerBasedShape.cyber(): Shape = CyberizedShape(this)

/** Unwraps [cyber] for liquid glass: Kyant's lens throws on any Shape that is not corner-based. */
fun Shape.forGlass(): Shape = (this as? CyberizedShape)?.current ?: this
