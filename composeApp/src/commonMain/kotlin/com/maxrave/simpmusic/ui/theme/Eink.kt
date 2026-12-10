package com.maxrave.simpmusic.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.material3.AlertDialog as M3AlertDialog
import androidx.compose.material3.BasicAlertDialog as M3BasicAlertDialog
import androidx.compose.material3.DropdownMenu as M3DropdownMenu
import androidx.compose.material3.ModalBottomSheet as M3ModalBottomSheet
import androidx.compose.ui.window.Dialog as UiDialog
import androidx.compose.ui.window.Popup as UiPopup

/**
 * E-ink: the dark cyber UI drawn through one colour filter that turns it into ink on paper. Every
 * colour becomes grey by its brightness and is flipped, so the near-black pages become an off-white
 * page and the white text and neon become ink. One filter instead of a second palette, because
 * hundreds of screens hard-code white-on-black; flipping them keeps them all readable and keeps the
 * cut corners and segmented bars of the cyber look.
 */
object Eink {
    const val KEY = "cybersync_eink"

    // Neutral black and white, no warm paper tint. Light theme: white page, black ink. Dark theme: black page, white ink.
    val PAPER = Color(0xFFF4F4F2)
    val INK = Color(0xFF101010)
    val NIGHT = Color(0xFF0A0A0A)
    val MOON = Color(0xFFF2F2F2)

    /** Pushes dim neon and grey secondary text towards solid ink; anything brighter than 1/GAIN prints solid. */
    const val GAIN = 1.25f

    /** Bumped on every page change; the root answers each one with a short e-paper refresh flash. */
    var refresh by mutableIntStateOf(0)

    fun page(dark: Boolean) = if (dark) NIGHT else PAPER

    fun ink(dark: Boolean) = if (dark) MOON else INK

    /** Light e-ink: Focus mode's white page greyed by brightness, black stays ink, white stays paper. */
    internal val matrix: ColorMatrix = mapLuminance(INK, PAPER)

    /** Dark e-ink: grey by brightness, not flipped. The page stays black, text and neon print white. */
    internal val darkMatrix: ColorMatrix = mapLuminance(NIGHT, MOON)

    private fun mapLuminance(
        from: Color,
        to: Color,
    ): ColorMatrix {
        val v = FloatArray(20)
        val a = floatArrayOf(from.red, from.green, from.blue)
        val b = floatArrayOf(to.red, to.green, to.blue)
        for (c in 0..2) {
            // out = from + (to - from) * GAIN * luminance; ColorMatrix offsets are in 0..255.
            val k = (b[c] - a[c]) * GAIN
            v[c * 5] = k * 0.2126f
            v[c * 5 + 1] = k * 0.7152f
            v[c * 5 + 2] = k * 0.0722f
            v[c * 5 + 4] = a[c] * 255f
        }
        v[18] = 1f
        return ColorMatrix(v)
    }
}

// ponytail: fixed oversized layer bounds, so a sheet's content offset below its own measured box is still inside the layer.
private val LAYER = Rect(-100_000f, -100_000f, 100_000f, 100_000f)

/** Draws this element and everything in it through the e-ink filter while [on]. */
fun Modifier.eink(
    on: Boolean = CyberLook.eink,
    dark: Boolean = CyberLook.einkDark,
): Modifier =
    if (!on) {
        this
    } else {
        drawWithCache {
            val paint = Paint().apply { colorFilter = ColorFilter.colorMatrix(if (dark) Eink.darkMatrix else Eink.matrix) }
            onDrawWithContent {
                drawIntoCanvas { it.saveLayer(LAYER, paint) }
                drawContent()
                drawIntoCanvas { it.restore() }
            }
        }
    }

/**
 * The e-paper full refresh: a moment of solid ink, then blank paper, then the new page. Drawn inside
 * the filter, so white prints as ink and black as paper.
 */
