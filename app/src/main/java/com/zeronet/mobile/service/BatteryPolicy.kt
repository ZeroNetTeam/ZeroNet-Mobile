package com.zeronet.mobile.service

/**
 * Adaptive polling and health-check intervals for the :vpn monitor loop.
 *
 * When the screen is on or traffic is moving, the monitor ticks once per second
 * so live UI charts and stall detection react immediately. When the screen is
 * off and no bytes move, it backs off smoothly to reduce wakeups and radio/CPU
 * usage without missing wakeups when the user unlocks the phone.
 */
object BatteryPolicy {
    const val ACTIVE_NAP_MS = 1_000L
    const val IDLE_NAP_TIER1_MS = 5_000L
    const val IDLE_NAP_TIER2_MS = 15_000L
    const val IDLE_NAP_TIER3_MS = 30_000L

    const val ACTIVE_HEALTH_INTERVAL_MS = 45_000L
    const val DEEP_IDLE_THRESHOLD_MS = 120_000L
    const val DEEP_IDLE_HEALTH_INTERVAL_MS = 300_000L

    fun nextNapMs(
        interactive: Boolean,
        activeBytes: Boolean,
        activeSessions: Int,
        idleStreak: Int,
    ): Long {
        if (interactive || activeBytes || activeSessions > 0) {
            return ACTIVE_NAP_MS
        }
        return when {
            idleStreak <= 2 -> IDLE_NAP_TIER1_MS
            idleStreak <= 5 -> IDLE_NAP_TIER2_MS
            else -> IDLE_NAP_TIER3_MS
        }
    }

    fun healthIntervalMs(interactive: Boolean, idleDurationMs: Long): Long {
        if (interactive || idleDurationMs < DEEP_IDLE_THRESHOLD_MS) {
            return ACTIVE_HEALTH_INTERVAL_MS
        }
        return DEEP_IDLE_HEALTH_INTERVAL_MS
    }

    fun shouldEmitStats(
        interactive: Boolean,
        uiClients: Int,
        activeBytes: Boolean,
    ): Boolean = interactive || uiClients > 0 || activeBytes
}
