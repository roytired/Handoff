package com.handoff.app.core.timer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.isActive

/**
 * Runs a 60-120fps frame loop via [withFrameNanos] anchored strictly to [MonotonicClock]
 * elapsedRealtime millisecond deltas so timers stay drift-free across frame drops.
 */
@Composable
fun FrameTickerEffect(
    running: Boolean,
    clock: MonotonicClock,
    onFrame: (deltaMs: Long, nowMs: Long) -> Unit,
) {
    val latestOnFrame by rememberUpdatedState(onFrame)
    LaunchedEffect(running, clock) {
        if (!running) return@LaunchedEffect
        var lastMs = clock.elapsedRealtimeMs()
        while (isActive) {
            withFrameNanos {
                val nowMs = clock.elapsedRealtimeMs()
                val deltaMs = (nowMs - lastMs).coerceAtLeast(0L)
                lastMs = nowMs
                if (deltaMs > 0L) {
                    latestOnFrame(deltaMs, nowMs)
                }
            }
        }
    }
}
