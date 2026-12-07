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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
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
private const val ASCII_COLS = 56
private const val TYPE_MS = 2_400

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
    val level = FloatArray(lum.size) { if (span < 0.02f) 0.5f else ((lum[it] - lo) / span).coerceIn(0f, 1f) }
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

// ponytail: one-entry cache, enough so swapping to the sound bar and back does not type the same cover again.
private var lastArt: Pair<String, AsciiArt>? = null

/**
 * The current song's cover redrawn in text, in the cover's own colours. Nothing is fetched until
 * the song is actually playing; then the cover types itself in, row by row.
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
    BoxWithConstraints(modifier.background(Color.Black)) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        // Font size from the font's own advance, so one row is exactly ASCII_COLS characters wide.
        val probe = remember(font) { measurer.measure("M", TextStyle(fontFamily = font, fontSize = 100.sp)) }
        val cellW = widthPx / ASCII_COLS
        val fontPx = with(density) { 100.sp.toPx() } * cellW / probe.size.width.coerceAtLeast(1)
        val cellH = fontPx * 1.1f
        val rows = if (cellH > 0f) (heightPx / cellH).toInt().coerceAtLeast(1) else 1
        val style = TextStyle(fontFamily = font, fontSize = with(density) { fontPx.toSp() }, letterSpacing = 0.sp)

        var art by remember(url) { mutableStateOf(lastArt?.takeIf { it.first == url }?.second) }
        val reveal = remember(url) { Animatable(if (art != null) 1f else 0f) }
        var cursorOn by remember { mutableStateOf(true) }

        LaunchedEffect(url, rows) {
            if (url == null || art?.rows == rows) return@LaunchedEffect
            snapshotFlow { isPlaying }.first { it }
            val loaded =
                loadAsciiArt(context, url, ASCII_COLS, rows)
                    // maxresdefault only exists for HD videos; hqdefault exists for every one.
                    ?: url.replace("maxresdefault", "hqdefault").takeIf { it != url }?.let { loadAsciiArt(context, it, ASCII_COLS, rows) }
                    ?: return@LaunchedEffect
            lastArt = url to loaded
            art = loaded
            reveal.animateTo(1f, tween(TYPE_MS, easing = LinearEasing))
        }
        // Blinks while waiting and while typing; read in a coroutine so the frames do not recompose.
        LaunchedEffect(url) {
            while (art == null || reveal.value < 1f) {
                cursorOn = !cursorOn
                delay(450)
            }
            cursorOn = false
        }

        val shown = art
        val layouts =
            remember(shown, style) {
                shown?.let { a ->
                    List(a.rows) { r ->
                        measurer.measure(
                            buildAnnotatedString {
                                for (c in 0 until a.cols) {
                                    val i = r * a.cols + c
                                    withStyle(SpanStyle(color = Color(a.colors[i]))) { append(a.chars[i]) }
                                }
                            },
                            style,
                            softWrap = false,
                            maxLines = 1,
                        )
                    }
                }
            }

        Canvas(Modifier.fillMaxSize()) {
            val top = (size.height - rows * cellH) / 2f
            val typed = reveal.value * rows
            layouts?.forEachIndexed { r, layout ->
                if (r > typed) return@forEachIndexed
                val x = (size.width - layout.size.width) / 2f
                val y = top + r * cellH + (cellH - layout.size.height) / 2f
                if (r + 1 <= typed) {
                    drawText(layout, topLeft = Offset(x, y))
                } else {
                    clipRect(right = x + (typed - r) * layout.size.width) { drawText(layout, topLeft = Offset(x, y)) }
                }
            }
            if (cursorOn && (layouts == null || typed < rows)) {
                val r = if (layouts == null) 0 else typed.toInt()
                val cx = if (layouts == null) 0f else (typed - r) * size.width
                drawRect(neonCyan, topLeft = Offset(cx, top + r * cellH), size = Size(cellW, cellH * 0.9f))
            }
        }
    }
}

private suspend fun loadAsciiArt(
    context: PlatformContext,
    url: String,
    cols: Int,
    rows: Int,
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
            asciiArt(pixels, cols, rows)
        }.getOrNull()
    }
}
