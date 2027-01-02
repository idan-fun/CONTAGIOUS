package com.contagious.app.data

import android.content.Context
import com.contagious.app.model.AiPickEntry
import com.contagious.app.model.AiPicksEnvelope
import com.contagious.app.model.AiPicksMatcher
import com.contagious.app.model.Article
import com.contagious.app.specialty.ActiveSpecialty
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Disk-cached payload pairing the parsed [AiPicksEnvelope] with the local fetch timestamp.
 */
@Serializable
data class CachedAiPicks(
    val fetchedAtMs: Long = 0L,
    val envelope: AiPicksEnvelope = AiPicksEnvelope()
)

/**
 * Fetches and disk-caches the compact rolling 12-month AI Picks JSON payload
 * (`data/ai-picks/ai-picks-rolling-12m.json`) configured by [ActiveSpecialty.current].
 *
 * Cache semantics:
 * - Stored atomically in `File(context.filesDir, "ai_picks_cache.json")`.
 * - Served immediately on app launch so Feed and Saved cards show badges offline with zero flicker.
 * - Refreshed in the background when older than [CACHE_TTL_MS] (6 hours) or on explicit refresh.
 * - Network/parse failures preserve any existing cached payload silently and never block the main feed.
 */
class AiPicksClient(
    private val httpClient: OkHttpClient = defaultHttpClient,
    private val feedUrlProvider: () -> String? = { ActiveSpecialty.current.aiPicksUrl },
    private val userAgentProvider: () -> String = { ActiveSpecialty.current.userAgent },
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {

    private val json = Json { ignoreUnknownKeys = true }

    fun cacheFile(context: Context): File = File(context.filesDir, CACHE_FILE_NAME)

    fun parseEnvelope(rawJson: String): AiPicksEnvelope =
        json.decodeFromString<AiPicksEnvelope>(rawJson)

    fun isCacheStale(fetchedAtMs: Long, nowMs: Long = clockMs()): Boolean =
        fetchedAtMs <= 0L || (nowMs - fetchedAtMs) >= CACHE_TTL_MS

    suspend fun loadCached(context: Context): CachedAiPicks? =
        loadCached(cacheFile(context))

    suspend fun loadCached(file: File): CachedAiPicks? = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext null
        val raw = runCatching { file.readText() }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: return@withContext null
        // Primary format: CachedAiPicks wrapper { fetchedAtMs, envelope }
        runCatching { json.decodeFromString<CachedAiPicks>(raw) }
            .getOrNull()
            ?.takeIf { it.fetchedAtMs > 0L || it.envelope.picks.isNotEmpty() }
            ?: runCatching {
                // Fallback in case a raw AiPicksEnvelope was written directly
                val envelope = json.decodeFromString<AiPicksEnvelope>(raw)
                CachedAiPicks(fetchedAtMs = file.lastModified(), envelope = envelope)
            }.getOrNull()
    }

    /**
     * Fetches fresh AI Picks from the configured URL and writes them atomically to [file].
     * Returns the newly fetched [CachedAiPicks] on success, or `null` on failure (leaving any
     * previously cached file intact).
     */
    suspend fun fetchAndCache(context: Context): CachedAiPicks? =
        fetchAndCache(cacheFile(context))

    suspend fun fetchAndCache(file: File): CachedAiPicks? = withContext(Dispatchers.IO) {
        val url = feedUrlProvider()?.trim()?.takeIf { it.isNotEmpty() } ?: return@withContext null
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", userAgentProvider())
            .build()

        val rawBody = runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                response.body?.string()
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: return@withContext null

        val envelope = runCatching { parseEnvelope(rawBody) }.getOrNull() ?: return@withContext null
        val cached = CachedAiPicks(fetchedAtMs = clockMs(), envelope = envelope)
        writeCacheAtomically(file, cached)
        cached
    }

    private fun writeCacheAtomically(file: File, cached: CachedAiPicks) {
        runCatching {
            file.parentFile?.mkdirs()
            val encoded = json.encodeToString(cached)
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(encoded)
            if (!tmp.renameTo(file)) {
                file.writeText(encoded)
                tmp.delete()
            }
        }
    }

    companion object {
        const val CACHE_FILE_NAME = "ai_picks_cache.json"
        const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L // 6 hours

        private val defaultHttpClient: OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        /**
         * Exact O(1) lookup of an [Article] in the normalized AI Picks map.
         * Checks `"PMID:<digits>"` first, then falls back to lowercased `"DOI:<doi>"`.
         */
        fun resolvePick(article: Article, picks: Map<String, AiPickEntry>): AiPickEntry? =
            AiPicksMatcher.resolvePick(article, picks)
    }
}
