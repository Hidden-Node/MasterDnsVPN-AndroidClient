package com.masterdns.vpn.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuntimeStatsParserTest {

    @Test
    fun parseBlankOrInvalidReturnsNull() {
        assertNull(RuntimeStatsParser.parse(null))
        assertNull(RuntimeStatsParser.parse(""))
        assertNull(RuntimeStatsParser.parse("not-json"))
        assertNull(RuntimeStatsParser.parse("[]"))
    }

    @Test
    fun parseFullCoreSnapshotExtractsAllFields() {
        val json = """
            {
              "running": true,
              "sessionReady": true,
              "activeCount": 1,
              "standbyCount": 1,
              "totalCount": 50,
              "syncedUploadMtu": 200,
              "syncedDownloadMtu": 4000,
              "configuredPaths": 50,
              "completedAttempts": 12,
              "remainingUntested": 38,
              "distinctQualified": 2,
              "firstPassComplete": false,
              "totalSent": 1000,
              "totalAcked": 900,
              "totalLost": 95,
              "overallLossPct": 9.5,
              "activeStreams": 8,
              "resolvers": [
                {
                  "key": "188.213.65.54:53|b.registaa.online",
                  "resolver": "188.213.65.54:53",
                  "domain": "b.registaa.online",
                  "sent": 995,
                  "acked": 291,
                  "lost": 95,
                  "lossPercent": 9.5,
                  "avgRttMs": 5981,
                  "speed": "21.9 KB/s",
                  "speedEstimated": false,
                  "score": 1.6,
                  "hasScore": true,
                  "tier": "Poor",
                  "activeStreams": 8,
                  "status": "ACTIVE",
                  "uploadMtu": 200,
                  "downloadMtu": 4000
                },
                {
                  "key": "1.1.1.1:53|b.registaa.online",
                  "resolver": "1.1.1.1:53",
                  "domain": "b.registaa.online",
                  "sent": 5,
                  "acked": 5,
                  "lost": 0,
                  "lossPercent": 0.0,
                  "avgRttMs": 142,
                  "speed": "85.4 KB/s",
                  "speedEstimated": true,
                  "score": 16.2,
                  "hasScore": true,
                  "tier": "Excellent",
                  "activeStreams": 0,
                  "status": "STANDBY",
                  "uploadMtu": 200,
                  "downloadMtu": 4000
                }
              ]
            }
        """.trimIndent()

        val snap = RuntimeStatsParser.parse(json)
        assertNotNull(snap)
        snap!!
        assertTrue(snap.running)
        assertTrue(snap.sessionReady)
        assertEquals(1, snap.activeCount)
        assertEquals(1, snap.standbyCount)
        assertEquals(50, snap.configuredPaths)
        assertEquals(12, snap.completedAttempts)
        assertEquals(38, snap.remainingUntested)
        assertFalse(snap.firstPassComplete)
        assertEquals(200, snap.syncedUploadMtu)
        assertEquals(4000, snap.syncedDownloadMtu)
        assertEquals(8, snap.activeStreams)
        assertEquals(2, snap.resolvers.size)

        val active = snap.resolvers[0]
        assertEquals("188.213.65.54:53", active.resolver)
        assertEquals("b.registaa.online", active.domain)
        assertEquals(ResolverStatus.ACTIVE, active.status)
        assertEquals("5.98s", RuntimeStatsParser.formatRtt(active.avgRttMs))
        assertEquals("9.5%", RuntimeStatsParser.formatLossPercent(active.lossPercent))
        assertEquals("21.9 KB/s", RuntimeStatsParser.formatSpeed(active))
        assertEquals("1.6", RuntimeStatsParser.formatScore(active))

        val standby = snap.resolvers[1]
        assertEquals(ResolverStatus.STANDBY, standby.status)
        assertEquals("142ms", RuntimeStatsParser.formatRtt(standby.avgRttMs))
        assertEquals("85.4 KB/s (est)", RuntimeStatsParser.formatSpeed(standby))
        assertEquals("16.2", RuntimeStatsParser.formatScore(standby))
    }

    @Test
    fun formatRttHandlesEdgeCases() {
        assertEquals("n/a", RuntimeStatsParser.formatRtt(-1L))
        assertEquals("<1ms", RuntimeStatsParser.formatRtt(0L))
        assertEquals("45ms", RuntimeStatsParser.formatRtt(45L))
        assertEquals("1.25s", RuntimeStatsParser.formatRtt(1250L))
    }

    @Test
    fun vpnManagerApplyRuntimeSnapshotUpdatesActiveListAndScanStatus() {
        val snap = RuntimeSnapshot(
            running = true,
            sessionReady = true,
            activeCount = 2,
            standbyCount = 1,
            syncedUploadMtu = 180,
            syncedDownloadMtu = 3200,
            configuredPaths = 40,
            completedAttempts = 20,
            remainingUntested = 20,
            firstPassComplete = false,
            resolvers = listOf(
                ResolverRuntimeItem(key = "k1", resolver = "8.8.8.8:53", domain = "a.test", status = ResolverStatus.ACTIVE),
                ResolverRuntimeItem(key = "k2", resolver = "8.8.8.8:53", domain = "b.test", status = ResolverStatus.ACTIVE),
                ResolverRuntimeItem(key = "k3", resolver = "1.1.1.1:53", domain = "a.test", status = ResolverStatus.STANDBY)
            )
        )

        VpnManager.applyRuntimeSnapshot(snap)

        assertEquals(snap, VpnManager.runtimeSnapshot.value)
        assertEquals(listOf("8.8.8.8:53"), VpnManager.activeResolvers.value)
        assertEquals(2, VpnManager.scanStatus.value.activeResolvers)
        assertEquals(180, VpnManager.scanStatus.value.syncedUploadMtu)
        assertEquals(3200, VpnManager.scanStatus.value.syncedDownloadMtu)
        assertEquals(40, VpnManager.scanStatus.value.scanTotalFromCore)
    }
}
