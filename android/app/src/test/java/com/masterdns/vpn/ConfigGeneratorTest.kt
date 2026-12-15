package com.masterdns.vpn

import com.masterdns.vpn.data.local.ProfileEntity
import com.masterdns.vpn.util.ConfigGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class ConfigGeneratorTest {
    @Test
    fun escapeToml_plainStringKeptAsIs() {
        assertEquals("hello world", ConfigGenerator.escapeToml("hello world"))
    }

    @Test
    fun escapeToml_quoteIsEscaped() {
        assertEquals("a\\\"b", ConfigGenerator.escapeToml("a\"b"))
    }

    @Test
    fun escapeToml_backslashIsEscaped() {
        assertEquals("a\\\\b", ConfigGenerator.escapeToml("a\\b"))
    }

    @Test
    fun escapeToml_newlineIsEscaped() {
        // Plan 008 fix: newlines MUST be escaped so they do not inject new
        // top-level TOML keys when ConfigGenerator interpolates a value
        // (e.g. ENCRYPTION_KEY) into the generated config.
        assertEquals("a\\nb", ConfigGenerator.escapeToml("a\nb"))
    }

    @Test
    fun escapeToml_carriageReturnIsEscaped() {
        assertEquals("a\\rb", ConfigGenerator.escapeToml("a\rb"))
    }

    @Test
    fun escapeToml_tabIsEscaped() {
        assertEquals("a\\tb", ConfigGenerator.escapeToml("a\tb"))
    }

    @Test
    fun escapeToml_combinedEscapeOrderBackslashFirst() {
        // Backslash must be escaped FIRST so subsequent escapes don't
        // double-encode a real backslash.
        // Input: a"b\c\nd  Expected: a\"b\\c\nd
        assertEquals("a\\\"b\\\\c\\nd", ConfigGenerator.escapeToml("a\"b\\c\nd"))
    }

    @Test
    fun escapeToml_emptyString() {
        assertEquals("", ConfigGenerator.escapeToml(""))
    }

    @Test
    fun generateConfig_includesUpstream7198b45DefaultsAndNewKeys() {
        val profile = ProfileEntity(
            name = "Test",
            domains = """["v.example.com"]""",
            encryptionKey = "secret"
        )
        val toml = ConfigGenerator.generateConfig(profile)

        assertTrue(toml.contains("RESOLVER_BALANCING_STRATEGY = 9"))
        assertTrue(toml.contains("AUTO_SAVE_RANKED_RESOLVERS = true"))
        assertTrue(toml.contains("FD_CONTROL_UNIX_SOCKET = \"\""))
        assertTrue(toml.contains("AUTO_REMOVE_LOW_MTU_SERVERS = true"))
        assertTrue(toml.contains("MIN_DOWNLOAD_MTU = 200"))
        assertTrue(toml.contains("MAX_DOWNLOAD_MTU = 4000"))
        assertTrue(toml.contains("MTU_TEST_PARALLELISM = 32"))
        assertTrue(toml.contains("MICRO_BURST_TEST_ENABLED = true"))
        assertTrue(toml.contains("MICRO_BURST_PACKET_COUNT = 6"))
        assertTrue(toml.contains("MICRO_BURST_PARALLELISM = 8"))
        assertTrue(toml.contains("MAX_ACTIVE_RESOLVERS = 15"))
        assertTrue(toml.contains("MAX_BURST_LOSS_RATIO = 0.20"))
        assertTrue(toml.contains("MIN_BURST_THROUGHPUT_KBPS = 0.0"))
        assertTrue(toml.contains("RECHECK_BURST_TEST_ENABLED = true"))
        assertTrue(toml.contains("RECHECK_BURST_PACKET_COUNT = 4"))
        assertTrue(toml.contains("RUNTIME_STATS_INTERVAL_SECONDS = 60.0"))
        assertTrue(toml.contains("INTERACTIVE_STATS_ENABLED = false"))
        assertTrue(toml.contains("ARQ_WINDOW_SIZE = 1000"))
        assertTrue(toml.contains("ARQ_MAX_DATA_RETRIES = 126"))
        assertTrue(toml.contains("ARQ_DATA_NACK_MAX_GAP = 32"))
    }

    @Test
    fun syncResolversFile_preservesRankedBlockUntilProfileResolversChange() {
        val tempDir = createTempDirectory("mdv-resolvers-test").toFile()
        try {
            val profile = ProfileEntity(
                id = 42,
                name = "FastStart",
                domains = """["v.example.com"]""",
                resolvers = "1.1.1.1\n8.8.8.8"
            )
            // First write creates client_resolvers.txt
            assertTrue(ConfigGenerator.syncResolversFile(tempDir, profile))
            val resolversFile = File(tempDir, "client_resolvers.txt")

            // Simulate Go core persisting ranked header block
            val rankedContent = "# === AUTO-RANKED ===\n8.8.8.8\n1.1.1.1\n"
            resolversFile.writeText(rankedContent)

            // Reconnect with unchanged profile preserves Go core's ranked block
            assertFalse(ConfigGenerator.syncResolversFile(tempDir, profile))
            assertEquals(rankedContent, resolversFile.readText())

            // Editing profile resolvers triggers rewrite
            val editedProfile = profile.copy(resolvers = "1.1.1.1\n8.8.8.8\n9.9.9.9")
            assertTrue(ConfigGenerator.syncResolversFile(tempDir, editedProfile))
            assertTrue(resolversFile.readText().contains("9.9.9.9"))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
