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

    @Test
    fun einkDrawsTheNegativeSoTheFilterPrintsItRightWayRound() {
        val art = asciiArt(intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), cols = 2, rows = 1, invert = true)
        assertEquals(ASCII_RAMP.last(), art.chars[0])
        assertEquals(' ', art.chars[1])
    }

    @Test
    fun columnsStartEmptyEndFullAndComeFromBothEdges() {
        val order = columnReveal(112, seed = 42)
        assert((0 until 112).all { order.shown(it, 0f) == 0f })
        assert((0 until 112).all { order.shown(it, 1f) == 1f })
        assert(order.fromBottom.any { it } && order.fromBottom.any { !it })
        // Not all at once: halfway through, some columns are done and some have not started.
        assert((0 until 112).any { order.shown(it, 0.5f) == 1f } && (0 until 112).any { order.shown(it, 0.2f) == 0f })
    }
}
