package com.maxrave.domain.mediaservice.automix

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SmoothOperatorTest {
    private fun track(
        bpm: Double,
        lengthMs: Long,
        firstBarMs: Long = 0,
        introEndMs: Long? = null,
    ): TrackStructure {
        val beat = 60_000 / bpm
        val bars = generateSequence(firstBarMs.toDouble()) { it + beat * 4 }.takeWhile { it < lengthMs }.map { it.toLong() }.toList()
        return TrackStructure(
            bpm = bpm,
            beatMs = beat,
            downbeatsMs = bars,
            sections = emptyList(),
            firstSoundMs = firstBarMs,
            lastSoundMs = lengthMs,
            musicEndMs = bars.last(),
            introEndMs = introEndMs,
        )
    }

    @Test
    fun `incoming rate locks to the outgoing tempo and refuses big jumps`() {
        assertEquals(1.0, SmoothOperator.incomingRate(140.0, 70.0))
        assertEquals(1.0, SmoothOperator.incomingRate(120.0, 120.5))
        assertEquals(120.0 / 124.0, SmoothOperator.incomingRate(120.0, 124.0))
        assertEquals(1.0, SmoothOperator.incomingRate(100.0, 128.0))
    }

    @Test
    fun `two bars, starting on bar lines of both tracks`() {
        val outgoing = track(120.0, 200_000)
        val incoming = track(120.0, 180_000, firstBarMs = 1_250)
        val plan = assertNotNull(SmoothOperator.plan(outgoing, incoming))
        assertTrue(plan.outgoingStartMs in outgoing.downbeatsMs)
        assertEquals(1_250L, plan.incomingStartMs)
        assertEquals(4_000L, plan.durationMs) // 8 beats at 120 BPM
    }

    @Test
    fun `incoming intro ends where the mix does`() {
        val plan = assertNotNull(SmoothOperator.plan(track(120.0, 200_000), track(120.0, 180_000, introEndMs = 30_000)))
        assertEquals(26_000L, plan.incomingStartMs)
    }

    @Test
    fun `bass swaps on beat four and the old track is gone two beats later`() {
        val start = SmoothOperator.mixAt(0.0)
        assertEquals(1f, start.outgoingGain)
        assertEquals(0f, start.incomingGain)
        assertEquals(SmoothOperator.BASS_CUT_HZ, start.incomingHighPassHz)
        assertEquals(SmoothOperator.OPEN_HZ, start.outgoingHighPassHz)

        val beforeSwap = SmoothOperator.mixAt(3.99)
        assertEquals(1f, beforeSwap.outgoingGain)
        assertEquals(1f, beforeSwap.incomingGain)
        assertEquals(SmoothOperator.BASS_CUT_HZ, beforeSwap.incomingHighPassHz)

        val mid = SmoothOperator.mixAt(4.1, beatMs = 500.0) // 50 ms into the 100 ms ramp
        assertTrue(mid.incomingHighPassHz in SmoothOperator.OPEN_HZ..SmoothOperator.BASS_CUT_HZ)
        val swap = SmoothOperator.mixAt(4.2, beatMs = 500.0)
        assertEquals(SmoothOperator.OPEN_HZ, swap.incomingHighPassHz, 0.01f)
        assertEquals(SmoothOperator.BASS_CUT_HZ, swap.outgoingHighPassHz, 0.01f)
        assertFalse(swap.done)

        val end = SmoothOperator.mixAt(6.0)
        assertTrue(end.outgoingGain < 0.001f)
        assertTrue(end.done)
    }
}
