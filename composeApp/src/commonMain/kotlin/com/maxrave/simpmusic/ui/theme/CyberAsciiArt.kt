package com.maxrave.simpmusic.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.random.Random
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.maxrave.simpmusic.expect.ui.toImageBitmap
import com.maxrave.simpmusic.expect.ui.toReadableBitmap
import com.maxrave.simpmusic.ui.component.RealArtwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.Font
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.space_mono_regular
import kotlin.math.max
import kotlin.math.roundToInt

/** DataStore key for what the Now Playing artwork square shows; absent means the ASCII cover. */
const val ARTWORK_VIEW_KEY = "cybersync_artwork_view"
const val ARTWORK_VIEW_ASCII = "ascii"
const val ARTWORK_VIEW_BARS = "bars"

/** Dark to bright: each cell's character is picked by how bright that part of the cover is. */
internal const val ASCII_RAMP = " .:-=+*#%@"
// 16x the characters of the first version (56 columns): 4x as many across and down. User asked for 4x, then 4x again.
private const val ASCII_COLS = 224
private const val REVEAL_MS = 1_200

/** Each column fills over this share of the reveal; the rest is spread out as random start delays. */
private const val COLUMN_SPAN = 0.3f

/** What flickers on each column's growing edge. */
private const val HEAD_GLYPHS = "01#%@*+="

/** Brightest channel of the faintest character; the densest reach 255. */
private const val DIM_CHANNEL = 90f

/** The cover as text, row-major: one character and one ARGB colour per cell. */
internal class AsciiArt(
    val cols: Int,
    val rows: Int,
    val chars: CharArray,
    val colors: IntArray,
)

/**
 * [pixels] is the cover already scaled to one ARGB pixel per cell. Brightness is stretched between
 * the cover's 2nd and 98th percentile, so a dark cover still uses the whole ramp and one white logo
 * does not squash everything else. Each character keeps the cover's hue at a brightness that follows
 * its density: faint dots stay dim, dense characters are bright.
 */
internal fun asciiArt(
    pixels: IntArray,
    cols: Int,
    rows: Int,
    invert: Boolean = false,
): AsciiArt {
    // Brightness as the strongest channel, not grey luminance: the characters carry the colour, so a
    // saturated red or blue should come out as dense red or blue characters, not as faint dots.
    val lum =
        FloatArray(pixels.size) { i ->
            val p = pixels[i]
            max(p shr 16 and 0xFF, max(p shr 8 and 0xFF, p and 0xFF)) / 255f
        }
    val sorted = lum.sortedArray()
    val lo = sorted[(sorted.size * 0.02f).toInt()]
    val span = sorted[((sorted.size - 1) * 0.98f).roundToInt()] - lo
    val level =
        FloatArray(lum.size) {
            val v = if (span < 0.02f) 0.5f else ((lum[it] - lo) / span).coerceIn(0f, 1f)
            if (invert) 1f - v else v
        }
    val last = ASCII_RAMP.length - 1
    val chars = CharArray(lum.size) { ASCII_RAMP[(level[it] * last).roundToInt()] }
    val colors =
        IntArray(pixels.size) { i ->
            val p = pixels[i]
            val target = DIM_CHANNEL + (255f - DIM_CHANNEL) * level[i]
            val r = p shr 16 and 0xFF
            val g = p shr 8 and 0xFF
            val b = p and 0xFF
            val top = max(r, max(g, b))
            if (top == 0) {
                val v = target.toInt()
                return@IntArray 0xFF000000.toInt() or (v shl 16) or (v shl 8) or v
            }
            val k = target / top
            0xFF000000.toInt() or
                ((r * k).toInt().coerceAtMost(255) shl 16) or
                ((g * k).toInt().coerceAtMost(255) shl 8) or
                (b * k).toInt().coerceAtMost(255)
        }
    return AsciiArt(cols, rows, chars, colors)
}

