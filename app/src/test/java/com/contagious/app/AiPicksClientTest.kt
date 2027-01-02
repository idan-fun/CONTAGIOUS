package com.contagious.app

import com.contagious.app.data.AiPicksClient
import com.contagious.app.model.AiPickEntry
import com.contagious.app.model.AiPickFilter
import com.contagious.app.model.Article
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.FeedEngine
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.LocalDate

class AiPicksClientTest {

    private val today = LocalDate.of(2027, 1, 2)

    private fun baseArticle(
        id: String,
        pmid: String? = null,
        doi: String? = null
    ) = Article(
        id = id,
        title = "Sample ID Study $id",
        description = "Abstract for sample infectious diseases study $id.",
        fullTextUrl = "https://doi.org/${doi ?: "10.1016/sample-$id"}",
        firstAuthor = "A. Researcher",
        journalId = "lancet_id",
        journalName = "The Lancet Infectious Diseases",
        impactFactor = 36.4,
        publishedDateIso = "2027-01-01",
        categoryIds = listOf("amr"),
        pmid = pmid,
        doi = doi
    )

    @Test
    fun parseEnvelope_ignoresUnknownExtraFields() {
        val rawJson = """
            {
              "schema_version": 1,
              "rubric_version": "2027-01",
              "updated_at": "2027-01-02T14:35:00Z",
              "future_top_level_field": { "nested": true },
              "window": {
                "from": "2026-01-02",
                "to": "2027-01-02",
                "extra_window_meta": 42
              },
              "picks": {
                "PMID:42341301": {
                  "tier": "breakthrough",
                  "score": 93,
                  "primary_domain": "paradigm_shift",
                  "is_negative_or_deescalation": true,
                  "cap_applied": null,
                  "evidence_basis": "abstract_only",
                  "short_reason": "Phase III RCT addressing de-escalation evidence.",
                  "evidence_caveat": "Abstract-only assessment.",
                  "confidence": "high",
                  "scored_at": "2027-01-02",
                  "subscores": { "clinical_impact": 5 },
                  "future_entry_flag": "ignored"
                }
              }
            }
        """.trimIndent()

        val client = AiPicksClient()
        val envelope = client.parseEnvelope(rawJson)

        assertEquals(1, envelope.schemaVersion)
        assertEquals("2027-01", envelope.rubricVersion)
        assertEquals("2027-01-02T14:35:00Z", envelope.updatedAt)
        assertEquals("2026-01-02", envelope.window.from)
        assertEquals("2027-01-02", envelope.window.to)
        assertEquals(1, envelope.picks.size)

        val pick = envelope.picks["PMID:42341301"]
        assertNotNull(pick)
        assertTrue(pick!!.isBreakthrough)
        assertEquals(93, pick.score)
        assertEquals("Paradigm Shift", pick.primaryDomainLabel)
        assertTrue(pick.isNegativeOrDeescalation)
        assertNull(pick.capAppliedLabel)
        assertEquals("Abstract only", pick.evidenceBasisLabel)
        assertEquals("High", pick.confidenceLabel)
    }

    @Test
    fun resolvePick_matchesExactPmidDoiNormalizationAndPmidPriority() {
        val pmidBreakthrough = AiPickEntry(
            tier = "breakthrough",
            score = 92,
            primaryDomain = "novel_therapeutic"
        )
        val doiWatchlist = AiPickEntry(
            tier = "watchlist",
            score = 74,
            primaryDomain = "workflow_diagnostic",
            capApplied = "early_phase_cap"
        )
        val picks = mapOf(
            "PMID:42341301" to pmidBreakthrough,
            "DOI:10.1056/nejmoa2600001" to doiWatchlist
        )

        // Exact PMID match (with surrounding whitespace)
        val pmidArticle = baseArticle(id = "1", pmid = " 42341301 ", doi = null)
        assertEquals(pmidBreakthrough, AiPicksClient.resolvePick(pmidArticle, picks))

        // DOI match with https://doi.org/ prefix and uppercase letters
        val doiHttpsArticle = baseArticle(id = "2", pmid = null, doi = "https://doi.org/10.1056/NEJMoa2600001")
        assertEquals(doiWatchlist, AiPicksClient.resolvePick(doiHttpsArticle, picks))

        // DOI match with http://dx.doi.org/ prefix
        val doiDxArticle = baseArticle(id = "3", pmid = "99999999", doi = "http://dx.doi.org/10.1056/NEJMOA2600001")
        assertEquals(doiWatchlist, AiPicksClient.resolvePick(doiDxArticle, picks))

        // PMID takes priority over DOI when both keys exist
        val bothArticle = baseArticle(
            id = "4",
            pmid = "42341301",
            doi = "https://doi.org/10.1056/NEJMoa2600001"
        )
        assertEquals(pmidBreakthrough, AiPicksClient.resolvePick(bothArticle, picks))

        // Non-matching article returns null
        val unmatched = baseArticle(id = "5", pmid = "11111111", doi = "10.1000/unknown")
        assertNull(AiPicksClient.resolvePick(unmatched, picks))
    }

