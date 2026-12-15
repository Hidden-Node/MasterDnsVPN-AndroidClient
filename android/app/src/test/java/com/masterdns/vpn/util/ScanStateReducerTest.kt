package com.masterdns.vpn.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanStateReducerTest {

    private val empty = ScanStateBundle()

    @Test
    fun emptyLineReturnsPrevUnchanged() {
        val result = ScanStateReducer.reduce(empty, "")
        assertEquals(empty, result)
    }

    @Test
    fun nonMatchingLineReturnsPrevUnchanged() {
        val result = ScanStateReducer.reduce(empty, "INFO: foo bar baz")
        assertEquals(empty, result)
    }

    @Test
    fun indexedProgressUpdatesScanTotalFromCore() {
        val result = ScanStateReducer.reduce(empty, "scan progress: 12/50")
        assertEquals(50, result.scanStatus.scanTotalFromCore)
    }

    @Test
    fun indexedProgressWithNonNumericTotalLeavesPrevUnchanged() {
        val result = ScanStateReducer.reduce(empty, "scan progress: 12/abc")
        assertEquals(empty, result)
    }

    @Test
    fun scanTotalsAcceptedPopulatesAcceptedDecision() {
        val result = ScanStateReducer.reduce(
            empty,
            "✅ Accepted (3/50): example.com via 8.8.8.8:53 | upload=200 | download=4000 | totals: valid=2, rejected=1"
        )
        assertEquals("8.8.8.8:53", result.scanStatus.lastResolver)
        assertEquals(2, result.scanStatus.validCount)
        assertEquals(1, result.scanStatus.rejectedCount)
        assertEquals(50, result.scanStatus.scanTotalFromCore)
        assertEquals("Accepted", result.scanStatus.lastDecision)
        assertTrue(result.scanStatus.scanning)
    }

    @Test
    fun scanTotalsRejectedPopulatesRejectedDecision() {
        val result = ScanStateReducer.reduce(
            empty,
            "❌ Rejected (3/50): example.com via 8.8.8.8:53 | reason=TIMEOUT | totals: valid=2, rejected=1"
        )
        assertEquals("Rejected", result.scanStatus.lastDecision)
        assertEquals(50, result.scanStatus.scanTotalFromCore)
        assertTrue(result.scanStatus.scanning)
    }

    @Test
    fun testingMtuSizesSetsScanningTrue() {
        val result = ScanStateReducer.reduce(empty, "INFO Testing MTU sizes for all resolver-domain pairs (parallel=32)...")
        assertTrue(result.scanStatus.scanning)
    }

    @Test
    fun mtuTestingCompletedSetsScanningFalse() {
        val prev = ScanStateBundle(scanStatus = VpnManager.ScanStatus(scanning = true))
        val result = ScanStateReducer.reduce(prev, "MTU Testing Completed!")
        assertEquals(false, result.scanStatus.scanning)
    }

    @Test
    fun sessionInitializedSetsScanningFalse() {
        val prev = ScanStateBundle(scanStatus = VpnManager.ScanStatus(scanning = true))
        val result = ScanStateReducer.reduce(prev, "✅ Session Initialized Successfully (ID: 42)")
        assertEquals(false, result.scanStatus.scanning)
    }

    @Test
    fun sessionInitBackoffSetsConnectionWarning() {
        val result = ScanStateReducer.reduce(empty, "Session init retry backoff: 1.5s")
        assertEquals("Session init retry backoff: 1.5s", result.connectionWarning)
    }

    @Test
    fun syncedMtuUpdatesBothFields() {
        val result = ScanStateReducer.reduce(
            empty,
            "[MTU RESULTS] Selected Synced Upload MTU: 200 | Selected Synced Download MTU: 4000"
        )
        assertEquals(200, result.scanStatus.syncedUploadMtu)
        assertEquals(4000, result.scanStatus.syncedDownloadMtu)
    }

    @Test
    fun guardPlainChattyCoreOutputReturnsPrevUnchanged() {
        val prev = ScanStateBundle()
        assertEquals(prev, ScanStateReducer.reduce(prev, "INFO: heartbeat tick ok"))
        assertEquals(prev, ScanStateReducer.reduce(prev, "DEBUG dns query succeeded"))
        assertEquals(prev, ScanStateReducer.reduce(prev, "INFO upstream endpoint ready"))
    }

    @Test
    fun guardMtuNoiseWithoutPatternReturnsPrevUnchanged() {
        val prev = ScanStateBundle()
        val result = ScanStateReducer.reduce(prev, "INFO MTU probe size 1234 bytes done")
        assertEquals(prev, result)
    }

    @Test
    fun guardSlashNoiseWithoutProgressReturnsPrevUnchanged() {
        val prev = ScanStateBundle()
        val result = ScanStateReducer.reduce(prev, "INFO a/b experiment enabled")
        assertEquals(prev, result)
    }
}