/** When each column starts filling and from which edge; seeded by the cover, so it always loads the same way. */
internal class ColumnReveal(
    val start: FloatArray,
    val fromBottom: BooleanArray,
) {
    /** Share of column [c] showing at [t], where t runs 0..1 over the whole reveal. */
    fun shown(
        c: Int,
        t: Float,
    ): Float = ((t - start[c]) / COLUMN_SPAN).coerceIn(0f, 1f)
}

internal fun columnReveal(
    cols: Int,
    seed: Int,
): ColumnReveal {
    val rnd = Random(seed)
    return ColumnReveal(FloatArray(cols) { rnd.nextFloat() * (1f - COLUMN_SPAN) }, BooleanArray(cols) { rnd.nextBoolean() })
}

/** The cover typed out once into a bitmap; the reveal draws slices of it. */
private class AsciiFrame(
    val key: String,
    val rows: Int,
    val image: ImageBitmap,
)

// ponytail: one-entry cache, enough so swapping to the sound bar and back does not load the same cover again.
private var lastFrame: AsciiFrame? = null

/**
 * The current song's cover redrawn in text, in the cover's own colours. Nothing is fetched until
 * the song is actually playing; then it loads in columns, in random order, each one filling from
 * the top or the bottom behind a flickering accent glyph.
 */
@Composable
fun CyberAsciiArt(
    url: String?,
    playing: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalPlatformContext.current
    val measurer = rememberTextMeasurer()
    val font = FontFamily(Font(Res.font.space_mono_regular))
    val isPlaying by rememberUpdatedState(playing)
    // E-ink flips every colour, so the cover is drawn as its own negative there and prints the right way round.
    val invert = false
    BoxWithConstraints(modifier.background(Color.Black)) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth
        val heightPx = constraints.maxHeight
        // Font size from the font's own advance, so one row is exactly ASCII_COLS characters wide.
        val probe = remember(font) { measurer.measure("M", TextStyle(fontFamily = font, fontSize = 100.sp)) }
        val cellW = widthPx.toFloat() / ASCII_COLS
        val fontPx = with(density) { 100.sp.toPx() } * cellW / probe.size.width.coerceAtLeast(1)
        val cellH = fontPx * 1.1f
        val rows = if (cellH > 0f) (heightPx / cellH).toInt().coerceAtLeast(1) else 1
        val style = TextStyle(fontFamily = font, fontSize = with(density) { fontPx.toSp() }, letterSpacing = 0.sp)
        // One layout per character, tinted per cell when the bitmap is typed. The heads get their own, in the accent.
        val glyphs = remember(style) { ASCII_RAMP.associateWith { measurer.measure(it.toString(), style, softWrap = false, maxLines = 1) } }
        val accent = neonCyan
        val heads = remember(style, accent) { HEAD_GLYPHS.map { measurer.measure(it.toString(), style.copy(color = accent), softWrap = false, maxLines = 1) } }

        val key = "$url|$invert"
        var frame by remember(key) { mutableStateOf(lastFrame?.takeIf { it.key == key && it.rows == rows && it.image.width == widthPx }) }
        val reveal = remember(key) { Animatable(if (frame != null) 1f else 0f) }
        val order = remember(url) { columnReveal(ASCII_COLS, url.hashCode()) }
        var cursorOn by remember { mutableStateOf(true) }

        LaunchedEffect(key, rows, widthPx) {
            if (url == null || widthPx <= 0) return@LaunchedEffect
            if (frame?.let { it.rows == rows && it.image.width == widthPx } == true) return@LaunchedEffect
            val fresh = frame == null
            if (fresh) snapshotFlow { isPlaying }.first { it }
            val art =
                loadAsciiArt(context, url, ASCII_COLS, rows, invert)
                    // maxresdefault only exists for HD videos; hqdefault exists for every one.
                    ?: url.replace("maxresdefault", "hqdefault").takeIf { it != url }?.let { loadAsciiArt(context, it, ASCII_COLS, rows, invert) }
                    ?: return@LaunchedEffect
            val image =
                withContext(Dispatchers.Default) {
                    runCatching { typeOut(art, glyphs, cellW, cellH, widthPx, density) }.getOrNull()
                } ?: return@LaunchedEffect
            val made = AsciiFrame(key, rows, image)
            lastFrame = made
            frame = made
            if (fresh) {
                // E-ink cannot animate: the cover lands in one go, like a page refresh.
                if (CyberLook.still) reveal.snapTo(1f) else reveal.animateTo(1f, tween(REVEAL_MS, easing = LinearEasing))
            }
        }
        // Blinks while waiting for the song to play and the cover to load.
        LaunchedEffect(key) {
            while (frame == null) {
                cursorOn = !cursorOn
                delay(450)
            }
            cursorOn = false
        }

        Canvas(Modifier.fillMaxSize()) {
            val f = frame
            if (f == null) {
                if (cursorOn) drawRect(neonCyan, topLeft = Offset.Zero, size = Size(cellW * 2, cellH * 1.8f))
                return@Canvas
            }
            val top = ((size.height - f.image.height) / 2f).roundToInt()
            val t = reveal.value
            if (t >= 1f) {
                drawImage(f.image, topLeft = Offset(0f, top.toFloat()))
                return@Canvas
            }
            val flicker = (t * 60f).toInt()
            for (c in 0 until ASCII_COLS) {
                val shown = order.shown(c, t)
                if (shown <= 0f) continue
                val x0 = (c * cellW).roundToInt()
                val w = ((c + 1) * cellW).roundToInt().coerceAtMost(f.image.width) - x0
                if (w <= 0) continue
                val whole = (shown * f.rows).toInt()
                val h = (whole * cellH).roundToInt().coerceAtMost(f.image.height)
                val srcY = if (order.fromBottom[c]) f.image.height - h else 0
                if (h > 0) {
                    drawImage(f.image, IntOffset(x0, srcY), IntSize(w, h), dstOffset = IntOffset(x0, top + srcY), dstSize = IntSize(w, h))
                }
                if (whole < f.rows) {
                    val row = if (order.fromBottom[c]) f.rows - 1 - whole else whole
                    val g = heads[(c * 7 + flicker) % heads.size]
                    drawText(g, topLeft = Offset(x0 + (cellW - g.size.width) / 2f, top + row * cellH + (cellH - g.size.height) / 2f))
                }
            }
        }
    }
}

