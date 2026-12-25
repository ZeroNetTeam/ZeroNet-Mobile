package com.zeronet.mobile.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryPolicyTest {

    @Test
    fun `nextNapMs stays at 1s while interactive or traffic or sessions exist`() {
        assertEquals(1_000L, BatteryPolicy.nextNapMs(interactive = true, activeBytes = false, activeSessions = 0, idleStreak = 10))
        assertEquals(1_000L, BatteryPolicy.nextNapMs(interactive = false, activeBytes = true, activeSessions = 0, idleStreak = 10))
        assertEquals(1_000L, BatteryPolicy.nextNapMs(interactive = false, activeBytes = false, activeSessions = 2, idleStreak = 10))
    }

    @Test
    fun `nextNapMs steps up smoothly when screen-off and idle`() {
        assertEquals(5_000L, BatteryPolicy.nextNapMs(interactive = false, activeBytes = false, activeSessions = 0, idleStreak = 0))
        assertEquals(5_000L, BatteryPolicy.nextNapMs(interactive = false, activeBytes = false, activeSessions = 0, idleStreak = 2))
        assertEquals(15_000L, BatteryPolicy.nextNapMs(interactive = false, activeBytes = false, activeSessions = 0, idleStreak = 3))
        assertEquals(15_000L, BatteryPolicy.nextNapMs(interactive = false, activeBytes = false, activeSessions = 0, idleStreak = 5))
        assertEquals(30_000L, BatteryPolicy.nextNapMs(interactive = false, activeBytes = false, activeSessions = 0, idleStreak = 6))
        assertEquals(30_000L, BatteryPolicy.nextNapMs(interactive = false, activeBytes = false, activeSessions = 0, idleStreak = 50))
    }

    @Test
    fun `healthIntervalMs extends to 5m only after 2m screen-off idle`() {
        assertEquals(45_000L, BatteryPolicy.healthIntervalMs(interactive = true, idleDurationMs = 500_000L))
        assertEquals(45_000L, BatteryPolicy.healthIntervalMs(interactive = false, idleDurationMs = 119_999L))
        assertEquals(300_000L, BatteryPolicy.healthIntervalMs(interactive = false, idleDurationMs = 120_000L))
    }

    @Test
    fun `shouldEmitStats avoids headless idle allocations`() {
        assertFalse(BatteryPolicy.shouldEmitStats(interactive = false, uiClients = 0, activeBytes = false))
        assertTrue(BatteryPolicy.shouldEmitStats(interactive = true, uiClients = 0, activeBytes = false))
        assertTrue(BatteryPolicy.shouldEmitStats(interactive = false, uiClients = 1, activeBytes = false))
        assertTrue(BatteryPolicy.shouldEmitStats(interactive = false, uiClients = 0, activeBytes = true))
    }
}
