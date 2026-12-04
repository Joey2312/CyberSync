package com.maxrave.simpmusic.utils

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.concurrent.Volatile
import kotlin.time.Clock

/**
 * Closes the app after [IDLE_LIMIT_MS] with nothing playing and nobody touching it. Started by each
 * platform's entry point (not by a screen), so it keeps counting while the app sits in the
 * background with its window or activity gone.
 */
object IdleShutdown {
    const val IDLE_LIMIT_MS = 30 * 60 * 1000L

    /** DataStore keys; absent means on for both. */
    const val ENABLED_KEY = "cybersync_idle_shutdown"
    const val BACKUP_ON_CLOSE_KEY = "cybersync_backup_on_close"
    private const val CHECK_EVERY_MS = 60 * 1000L

    @Volatile
    private var lastActiveMs = nowMs()

    @Volatile
    var enabled: Boolean = true

    private var job: Job? = null

    /** Any tap, key or scroll in the app. */
    fun touch() {
        lastActiveMs = nowMs()
    }

    /** Whether [now] is past the limit since [lastActive]; split out so it can be checked without a clock. */
    fun isIdle(
        lastActive: Long,
        now: Long,
        playing: Boolean,
    ): Boolean = !playing && now - lastActive >= IDLE_LIMIT_MS

    /**
     * @param isPlaying read once a minute; playing counts as use.
     * @param shutdown runs once, on [scope]: back up, release the player, end the process.
     */
    fun start(
        scope: CoroutineScope,
        isPlaying: () -> Boolean,
        shutdown: suspend () -> Unit,
    ) {
        if (job?.isActive == true) return
        touch()
        job =
            scope.launch {
                while (true) {
                    delay(CHECK_EVERY_MS)
                    val playing = runCatching(isPlaying).getOrDefault(true)
                    if (playing) touch()
                    if (enabled && isIdle(lastActiveMs, nowMs(), playing)) {
                        shutdown()
                        return@launch
                    }
                }
            }
    }

    private fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()
}
