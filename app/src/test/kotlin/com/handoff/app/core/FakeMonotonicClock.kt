package com.handoff.app.core

import com.handoff.app.core.timer.MonotonicClock

class FakeMonotonicClock(
    private var nowMs: Long = 10_000L,
) : MonotonicClock {
    override fun elapsedRealtimeMs(): Long = nowMs
    override fun elapsedRealtimeNanos(): Long = nowMs * 1_000_000L

    fun advanceBy(deltaMs: Long) {
        require(deltaMs >= 0L)
        nowMs += deltaMs
    }
}