@Composable
internal fun BoxScope.EinkRefreshFlash() {
    val tick = Eink.refresh
    val phase = remember { Animatable(1f) }
    LaunchedEffect(tick) {
        phase.snapTo(0f)
        phase.animateTo(1f, tween(FLASH_MS, easing = LinearEasing))
    }
    Canvas(Modifier.matchParentSize()) {
        val p = phase.value
        if (p < 0.45f) drawRect(Color.White) else if (p < 1f) drawRect(Color.Black)
    }
}

private const val FLASH_MS = 260

/*
 * Pop-ups are drawn in layers or windows of their own, outside the filtered app root, so each one
 * takes the filter itself. These keep the Material names and are imported in their place.
 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    sheetMaxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
    shape: Shape = BottomSheetDefaults.ExpandedShape,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    contentColor: Color = contentColorFor(containerColor),
    scrimColor: Color = BottomSheetDefaults.ScrimColor,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    contentWindowInsets: @Composable () -> WindowInsets,
    content: @Composable ColumnScope.() -> Unit,
) = M3ModalBottomSheet(
    onDismissRequest = onDismissRequest,
    modifier = modifier.eink(),
    sheetState = sheetState,
    sheetMaxWidth = sheetMaxWidth,
    shape = shape,
    containerColor = containerColor,
    contentColor = contentColor,
    scrimColor = scrimColor,
    dragHandle = dragHandle,
    contentWindowInsets = contentWindowInsets,
    content = content,
)

@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    containerColor: Color = AlertDialogDefaults.containerColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    properties: DialogProperties = DialogProperties(),
) = M3AlertDialog(
    onDismissRequest = onDismissRequest,
    confirmButton = confirmButton,
    modifier = modifier.eink(),
    dismissButton = dismissButton,
    icon = icon,
    title = title,
    text = text,
    containerColor = containerColor,
    titleContentColor = titleContentColor,
    textContentColor = textContentColor,
    properties = properties,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BasicAlertDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) = M3BasicAlertDialog(onDismissRequest = onDismissRequest, modifier = modifier.eink(), properties = properties, content = content)

/** A menu's [modifier] lands inside its Surface, so the background is painted inside the filter instead. */
@Composable
fun DropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MenuDefaults.shape,
    content: @Composable ColumnScope.() -> Unit,
) = M3DropdownMenu(
    expanded = expanded,
    onDismissRequest = onDismissRequest,
    modifier = modifier.einkMenu(),
    shape = shape,
    containerColor = menuContainerColor(),
    content = content,
)

/** For menus built outside [DropdownMenu]: filter plus the menu background, painted inside the filter. */
@Composable
fun Modifier.einkMenu(): Modifier = if (CyberLook.eink) eink(true).background(MenuDefaults.containerColor) else this

/** Pairs with [einkMenu]: the Surface's own background would sit outside the filter. */
@Composable
fun menuContainerColor(): Color = if (CyberLook.eink) Color.Transparent else MenuDefaults.containerColor

@Composable
fun Dialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) = UiDialog(onDismissRequest = onDismissRequest, properties = properties) { EinkLayer(content) }

@Composable
fun Popup(
    alignment: Alignment = Alignment.TopStart,
    offset: IntOffset = IntOffset(0, 0),
    onDismissRequest: (() -> Unit)? = null,
    properties: PopupProperties = PopupProperties(),
    content: @Composable () -> Unit,
) = UiPopup(alignment = alignment, offset = offset, onDismissRequest = onDismissRequest, properties = properties) { EinkLayer(content) }

@Composable
fun Popup(
    popupPositionProvider: PopupPositionProvider,
    onDismissRequest: (() -> Unit)? = null,
    properties: PopupProperties = PopupProperties(),
    content: @Composable () -> Unit,
) = UiPopup(popupPositionProvider = popupPositionProvider, onDismissRequest = onDismissRequest, properties = properties) { EinkLayer(content) }

@Composable
private fun EinkLayer(content: @Composable () -> Unit) {
    if (CyberLook.eink) Box(Modifier.eink(true), propagateMinConstraints = true) { content() } else content()
}
