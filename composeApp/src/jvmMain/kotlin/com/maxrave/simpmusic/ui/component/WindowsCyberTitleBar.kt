package com.maxrave.simpmusic.ui.component

import androidx.compose.ui.awt.ComposeWindow
import com.sun.jna.Function
import com.sun.jna.Memory
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer

/**
 * Paints the native Windows title bar in the CyberSync palette: dark mode, void-black caption,
 * light caption text and a dim cyan border; with [eink], a paper caption with ink text. Caption/text/border
 * colours need Windows 11; on Windows 10 those calls simply fail and only the dark-mode flag takes. Never throws.
 */
fun applyCyberTitleBar(
    window: ComposeWindow,
    eink: Boolean = false,
    dark: Boolean = false,
) {
    if (!System.getProperty("os.name").orEmpty().startsWith("Windows")) return
    runCatching {
        val hwnd = Pointer(window.windowHandle)
        val set: Function = NativeLibrary.getInstance("dwmapi").getFunction("DwmSetWindowAttribute")
        fun attr(id: Int, value: Int) {
            val mem = Memory(4).apply { setInt(0, value) }
            set.invokeInt(arrayOf(hwnd, id, mem, 4))
        }
        // COLORREF is 0x00BBGGRR.
        if (eink && dark) {
            attr(20, 1)
            attr(34, 0x00404040) // grey border
            attr(35, 0x000A0A0A) // black page #0A0A0A
            attr(36, 0x00F2F2F2) // white ink #F2F2F2
        } else if (eink) {
            attr(20, 0) // DWMWA_USE_IMMERSIVE_DARK_MODE off: dark caption buttons on paper
            attr(34, 0x00808A8A) // DWMWA_BORDER_COLOR: grey
            attr(35, 0x00F2F4F4) // DWMWA_CAPTION_COLOR: paper #F4F4F2
            attr(36, 0x00101010) // DWMWA_TEXT_COLOR: ink #101010
        } else {
            attr(20, 1) // DWMWA_USE_IMMERSIVE_DARK_MODE
            attr(34, 0x00403A1A) // DWMWA_BORDER_COLOR: #1A3A40 (dim cyan)
            attr(35, 0x000D0105) // DWMWA_CAPTION_COLOR: #05010D
            attr(36, 0x00E5D6C8) // DWMWA_TEXT_COLOR: #C8D6E5
        }
    }
}