    @Test
    fun filtering_supportsAllAiPicksBreakthroughAndDisabledBypass() {
        val breakthroughArticle = baseArticle(id = "b1", pmid = "1001")
        val watchlistArticle = baseArticle(id = "w1", pmid = "1002")
        val routineArticle = baseArticle(id = "r1", pmid = "1003")
        val articles = listOf(breakthroughArticle, watchlistArticle, routineArticle)

        val picks = mapOf(
            "PMID:1001" to AiPickEntry(tier = "breakthrough", score = 91),
            "PMID:1002" to AiPickEntry(tier = "watchlist", score = 72)
        )

        val baseConfig = FeedConfig(
            selectedCategoryIds = setOf("amr"),
            selectedJournalIds = setOf("lancet_id"),
            maxDaysToKeep = 30,
            aiPicksEnabled = true
        )

        val allResult = FeedEngine.processFeed(
            articles = articles,
            config = baseConfig.copy(aiPickFilter = AiPickFilter.ALL),
            today = today,
            aiPicks = picks
        )
        assertEquals(listOf("b1", "r1", "w1"), allResult.map { it.id })

        val aiPicksResult = FeedEngine.processFeed(
            articles = articles,
            config = baseConfig.copy(aiPickFilter = AiPickFilter.AI_PICKS),
            today = today,
            aiPicks = picks
        )
        assertEquals(listOf("b1", "w1"), aiPicksResult.map { it.id })

        val breakthroughResult = FeedEngine.processFeed(
            articles = articles,
            config = baseConfig.copy(aiPickFilter = AiPickFilter.BREAKTHROUGH_ONLY),
            today = today,
            aiPicks = picks
        )
        assertEquals(listOf("b1"), breakthroughResult.map { it.id })

        // When AI Picks are disabled, filter is ignored and all articles remain visible
        val disabledResult = FeedEngine.processFeed(
            articles = articles,
            config = baseConfig.copy(aiPicksEnabled = false, aiPickFilter = AiPickFilter.BREAKTHROUGH_ONLY),
            today = today,
            aiPicks = picks
        )
        assertEquals(listOf("b1", "r1", "w1"), disabledResult.map { it.id })

        // Saved list filtering obeys the same rules
        val savedBreakthrough = FeedEngine.filterAndSortSaved(
            articles = articles,
            sortOption = baseConfig.sortOption,
            aiPicks = picks,
            aiPickFilter = AiPickFilter.BREAKTHROUGH_ONLY,
            aiPicksEnabled = true
        )
        assertEquals(listOf("b1"), savedBreakthrough.map { it.id })
    }

    @Test
    fun fetchAndCache_persistsToDiskAndPreservesCacheOnServerError() = runTest {
        val server = MockWebServer()
        val tempDir = Files.createTempDirectory("ai_picks_test").toFile()
        val cacheFile = File(tempDir, AiPicksClient.CACHE_FILE_NAME)
        var nowMs = 1_700_000_000_000L

        try {
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(
                        """
                        {
                          "schema_version": 1,
                          "rubric_version": "2027-01",
                          "updated_at": "2027-01-02T14:35:00Z",
                          "window": { "from": "2026-01-02", "to": "2027-01-02" },
                          "picks": {
                            "PMID:40237651": {
                              "tier": "breakthrough",
                              "score": 88,
                              "primary_domain": "paradigm_shift",
                              "is_negative_or_deescalation": true,
                              "cap_applied": null,
                              "evidence_basis": "abstract_only",
                              "short_reason": "Multicenter RCT.",
                              "evidence_caveat": "Abstract-only assessment.",
                              "confidence": "high",
                              "scored_at": "2027-01-02"
                            }
                          }
                        }
                        """.trimIndent()
                    )
            )
            server.enqueue(MockResponse().setResponseCode(500).setBody("Internal Server Error"))
            server.start()

            val client = AiPicksClient(
                httpClient = OkHttpClient(),
                feedUrlProvider = { server.url("/ai-picks-rolling-12m.json").toString() },
                userAgentProvider = { "CONTAGIOUS-Test/1.0" },
                clockMs = { nowMs }
            )

            // First fetch succeeds and writes cache file
            val fetched = client.fetchAndCache(cacheFile)
            assertNotNull(fetched)
            assertEquals(1, fetched!!.envelope.picks.size)
            assertFalse(client.isCacheStale(fetched.fetchedAtMs, nowMs))

            // Cache becomes stale after 6 hours
            assertTrue(client.isCacheStale(fetched.fetchedAtMs, nowMs + AiPicksClient.CACHE_TTL_MS))

            // Second fetch fails with HTTP 500 -> returns null and preserves existing disk cache
            nowMs += AiPicksClient.CACHE_TTL_MS + 1_000L
            val failed = client.fetchAndCache(cacheFile)
            assertNull(failed)

            val loadedFromDisk = client.loadCached(cacheFile)
            assertNotNull(loadedFromDisk)
            assertEquals(88, loadedFromDisk!!.envelope.picks["PMID:40237651"]?.score)
        } finally {
            server.shutdown()
            tempDir.deleteRecursively()
        }
    }
}
