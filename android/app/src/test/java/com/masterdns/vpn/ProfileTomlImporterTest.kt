package com.masterdns.vpn

import com.masterdns.vpn.util.parseAdvancedJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileTomlImporterTest {
    @Test
    fun parses_simpleKeyValuePair() {
        val out = ProfileTomlImporter.parseTomlValues("ENCRYPTION_KEY = \"abc\"")
        assertEquals("abc", out["ENCRYPTION_KEY"])
    }

    @Test
    fun parses_domainsArray() {
        val out = ProfileTomlImporter.parseTomlValues("DOMAINS = [\"a.com\", \"b.com\"]")
        assertEquals("a.com, b.com", out["DOMAINS"])
    }

    @Test
    fun parses_multilineDomainsArray() {
        val out = ProfileTomlImporter.parseTomlValues(
            """
            DOMAINS = [
                "a.com", # first
                'b.com'
            ]
            """.trimIndent()
        )
        assertEquals("a.com, b.com", out["DOMAINS"])
    }

    @Test
    fun strips_commentsAfterHash() {
        val out = ProfileTomlImporter.parseTomlValues("ENCRYPTION_KEY = \"abc\" # trailing")
        assertEquals("abc", out["ENCRYPTION_KEY"])
    }

    @Test
    fun preserves_hashInsideQuotedValue() {
        val out = ProfileTomlImporter.parseTomlValues("ENCRYPTION_KEY = \"abc#123\" # trailing")
        assertEquals("abc#123", out["ENCRYPTION_KEY"])
    }

    @Test
    fun skips_blankAndCommentOnlyLines() {
        val out = ProfileTomlImporter.parseTomlValues(
            """

            # full comment
            ENCRYPTION_KEY = "x"
            """.trimIndent()
        )
        assertEquals("x", out["ENCRYPTION_KEY"])
        assertFalse(out.containsKey(""))
    }

    @Test
    fun rejects_valuesWithEmbeddedControlChar() {
        val malicious = "ENCRYPTION_KEY = \"x\u0007y\""
        val out = ProfileTomlImporter.parseTomlValues(malicious)
        assertFalse("expected ENCRYPTION_KEY to be rejected", out.containsKey("ENCRYPTION_KEY"))
    }

    @Test
    fun rejects_valuesExceedingMaxLength() {
        val longValue = "x".repeat(ProfileTomlImporter.MAX_VALUE_LENGTH + 1)
        val out = ProfileTomlImporter.parseTomlValues("ENCRYPTION_KEY = \"$longValue\"")
        assertFalse(out.containsKey("ENCRYPTION_KEY"))
    }

    @Test
    fun accepts_valuesAtMaxLength() {
        val exactLength = "x".repeat(ProfileTomlImporter.MAX_VALUE_LENGTH)
        val out = ProfileTomlImporter.parseTomlValues("ENCRYPTION_KEY = \"$exactLength\"")
        assertEquals(exactLength, out["ENCRYPTION_KEY"])
    }

    @Test
    fun parseProfile_extractsAllTopLevelAndAdvancedSettings() {
        val sampleToml = """
            DOMAINS = ["b.registaa.online"]
            DATA_ENCRYPTION_METHOD = 1
            ENCRYPTION_KEY = "58f7f5e88df29d127617210a64a60c6f"
            PROTOCOL_TYPE = "SOCKS5"
            LISTEN_IP = "0.0.0.0"
            LISTEN_PORT = 1080
            LOCAL_DNS_PORT = 53
            RESOLVER_BALANCING_STRATEGY = 3
            PACKET_DUPLICATION_COUNT = 4
            SETUP_PACKET_DUPLICATION_COUNT = 5
            AUTO_REMOVE_LOW_MTU_SERVERS = true
            MIN_UPLOAD_MTU = 38
            MIN_DOWNLOAD_MTU = 200
            MAX_UPLOAD_MTU = 38
            MAX_DOWNLOAD_MTU = 200
            MTU_TEST_PARALLELISM = 100
            MTU_REACTIVE_ADDED_SERVER_LOG_FORMAT = "Resolver {IP} ({DOMAIN}) reactive"
            AUTO_SAVE_RANKED_RESOLVERS = false
            MICRO_BURST_TEST_ENABLED = false
            MICRO_BURST_PACKET_COUNT = 8
            MICRO_BURST_PARALLELISM = 12
            MAX_ACTIVE_RESOLVERS = 20
            MAX_BURST_LOSS_RATIO = 0.15
            MIN_BURST_THROUGHPUT_KBPS = 25.0
            RECHECK_BURST_TEST_ENABLED = false
            RECHECK_BURST_PACKET_COUNT = 6
            RUNTIME_STATS_INTERVAL_SECONDS = 30.0
            ARQ_WINDOW_SIZE = 1000
            LOG_LEVEL = "DEBUG"
        """.trimIndent()

        val parsed = ProfileTomlImporter.parseProfile("sample.toml", sampleToml)
        assertNotNull(parsed)
        parsed!!

        assertEquals(listOf("b.registaa.online"), parsed.domainList)
        assertEquals("sample.toml", parsed.profile.name)
        assertEquals("58f7f5e88df29d127617210a64a60c6f", parsed.profile.encryptionKey)
        assertEquals(1, parsed.profile.encryptionMethod)
        assertEquals("SOCKS5", parsed.profile.protocolType)
        assertEquals(1080, parsed.profile.listenPort)
        assertEquals(3, parsed.profile.resolverBalancingStrategy)
        assertEquals(4, parsed.profile.packetDuplicationCount)
        assertEquals(5, parsed.profile.setupPacketDuplicationCount)
        assertEquals("DEBUG", parsed.profile.logLevel)
        assertTrue("expected extra settings count > 20", parsed.importedExtraSettingsCount > 20)

        val adv = parseAdvancedJson(parsed.profile.advancedJson)
        assertEquals("0.0.0.0", adv["LISTEN_IP"])
        assertEquals("53", adv["LOCAL_DNS_PORT"])
        assertEquals("true", adv["AUTO_REMOVE_LOW_MTU_SERVERS"])
        assertEquals("38", adv["MAX_UPLOAD_MTU"])
        assertEquals("200", adv["MAX_DOWNLOAD_MTU"])
        assertEquals("100", adv["MTU_TEST_PARALLELISM"])
        assertEquals("Resolver {IP} ({DOMAIN}) reactive", adv["MTU_REACTIVE_ADDED_SERVER_LOG_FORMAT"])
        assertEquals("false", adv["AUTO_SAVE_RANKED_RESOLVERS"])
        assertEquals("false", adv["MICRO_BURST_TEST_ENABLED"])
        assertEquals("8", adv["MICRO_BURST_PACKET_COUNT"])
        assertEquals("12", adv["MICRO_BURST_PARALLELISM"])
        assertEquals("20", adv["MAX_ACTIVE_RESOLVERS"])
        assertEquals("0.15", adv["MAX_BURST_LOSS_RATIO"])
        assertEquals("25.0", adv["MIN_BURST_THROUGHPUT_KBPS"])
        assertEquals("false", adv["RECHECK_BURST_TEST_ENABLED"])
        assertEquals("6", adv["RECHECK_BURST_PACKET_COUNT"])
        assertEquals("30.0", adv["RUNTIME_STATS_INTERVAL_SECONDS"])
        assertEquals("1000", adv["ARQ_WINDOW_SIZE"])
    }

    @Test
    fun parseProfile_usesCurrentDefaultsWhenOptionalKeysOmitted() {
        val minimal = """
            DOMAINS = ["example.com"]
            ENCRYPTION_KEY = "secret"
        """.trimIndent()

        val parsed = ProfileTomlImporter.parseProfile("minimal.toml", minimal)
        assertNotNull(parsed)
        parsed!!

        assertEquals(9, parsed.profile.resolverBalancingStrategy)
        assertEquals(3, parsed.profile.packetDuplicationCount)
        assertEquals(4, parsed.profile.setupPacketDuplicationCount)
        assertEquals(0, parsed.importedExtraSettingsCount)
    }
}