/** Types every cell of [art] into a bitmap the width of the box, one tinted glyph per cell. */
private fun typeOut(
    art: AsciiArt,
    glyphs: Map<Char, TextLayoutResult>,
    cellW: Float,
    cellH: Float,
    widthPx: Int,
    density: Density,
): ImageBitmap {
    val image = ImageBitmap(widthPx, (art.rows * cellH).roundToInt().coerceAtLeast(1))
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(image), Size(image.width.toFloat(), image.height.toFloat())) {
        for (r in 0 until art.rows) {
            for (c in 0 until art.cols) {
                val i = r * art.cols + c
                val ch = art.chars[i]
                if (ch == ' ') continue
                val g = glyphs.getValue(ch)
                drawText(
                    g,
                    color = Color(art.colors[i]),
                    topLeft = Offset(c * cellW + (cellW - g.size.width) / 2f, r * cellH + (cellH - g.size.height) / 2f),
                )
            }
        }
    }
    return image
}

private suspend fun loadAsciiArt(
    context: PlatformContext,
    url: String,
    cols: Int,
    rows: Int,
    invert: Boolean,
): AsciiArt? {
    val request =
        ImageRequest
            .Builder(context)
            .data(url)
            .size(cols * 3)
            .apply { extras[RealArtwork] = true }
            .build()
    val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return null
    return withContext(Dispatchers.Default) {
        runCatching {
            val pixels = IntArray(cols * rows)
            result.image.toImageBitmap().toReadableBitmap(cols, rows).readPixels(pixels)
            asciiArt(pixels, cols, rows, invert)
        }.getOrNull()
    }
}
