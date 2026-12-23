package com.handoff.app.core.timer

import android.os.SystemClock

interface MonotonicClock {
    fun elapsedRealtimeMs(): Long
    fun elapsedRealtimeNanos(): Long
}

class SystemMonotonicClock : MonotonicClock {
    override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
    override fun elapsedRealtimeNanos(): Long = SystemClock.elapsedRealtimeNanos()
}
