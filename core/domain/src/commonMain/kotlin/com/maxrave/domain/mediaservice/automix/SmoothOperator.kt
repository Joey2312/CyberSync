package com.maxrave.domain.mediaservice.automix

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow

/**
 * Smooth Operatorr (beta, off by default): a quick DJ transition instead of a crossfade.
 *
 * A two-bar bass swap, the standard fast mix in house/pop DJ sets: the incoming track drops in on a
 * downbeat with its low end cut and tempo-locked to the outgoing one, the two low ends swap on the
 * next bar line, and the outgoing track is gone two beats later. No long volume fade at any point.
 *
 * Timing is in beats of the OUTGOING track, read from its playhead, so the swap stays on the beat
 * even when the incoming track took a moment to load. The incoming track plays at
 * [incomingRate] for the length of the mix, so its beats land on the outgoing ones, then glides
 * back to its own tempo.
 */
object SmoothOperator {
    /** Furthest the incoming track's speed is pushed to meet the outgoing tempo; past this it sounds wrong. */
    const val MAX_NUDGE = 0.06

    /** Length of the mix. */
    const val BARS = 2
    const val BEATS = BARS * 4

    /** Where the low end is split for the swap: below this is "bass" (ai-remixmate's split). */
    const val BASS_CUT_HZ = 150f

    /** The swap is a fast ramp rather than a jump, so the filters do not click. */
    const val SWAP_RAMP_MS = 100.0

    /** Cutoff that leaves the full spectrum through. */
    const val OPEN_HZ = 20f

    /** The beat the low ends swap on: the second bar's downbeat. */
    const val SWAP_BEAT = 4.0

    /** The incoming track comes up to full level over this many beats from its first downbeat. */
    private const val RISE_BEATS = 1.0

    /** The outgoing track's mids and highs leave over this many beats after the swap. */
    private const val EXIT_BEATS = 2.0

    /**
     * Speed for the INCOMING track so its beats land on the outgoing ones, half/double time folded
     * (140 against 70 is the same pulse). 1.0 when already within 1%, or too far apart to bridge.
     */
    fun incomingRate(
        outgoingBpm: Double,
        incomingBpm: Double,
    ): Double {
        if (outgoingBpm <= 0 || incomingBpm <= 0) return 1.0
        var r = outgoingBpm / incomingBpm
        while (r > 1.5) r /= 2
        while (r < 0.67) r *= 2
        return if (abs(r - 1) < 0.01 || abs(r - 1) > MAX_NUDGE) 1.0 else r
    }

    /** One moment of the mix, [beat] beats after it started (outgoing beats). */
    data class Mix(
        /** 0..1 attenuation of each track. */
        val outgoingGain: Float,
        val incomingGain: Float,
        /** High-pass cutoff on each track: [BASS_CUT_HZ] removes the bass, [OPEN_HZ] lets it through. */
        val outgoingHighPassHz: Float,
        val incomingHighPassHz: Float,
        val done: Boolean,
    )

    /** [beatMs] sets how many beats the [SWAP_RAMP_MS] swap ramp spans. */
    fun mixAt(
        beat: Double,
        beatMs: Double = 500.0,
    ): Mix {
        val b = beat.coerceAtLeast(0.0)
        // 0 before the swap, 1 once it has fully happened; exponential in Hz, as hearing is.
        val swap = ((b - SWAP_BEAT) * beatMs / SWAP_RAMP_MS).coerceIn(0.0, 1.0)
        val ratio = (BASS_CUT_HZ / OPEN_HZ).toDouble()
        val rise = (b / RISE_BEATS).coerceIn(0.0, 1.0)
        val exit = ((b - SWAP_BEAT) / EXIT_BEATS).coerceIn(0.0, 1.0)
        return Mix(
            // Equal-power quarter cosine, but over two beats, not the whole transition.
            outgoingGain = cos(exit * PI / 2).toFloat(),
            incomingGain = kotlin.math.sin(rise * PI / 2).toFloat(),
            outgoingHighPassHz = (OPEN_HZ * ratio.pow(swap)).toFloat(),
            incomingHighPassHz = (OPEN_HZ * ratio.pow(1 - swap)).toFloat(),
            done = b >= SWAP_BEAT + EXIT_BEATS,
        )
    }

    /**
     * Where the mix sits: it ends on the outgoing track's last phrase line (last chorus end, else
     * music end) and starts [BARS] bars before it, on a bar line; the incoming track starts on one of
     * its own bar lines, placed so its intro ends where the mix does when it has a quieter intro.
     *
     * @return null when either track has no usable bar grid, or the outgoing one is too short.
     */
    fun plan(
        outgoing: TrackStructure,
        incoming: TrackStructure,
    ): TransitionPlan? {
        val outBars = outgoing.downbeatsMs
        val inBars = incoming.downbeatsMs.filter { it >= incoming.firstSoundMs - incoming.beatMs.toLong() }
        if (outBars.size <= BARS || inBars.isEmpty() || outgoing.beatMs <= 0 || incoming.beatMs <= 0) return null

        val wantedEnd = outgoing.lastChorusEndMs ?: outgoing.musicEndMs
        val endIdx = outBars.indices.minByOrNull { abs(outBars[it] - wantedEnd) } ?: return null
        val startIdx = (endIdx - BARS).takeIf { it >= 0 } ?: return null
        val start = outBars[startIdx]
        if (start <= outgoing.firstSoundMs) return null
        // The mix lasts BEATS of the outgoing tempo; the incoming track plays at its matched rate,
        // so it covers exactly BARS of its own bars in that time.
        val durationMs = (BEATS * outgoing.beatMs).toLong()

        val incomingStart =
            incoming.introEndMs
                ?.let { introEnd -> introEnd - (BEATS * incoming.beatMs).toLong() }
                ?.takeIf { it > 0 }
                ?.let { wanted -> inBars.minByOrNull { abs(it - wanted) } }
                ?: inBars.first()

        return TransitionPlan(
            outgoingStartMs = start,
            outgoingEndMs = start + durationMs,
            durationMs = durationMs,
            incomingStartMs = incomingStart.coerceAtLeast(0),
        )
    }
}
