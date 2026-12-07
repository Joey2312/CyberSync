package com.maxrave.simpmusic.utils

import com.maxrave.logger.Logger
import com.sun.jna.Library
import com.sun.jna.Native
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/**
 * Windows: while music plays, keep the PC out of sleep and Modern Standby (the screen may still turn
 * off). On a Modern Standby laptop, standby drops the network, so a streamed song stops at the next
 * buffer, and the audio stream's own wake request lapses in the gap between two tracks. Held for
 * [GRACE_MS] after playback stops so that gap is covered too.
 */
object KeepAwake {
    private const val GRACE_MS = 60_000L
    private const val ES_CONTINUOUS = 0x80000000.toInt()
    private const val ES_SYSTEM_REQUIRED = 0x00000001

    @Suppress("FunctionName")
    private interface Kernel32 : Library {
        fun SetThreadExecutionState(flags: Int): Int
    }

    fun start(
        scope: CoroutineScope,
        enabled: Flow<Boolean>,
        playing: Flow<Boolean>,
    ) {
        if (!System.getProperty("os.name", "").startsWith("Windows")) return
        val kernel32 = runCatching { Native.load("kernel32", Kernel32::class.java) }.getOrNull() ?: return
        // The request belongs to the thread that made it, so every call goes through this one thread.
        val owner = Executors.newSingleThreadExecutor { Thread(it, "KeepAwake").apply { isDaemon = true } }.asCoroutineDispatcher()
        scope.launch {
            combine(enabled, playing) { on, isPlaying -> on && isPlaying }
                .distinctUntilChanged()
                .collectLatest { hold ->
                    if (!hold) delay(GRACE_MS)
                    val flags = if (hold) ES_CONTINUOUS or ES_SYSTEM_REQUIRED else ES_CONTINUOUS
                    val previous = withContext(owner) { kernel32.SetThreadExecutionState(flags) }
                    Logger.i("KeepAwake", "hold=$hold ok=${previous != 0}")
                }
        }
    }
}
