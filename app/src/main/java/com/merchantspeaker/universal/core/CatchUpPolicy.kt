package com.merchantspeaker.universal.core

object CatchUpPolicy {
    const val DEFAULT_CATCH_UP_WINDOW_MS = 15 * 60 * 1000L
    private const val HEARTBEAT_OVERLAP_MS = 60_000L

    fun shouldCatchUp(
        postTimeMs: Long,
        lastHeartbeatMs: Long,
        nowMs: Long,
        catchUpWindowMs: Long = DEFAULT_CATCH_UP_WINDOW_MS
    ): Boolean {
        if (lastHeartbeatMs <= 0L) {
            return false
        }
        val ageMs = nowMs - postTimeMs
        if (ageMs < 0L || ageMs > catchUpWindowMs) {
            return false
        }
        return postTimeMs >= (lastHeartbeatMs - HEARTBEAT_OVERLAP_MS)
    }
}
