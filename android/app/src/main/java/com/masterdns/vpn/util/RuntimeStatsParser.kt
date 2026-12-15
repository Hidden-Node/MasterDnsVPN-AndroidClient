package com.masterdns.vpn.util

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.util.Locale

enum class ResolverStatus {
    ACTIVE,
    STANDBY
}

data class ResolverRuntimeItem(
    val key: String,
    val resolver: String,
    val domain: String,
    val sent: Long = 0L,
    val acked: Long = 0L,
    val lost: Long = 0L,
    val lossPercent: Double = 0.0,
    val avgRttMs: Long = -1L,
    val speed: String = "n/a",
    val speedEstimated: Boolean = false,
    val score: Double = 0.0,
    val hasScore: Boolean = false,
    val tier: String = "Poor",
    val activeStreams: Int = 0,
    val status: ResolverStatus = ResolverStatus.ACTIVE,
    val uploadMtu: Int = 0,
    val downloadMtu: Int = 0
)

data class RuntimeSnapshot(
    val running: Boolean = false,
    val sessionReady: Boolean = false,
    val activeCount: Int = 0,
    val standbyCount: Int = 0,
    val totalCount: Int = 0,
    val syncedUploadMtu: Int = 0,
    val syncedDownloadMtu: Int = 0,
    val configuredPaths: Int = 0,
    val completedAttempts: Int = 0,
    val remainingUntested: Int = 0,
    val distinctQualified: Int = 0,
    val firstPassComplete: Boolean = false,
    val totalSent: Long = 0L,
    val totalAcked: Long = 0L,
    val totalLost: Long = 0L,
    val overallLossPct: Double = 0.0,
    val activeStreams: Int = 0,
    val resolvers: List<ResolverRuntimeItem> = emptyList()
)

object RuntimeStatsParser {

    fun parse(json: String?): RuntimeSnapshot? {
        if (json.isNullOrBlank()) return null
        return runCatching {
            val root = JsonParser.parseString(json)
            if (!root.isJsonObject) return null
            val obj = root.asJsonObject
            val resolvers = mutableListOf<ResolverRuntimeItem>()
            val resolversEl = obj.get("resolvers")
            if (resolversEl != null && resolversEl.isJsonArray) {
                for (el in resolversEl.asJsonArray) {
                    if (el.isJsonObject) {
                        parseResolverItem(el.asJsonObject)?.let { resolvers.add(it) }
                    }
                }
            }
            RuntimeSnapshot(
                running = obj.boolOr("running", false),
                sessionReady = obj.boolOr("sessionReady", false),
                activeCount = obj.intOr("activeCount", 0),
                standbyCount = obj.intOr("standbyCount", 0),
                totalCount = obj.intOr("totalCount", 0),
                syncedUploadMtu = obj.intOr("syncedUploadMtu", 0),
                syncedDownloadMtu = obj.intOr("syncedDownloadMtu", 0),
                configuredPaths = obj.intOr("configuredPaths", 0),
                completedAttempts = obj.intOr("completedAttempts", 0),
                remainingUntested = obj.intOr("remainingUntested", 0),
                distinctQualified = obj.intOr("distinctQualified", 0),
                firstPassComplete = obj.boolOr("firstPassComplete", false),
                totalSent = obj.longOr("totalSent", 0L),
                totalAcked = obj.longOr("totalAcked", 0L),
                totalLost = obj.longOr("totalLost", 0L),
                overallLossPct = obj.doubleOr("overallLossPct", 0.0),
                activeStreams = obj.intOr("activeStreams", 0),
                resolvers = resolvers
            )
        }.getOrNull()
    }

    private fun parseResolverItem(obj: JsonObject): ResolverRuntimeItem? {
        val resolver = obj.strOr("resolver", "").trim()
        if (resolver.isEmpty()) return null
        val statusRaw = obj.strOr("status", "ACTIVE")
        val status = if (statusRaw.equals("STANDBY", ignoreCase = true)) {
            ResolverStatus.STANDBY
        } else {
            ResolverStatus.ACTIVE
        }
        val key = obj.strOr("key", "").ifBlank { "$resolver|${obj.strOr("domain", "")}" }
        return ResolverRuntimeItem(
            key = key,
            resolver = resolver,
            domain = obj.strOr("domain", ""),
            sent = obj.longOr("sent", 0L),
            acked = obj.longOr("acked", 0L),
            lost = obj.longOr("lost", 0L),
            lossPercent = obj.doubleOr("lossPercent", 0.0),
            avgRttMs = obj.longOr("avgRttMs", -1L),
            speed = obj.strOr("speed", "n/a").ifBlank { "n/a" },
            speedEstimated = obj.boolOr("speedEstimated", false),
            score = obj.doubleOr("score", 0.0),
            hasScore = obj.boolOr("hasScore", false),
            tier = obj.strOr("tier", "Poor").ifBlank { "Poor" },
            activeStreams = obj.intOr("activeStreams", 0),
            status = status,
            uploadMtu = obj.intOr("uploadMtu", 0),
            downloadMtu = obj.intOr("downloadMtu", 0)
        )
    }

    fun formatRtt(avgRttMs: Long): String = when {
        avgRttMs < 0L -> "n/a"
        avgRttMs == 0L -> "<1ms"
        avgRttMs < 1000L -> "${avgRttMs}ms"
        else -> String.format(Locale.US, "%.2fs", avgRttMs / 1000.0)
    }

    fun formatLossPercent(lossPercent: Double): String {
        val clamped = if (lossPercent.isNaN() || lossPercent.isInfinite()) 0.0 else lossPercent.coerceIn(0.0, 100.0)
        return String.format(Locale.US, "%.1f%%", clamped)
    }

    fun formatScore(item: ResolverRuntimeItem): String {
        if (!item.hasScore || item.score.isNaN() || item.score.isInfinite()) return "n/a"
        return String.format(Locale.US, "%.1f", item.score)
    }

    fun formatSpeed(item: ResolverRuntimeItem): String {
        if (item.speed == "n/a") return "n/a"
        return if (item.speedEstimated) "${item.speed} (est)" else item.speed
    }

    private fun JsonObject.strOr(name: String, fallback: String): String =
        getPrimitive(name)?.asString ?: fallback

    private fun JsonObject.intOr(name: String, fallback: Int): Int =
        runCatching { getPrimitive(name)?.asInt }.getOrNull() ?: fallback

    private fun JsonObject.longOr(name: String, fallback: Long): Long =
        runCatching { getPrimitive(name)?.asLong }.getOrNull() ?: fallback

    private fun JsonObject.doubleOr(name: String, fallback: Double): Double =
        runCatching { getPrimitive(name)?.asDouble }.getOrNull() ?: fallback

    private fun JsonObject.boolOr(name: String, fallback: Boolean): Boolean =
        runCatching { getPrimitive(name)?.asBoolean }.getOrNull() ?: fallback

    private fun JsonObject.getPrimitive(name: String): JsonElement? {
        val el = get(name) ?: return null
        return if (el.isJsonPrimitive) el else null
    }
}
