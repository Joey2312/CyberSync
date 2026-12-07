package com.maxrave.simpmusic.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals

class AsciiArtTest {
    @Test
    fun brightnessPicksTheCharacterAndHueSurvives() {
        // Black, dark red, white: stretched to the cover's own range, so black is blank and white is densest.
        val art = asciiArt(intArrayOf(0xFF000000.toInt(), 0xFF400000.toInt(), 0xFFFFFFFF.toInt()), cols = 3, rows = 1)
        assertEquals(' ', art.chars[0])
        assertEquals(ASCII_RAMP.last(), art.chars[2])
        // The dark red stays pure red, lifted from 0x40 to a visible level; white stays white.
        val red = art.colors[1]
        assertEquals(0, red and 0xFFFF)
        assert((red shr 16 and 0xFF) > 0x40)
        assertEquals(0xFFFFFFFF.toInt(), art.colors[2])
    }

    @Test
    fun flatCoverStillDrawsSomething() {
        val art = asciiArt(IntArray(4) { 0xFF808080.toInt() }, cols = 2, rows = 2)
        assert(art.chars.all { it != ' ' })
    }
}
