package com.zeronet.mobile.ui.v2rayng

import com.zeronet.mobile.model.Server
import org.junit.Assert.assertEquals
import org.junit.Test

class V2RayNgModelTest {
    private val s1 = Server("k1", "vless://a", "Alpha DE", "vless", "tcp", "reality", "de.example", 443, "DE", "sub:s1", delayMs = 120, lastTestedAt = 100L)
    private val s2 = Server("k2", "vmess://b", "Beta NL", "vmess", "ws", "tls", "nl.example", 8443, "NL", Server.SOURCE_USER, delayMs = 450, lastTestedAt = 100L)
    private val s3 = Server("k3", "trojan://c", "Gamma US", "trojan", "xhttp", "tls", "us.example", 443, "US", "feed:crowd", delayMs = -1, lastTestedAt = 0L)
    private val s4 = Server("k4", "ss://d", "Delta Dead", "ss", "tcp", "none", "dead.example", 8388, "FR", "sub:s2", delayMs = -1, lastTestedAt = 100L, excluded = true)

    private val all = listOf(s1, s2, s3, s4)

    @Test
    fun `filters by group accurately`() {
        assertEquals(listOf(s1, s2, s3, s4), V2RayNgModel.filterAndSort(all, V2RayNgGroup.All, "", V2RayNgSort.Default))
        assertEquals(listOf(s1, s2), V2RayNgModel.filterAndSort(all, V2RayNgGroup.Fastest, "", V2RayNgSort.Default))
        assertEquals(listOf(s1, s2, s4), V2RayNgModel.filterAndSort(all, V2RayNgGroup.Mine, "", V2RayNgSort.Default))
        assertEquals(listOf(s1), V2RayNgModel.filterAndSort(all, V2RayNgGroup.Sub("s1", "Sub 1"), "", V2RayNgSort.Default))
    }

    @Test
    fun `search matches name, host, protocol, and country`() {
        assertEquals(listOf(s2), V2RayNgModel.filterAndSort(all, V2RayNgGroup.All, "vmess", V2RayNgSort.Default))
        assertEquals(listOf(s3), V2RayNgModel.filterAndSort(all, V2RayNgGroup.All, "us.example", V2RayNgSort.Default))
        assertEquals(listOf(s4), V2RayNgModel.filterAndSort(all, V2RayNgGroup.All, "fr", V2RayNgSort.Default))
    }

    @Test
    fun `sort orders tested delays first and names alphabetically`() {
        val byDelay = V2RayNgModel.filterAndSort(listOf(s3, s2, s1), V2RayNgGroup.All, "", V2RayNgSort.DelayAsc)
        assertEquals(listOf(s1, s2, s3), byDelay)

        val byName = V2RayNgModel.filterAndSort(listOf(s3, s1, s2), V2RayNgGroup.All, "", V2RayNgSort.NameAsc)
        assertEquals(listOf(s1, s2, s3), byName)
    }

    @Test
    fun `delay tier and protocol tags map accurately`() {
        assertEquals(DelayTier.Good, V2RayNgModel.delayTier(s1))
        assertEquals(DelayTier.Fair, V2RayNgModel.delayTier(s2))
        assertEquals(DelayTier.Untested, V2RayNgModel.delayTier(s3))
        assertEquals(DelayTier.Bad, V2RayNgModel.delayTier(s4))
        assertEquals(DelayTier.Slow, V2RayNgModel.delayTier(s1.copy(delayMs = 900)))

        assertEquals("VLESS", V2RayNgModel.protocolTag(s1))
        assertEquals("VMESS", V2RayNgModel.protocolTag(s2))
        assertEquals("TROJAN", V2RayNgModel.protocolTag(s3))
        assertEquals("SS", V2RayNgModel.protocolTag(s4))
        assertEquals("ws+tls", V2RayNgModel.transportSummary(s2))
    }
}
