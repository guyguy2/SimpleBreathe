package com.happypuppy.simplebreathe.core.time

import android.os.SystemClock

actual class SystemMonotonicClock actual constructor() : MonotonicClock {
    override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
}
