package com.maxrave.simpmusic.ui.theme

import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.MarqueeDefaults
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.basicMarquee as foundationMarquee

/** Scrolling titles, except in e-ink, which cannot animate: there long titles are simply cut off. Imported in place of foundation's. */
fun Modifier.basicMarquee(
    iterations: Int = MarqueeDefaults.Iterations,
    animationMode: MarqueeAnimationMode = MarqueeAnimationMode.Immediately,
    repeatDelayMillis: Int = MarqueeDefaults.RepeatDelayMillis,
    initialDelayMillis: Int = if (animationMode == MarqueeAnimationMode.Immediately) repeatDelayMillis else 0,
    spacing: MarqueeSpacing = MarqueeDefaults.Spacing,
    velocity: Dp = MarqueeDefaults.Velocity,
): Modifier =
    if (CyberLook.still) {
        this
    } else {
        foundationMarquee(iterations, animationMode, repeatDelayMillis, initialDelayMillis, spacing, velocity)
    }
