package com.happypuppy.simplebreathe.core.time

import android.os.SystemClock

interface MonotonicClock {
    fun elapsedRealtimeMs(): Long
}

class SystemMonotonicClock : MonotonicClock {
    override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
}
