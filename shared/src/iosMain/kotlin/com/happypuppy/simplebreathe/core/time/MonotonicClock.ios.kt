package com.happypuppy.simplebreathe.core.time

import platform.Foundation.NSProcessInfo

actual class SystemMonotonicClock actual constructor() : MonotonicClock {
    override fun elapsedRealtimeMs(): Long =
        (NSProcessInfo.processInfo.systemUptime * 1000.0).toLong()
}
