package com.contagious.app

import com.contagious.app.data.AuthorMetricsClient
import com.contagious.app.data.EuropePmcClient
import com.contagious.app.model.Article
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.FeedEngine
import com.contagious.app.model.SortOption
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ContagiousFeedTest {

    private val today = LocalDate.of(2026, 12, 26)

    private val sampleArticles = listOf(
        Article(
            id = "a1",
            title = "Carbapenem-Resistant Klebsiella Surveillance",
            description = "Study on antimicrobial resistance and carbapenemase outbreaks.",
            fullTextUrl = "https://doi.org/10.1016/test1",
            firstAuthor = "Elena Vance",
            journalId = "lancet_id",
            journalName = "The Lancet Infectious Diseases",
            impactFactor = 36.4,
            publishedDateIso = "2026-12-20",
            categoryIds = listOf("amr", "bacterial")
        ),
        Article(
            id = "a2",
            title = "mRNA Influenza Vaccine Trial",
            description = "Phase 3 randomized vaccine immunogenicity trial.",
            fullTextUrl = "https://doi.org/10.1056/test2",
            firstAuthor = "Marcus Lindholm",
            journalId = "nejm",
            journalName = "New England Journal of Medicine",
            impactFactor = 96.2,
            publishedDateIso = "2026-12-10",
            categoryIds = listOf("vaccines", "virology")
        ),
        Article(
            id = "a3",
            title = "Panresistant Candida auris Outbreak",
            description = "Fungal outbreak investigation in acute-care hospitals.",
            fullTextUrl = "https://doi.org/10.3201/test3",
            firstAuthor = "Anna Baker",
            journalId = "eid",
            journalName = "Emerging Infectious Diseases",
            impactFactor = 7.2,
            publishedDateIso = "2026-12-25",
            categoryIds = listOf("mycology", "epidemiology")
        ),
        Article(
            id = "a4",
            title = "Old Tuberculosis Cohort Study",
            description = "Published over two months ago.",
            fullTextUrl = "https://doi.org/10.1093/test4",
            firstAuthor = "Priya Subramanian",
            journalId = "cid",
            journalName = "Clinical Infectious Diseases",
            impactFactor = 8.2,
            publishedDateIso = "2026-10-01",
            categoryIds = listOf("tb")
        )
    )

    @Test
    fun `sorts descending by publish date`() {
        val config = FeedConfig(
            maxDaysToKeep = 30,
            sortOption = SortOption.PUBLISH_DATE_DESC
        )
        val result = FeedEngine.processFeed(sampleArticles, config, today = today)
        assertEquals(listOf("a3", "a1", "a2"), result.map { it.id })
    }

    @Test
    fun `sorts descending by impact factor`() {
        val config = FeedConfig(
            maxDaysToKeep = 30,
            sortOption = SortOption.IMPACT_FACTOR_DESC
        )
        val result = FeedEngine.processFeed(sampleArticles, config, today = today)
        assertEquals(listOf("a2", "a1", "a3"), result.map { it.id })
    }

    @Test
    fun `filters by maximum days to keep`() {
        val config = FeedConfig(
            maxDaysToKeep = 7,
            sortOption = SortOption.PUBLISH_DATE_DESC
        )
        val result = FeedEngine.processFeed(sampleArticles, config, today = today)
        assertEquals(listOf("a3", "a1"), result.map { it.id })
    }

    @Test
    fun `filters by multiple selected journals and categories`() {
        val config = FeedConfig(
            selectedJournalIds = setOf("lancet_id", "nejm"),
            selectedCategoryIds = setOf("amr", "vaccines"),
            maxDaysToKeep = 60,
            sortOption = SortOption.IMPACT_FACTOR_DESC
        )
        val result = FeedEngine.processFeed(sampleArticles, config, today = today)
        assertEquals(listOf("a2", "a1"), result.map { it.id })
    }

    @Test
    fun `excludes removed articles`() {
        val config = FeedConfig(
            maxDaysToKeep = 30,
            removedArticleIds = setOf("a1", "a3")
        )
        val result = FeedEngine.processFeed(sampleArticles, config, today = today)
        assertEquals(listOf("a2"), result.map { it.id })
    }

    @Test
    fun `parses Europe PMC core response accurately`() = runTest {
        val server = MockWebServer()
        val mockJson = """
            {
              "hitCount": 1,
              "resultList": {
                "result": [
                  {
                    "id": "43167987",
                    "pmid": "43167987",
                    "doi": "10.3201/eid3301.261574",
                    "title": "<i>Avian Influenza</i> A(H7N7) Virus Pneumonia.",
                    "abstractText": "<h4>Background</h4> A patient developed <i>influenza</i> pneumonia with no secondary transmission.",
                    "firstPublicationDate": "2026-12-11",
                    "isOpenAccess": "Y",
                    "authorList": {
                      "author": [
                        { "firstName": "Tsung-Pei", "lastName": "Tsou", "fullName": "Tsou TP" },
                        { "firstName": "Second", "lastName": "Author", "fullName": "Author S" }
                      ]
                    },
                    "journalInfo": {
                      "journal": {
                        "title": "Emerging infectious diseases",
                        "issn": "1080-6040",
                        "essn": "1080-6059"
                      }
                    },
                    "fullTextUrlList": {
                      "fullTextUrl": [
                        {
                          "availabilityCode": "OA",
                          "documentStyle": "html",
                          "url": "https://europepmc.org/articles/PMC12345"
                        }
                      ]
                    }
                  }
                ]
              }
            }
        """.trimIndent()
        server.enqueue(MockResponse().setBody(mockJson).setResponseCode(200))
        server.start()

        try {
            val client = EuropePmcClient(baseUrl = server.url("/search").toString())
            val config = FeedConfig(
                selectedJournalIds = setOf("eid"),
                selectedCategoryIds = ContagiousCatalog.defaultCategoryIds,
                maxDaysToKeep = 30
            )
            val result = client.fetchRecentArticles(config, today = today)
            assertFalse(result.isOfflineSample)
            assertEquals(1, result.articles.size)

            val article = result.articles.first()
            assertEquals("Avian Influenza A(H7N7) Virus Pneumonia", article.title)
            assertEquals("Tsung-Pei Tsou", article.firstAuthor)
            assertEquals("eid", article.journalId)
            assertEquals(7.2, article.impactFactor, 0.01)
            assertEquals("https://europepmc.org/articles/PMC12345", article.fullTextUrl)
            assertTrue(article.isOpenAccess)
            assertFalse(article.description.contains("<i>"))
            assertTrue("virology" in article.categoryIds)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `matches lowercase eISSN from Europe PMC`() {
        val matched = ContagiousCatalog.matchJournal(
            issnRaw = "1474-547x;",
            eIssnRaw = null,
            titleRaw = null
        )
        assertNotNull(matched)
        assertEquals("lancet", matched?.id)
    }

    @Test
    fun `excludes saved articles from main feed`() {
        val config = FeedConfig(maxDaysToKeep = 30, savedArticleIds = setOf("a3"))
        val result = FeedEngine.processFeed(sampleArticles, config, today = today)
        assertEquals(listOf("a1", "a2"), result.map { it.id })
    }

    @Test
    fun `matches OFID and JAC by ISSN`() {
        assertEquals("ofid", ContagiousCatalog.matchJournal("2328-8957", null, null)?.id)
        assertEquals("jac", ContagiousCatalog.matchJournal(null, "1460-2091", null)?.id)
        assertTrue(ContagiousCatalog.journals.all { it.impactFactor >= 3.0 })
    }

    @Test
    fun `finds abstract section headings for bolding`() {
        val text = "Background: Influenza burden.\nMethods We enrolled patients. Results: Our results showed benefit. Conclusions: Effective."
        val headings = FeedEngine.findAbstractSectionRanges(text).map { text.substring(it.first, it.last + 1) }
        assertEquals(listOf("Background:", "Methods", "Results:", "Conclusions:"), headings)
    }

    @Test
    fun `returns previously shown divider index in publish date sort`() {
        val config = FeedConfig(maxDaysToKeep = 30, sortOption = SortOption.PUBLISH_DATE_DESC)
        val visible = FeedEngine.processFeed(sampleArticles, config, today = today) // [a3, a1, a2]
        val dividerIndex = FeedEngine.findPreviouslyShownDividerIndex(
            visibleArticles = visible,
            previouslySeenIds = setOf("a1", "a2"),
            sortOption = SortOption.PUBLISH_DATE_DESC
        )
        assertEquals(1, dividerIndex)
    }

    @Test
    fun `hides previously shown divider when all items are new or all already seen`() {
        val config = FeedConfig(maxDaysToKeep = 30, sortOption = SortOption.PUBLISH_DATE_DESC)
        val visible = FeedEngine.processFeed(sampleArticles, config, today = today) // [a3, a1, a2]

        assertNull(
            FeedEngine.findPreviouslyShownDividerIndex(
                visibleArticles = visible,
                previouslySeenIds = emptySet(),
                sortOption = SortOption.PUBLISH_DATE_DESC
            )
        )
        assertNull(
            FeedEngine.findPreviouslyShownDividerIndex(
                visibleArticles = visible,
                previouslySeenIds = setOf("a3", "a1", "a2"),
                sortOption = SortOption.PUBLISH_DATE_DESC
            )
        )
    }

    @Test
    fun `hides previously shown divider in impact factor sort or active search`() {
        val visible = FeedEngine.processFeed(
            sampleArticles,
            FeedConfig(maxDaysToKeep = 30, sortOption = SortOption.PUBLISH_DATE_DESC),
            today = today
        )

        assertNull(
            FeedEngine.findPreviouslyShownDividerIndex(
                visibleArticles = visible,
                previouslySeenIds = setOf("a1", "a2"),
                sortOption = SortOption.IMPACT_FACTOR_DESC
            )
        )
        assertNull(
            FeedEngine.findPreviouslyShownDividerIndex(
                visibleArticles = visible,
                previouslySeenIds = setOf("a1", "a2"),
                sortOption = SortOption.PUBLISH_DATE_DESC,
                searchQuery = "klebsiella"
            )
        )
    }

    @Test
    fun `builds plain-text share summary for saved articles`() {
        val text = FeedEngine.buildSavedArticlesShareText(listOf(sampleArticles[0], sampleArticles[1]), today = today)
        assertTrue(text.contains("CONTAGIOUS — Saved Infectious Diseases Articles (2026-12-26)"))
        assertTrue(text.contains("1. Carbapenem-Resistant Klebsiella Surveillance"))
        assertTrue(text.contains("https://doi.org/10.1016/test1"))
        assertTrue(text.contains("2. mRNA Influenza Vaccine Trial"))
        assertTrue(text.contains("https://doi.org/10.1056/test2"))
    }

    @Test
    fun `returned saved article appears in feed only if it matches active filters`() {
        val matchingConfig = FeedConfig(
            selectedJournalIds = setOf("lancet_id"),
            maxDaysToKeep = 30,
            savedArticleIds = emptySet(),
            removedArticleIds = emptySet()
        )
        assertEquals(
            listOf("a1"),
            FeedEngine.processFeed(sampleArticles, matchingConfig, today = today).map { it.id }
        )

        val nonMatchingConfig = matchingConfig.copy(selectedJournalIds = setOf("nejm"))
        assertFalse(
            "a1" in FeedEngine.processFeed(sampleArticles, nonMatchingConfig, today = today).map { it.id }
        )

        val permanentlyRemovedConfig = matchingConfig.copy(removedArticleIds = setOf("a1"))
        assertTrue(
            FeedEngine.processFeed(sampleArticles, permanentlyRemovedConfig, today = today).isEmpty()
        )
    }

    @Test
    fun `sorts descending by first author h-index with unknown values last`() {
        val articlesWithHIndex = listOf(
            sampleArticles[0].copy(firstAuthorHIndex = 18),
            sampleArticles[1].copy(firstAuthorHIndex = null),
            sampleArticles[2].copy(firstAuthorHIndex = 54)
        )
        val config = FeedConfig(
            maxDaysToKeep = 30,
            sortOption = SortOption.H_INDEX_DESC
        )
        val result = FeedEngine.processFeed(articlesWithHIndex, config, today = today)
        assertEquals(listOf("a3", "a1", "a2"), result.map { it.id })
    }

    @Test
    fun `resolves direct researcher profile URL or falls back to search URL`() {
        val withProfile = sampleArticles[0].copy(
            firstAuthorProfileUrl = "https://www.semanticscholar.org/author/12345"
        )
        assertEquals(
            "https://www.semanticscholar.org/author/12345",
            FeedEngine.resolveAuthorProfileUrl(withProfile)
        )
        assertEquals(
            "https://www.semanticscholar.org/search?q=Elena+Vance",
            FeedEngine.resolveAuthorProfileUrl(sampleArticles[0])
        )
    }

    @Test
    fun `enriches first author profile URL and h-index via Semantic Scholar batch API`() = runTest {
        val server = MockWebServer()
        val mockBatchJson = """
            [
              {
                "paperId": "p1",
                "authors": [
                  {
                    "authorId": "1741101",
                    "name": "Elena Vance",
                    "url": "https://www.semanticscholar.org/author/1741101",
                    "hIndex": 42
                  }
                ]
              },
              null
            ]
        """.trimIndent()
        server.enqueue(MockResponse().setBody(mockBatchJson).setResponseCode(200))
        server.start()

        try {
            val client = AuthorMetricsClient(batchUrl = server.url("/paper/batch").toString())
            val input = listOf(
                sampleArticles[0].copy(doi = "10.1016/test1"),
                sampleArticles[1].copy(pmid = "99999999")
            )
            val enriched = client.enrichFirstAuthors(input)
            assertEquals("https://www.semanticscholar.org/author/1741101", enriched[0].firstAuthorProfileUrl)
            assertEquals(42, enriched[0].firstAuthorHIndex)
            assertNull(enriched[1].firstAuthorHIndex)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `follows Europe PMC cursorMark across multiple pages`() = runTest {
        val server = MockWebServer()
        val page1 = """
            {
              "hitCount": 2,
              "nextCursorMark": "cursor-page-2",
              "resultList": {
                "result": [
                  {
                    "id": "p1",
                    "pmid": "1001",
                    "doi": "10.3201/eid.page1",
                    "title": "Influenza Page One Study",
                    "abstractText": "Influenza surveillance study.",
                    "firstPublicationDate": "2026-12-20",
                    "journalInfo": { "journal": { "title": "Emerging infectious diseases", "issn": "1080-6040" } }
                  }
                ]
              }
            }
        """.trimIndent()
        val page2 = """
            {
              "hitCount": 2,
              "nextCursorMark": "cursor-page-2",
              "resultList": {
                "result": [
                  {
                    "id": "p2",
                    "pmid": "1002",
                    "doi": "10.3201/eid.page2",
                    "title": "Candida Page Two Study",
                    "abstractText": "Fungal outbreak study.",
                    "firstPublicationDate": "2026-11-10",
                    "journalInfo": { "journal": { "title": "Emerging infectious diseases", "issn": "1080-6040" } }
                  }
                ]
              }
            }
        """.trimIndent()
        server.enqueue(MockResponse().setBody(page1).setResponseCode(200))
        server.enqueue(MockResponse().setBody(page2).setResponseCode(200))
        server.start()

        try {
            val client = EuropePmcClient(baseUrl = server.url("/search").toString())
            val config = FeedConfig(
                selectedJournalIds = setOf("eid"),
                selectedCategoryIds = ContagiousCatalog.defaultCategoryIds,
                maxDaysToKeep = 365
            )
            val result = client.fetchRecentArticles(config, today = today)
            assertFalse(result.isOfflineSample)
            assertEquals(2, result.articles.size)
            assertEquals(2, server.requestCount)
            assertTrue(result.articles.any { it.doi == "10.3201/eid.page1" })
            assertTrue(result.articles.any { it.doi == "10.3201/eid.page2" })
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `assigns article type to every parsed Europe PMC article including fallback`() {
        val mockJson = """
            {
              "hitCount": 4,
              "resultList": {
                "result": [
                  {
                    "id": "t1",
                    "doi": "10.1016/t1",
                    "title": "Observational Cohort",
                    "abstractText": "Cohort study.",
                    "firstPublicationDate": "2026-12-20",
                    "journalInfo": { "journal": { "title": "The Lancet Infectious Diseases", "issn": "1473-3099" } },
                    "pubTypeList": { "pubType": ["Journal Article", "Observational Study"] }
                  },
                  {
                    "id": "t2",
                    "doi": "10.1016/t2",
                    "title": "Research Letter",
                    "abstractText": "Short report.",
                    "firstPublicationDate": "2026-12-20",
                    "journalInfo": { "journal": { "title": "The Lancet Infectious Diseases", "issn": "1473-3099" } },
                    "pubTypeList": { "pubType": ["Research Letter", "Journal Article"] }
                  },
                  {
                    "id": "t3",
                    "doi": "10.1016/t3",
                    "title": "Generic Journal Article",
                    "abstractText": "Standard study.",
                    "firstPublicationDate": "2026-12-20",
                    "journalInfo": { "journal": { "title": "The Lancet Infectious Diseases", "issn": "1473-3099" } },
                    "pubTypeList": { "pubType": ["Journal Article"] }
                  },
                  {
                    "id": "t4",
                    "doi": "10.1016/t4",
                    "title": "Missing PubType",
                    "abstractText": "No pubTypeList field.",
                    "firstPublicationDate": "2026-12-20",
                    "journalInfo": { "journal": { "title": "The Lancet Infectious Diseases", "issn": "1473-3099" } }
                  }
                ]
              }
            }
        """.trimIndent()
        val client = EuropePmcClient()
        val articles = client.parseResponseJson(mockJson)
        assertEquals(4, articles.size)
        assertEquals("OBS STUDY", articles[0].publicationType)
        assertEquals("BRIEF", articles[1].publicationType)
        assertEquals("ARTICLE", articles[2].publicationType)
        assertEquals("ARTICLE", articles[3].publicationType)
        assertTrue(com.contagious.app.data.OfflineSampleData.buildSampleArticles(today).all { !it.publicationType.isNullOrBlank() })
    }

    @Test
    fun `parses PubMed XML abstracts including structured section labels`() {
        val xml = """
            <PubmedArticleSet>
              <PubmedArticle>
                <MedlineCitation>
                  <PMID Version="1">12345678</PMID>
                  <Article>
                    <Abstract>
                      <AbstractText Label="BACKGROUND">Influenza burden remains high.</AbstractText>
                      <AbstractText Label="RESULTS">Vaccine reduced hospitalization by <i>42%</i>.</AbstractText>
                    </Abstract>
                  </Article>
                </MedlineCitation>
              </PubmedArticle>
            </PubmedArticleSet>
        """.trimIndent()
        val parsed = AuthorMetricsClient.parsePubMedAbstractsXml(xml)
        assertEquals(
            "BACKGROUND: Influenza burden remains high.\nRESULTS: Vaccine reduced hospitalization by 42%.",
            parsed["12345678"]
        )
    }

    @Test
    fun `parses Europe PMC fullTextXML structured abstract and body excerpt fallback`() {
        val structuredXml = """
            <article>
              <front><article-meta>
                <abstract>
                  <title>Abstract</title>
                  <sec id="s1"><title>Background</title><p>Excess visceral fat (&gt;130 cm<sup>2</sup>) increases risk.</p></sec>
                  <sec id="s2"><title>Results</title><p>Correlation was strong (<italic>ρ</italic> = 0.426).</p></sec>
                </abstract>
              </article-meta></front>
            </article>
        """.trimIndent()
        assertEquals(
            "Background: Excess visceral fat (>130 cm2) increases risk.\nResults: Correlation was strong (ρ = 0.426).",
            AuthorMetricsClient.parseEuropePmcFullTextXml(structuredXml)
        )

        val bodyOnlyXml = """
            <article>
              <body>
                <p>Modern antiretroviral therapy has transformed HIV into a chronic condition managed over decades [<xref rid="B1" ref-type="bibr">1–3</xref>].</p>
              </body>
            </article>
        """.trimIndent()
        val excerpt = AuthorMetricsClient.parseEuropePmcFullTextXml(bodyOnlyXml)
        assertEquals(
            "Excerpt: Modern antiretroviral therapy has transformed HIV into a chronic condition managed over decades.",
            excerpt
        )
        assertTrue(AuthorMetricsClient.isFallbackSummary(excerpt!!))
        assertFalse(AuthorMetricsClient.isFullAbstract(excerpt))
    }

    @Test
    fun `recovers missing abstracts via Crossref batch, PubMed, Europe PMC fullTextXML, and TLDR fallback`() = runTest {
        val server = MockWebServer()
        // 1. Semantic Scholar batch for a0, a1, a3 (a0 & a3 get TLDRs, none have full abstracts)
        val s2Json = """
            [
              { "paperId": "p1", "authors": [], "abstract": null, "tldr": { "text": "TLDR should not beat Crossref." } },
              { "paperId": "p2", "authors": [], "abstract": null, "tldr": null },
              { "paperId": "p4", "authors": [], "abstract": null, "tldr": { "text": "Concise TLDR summary." } }
            ]
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(s2Json))

        // 2. Crossref batch returns abstract for a0 only (with JATS Abstract title)
        val crossrefJson = """
            {
              "message": {
                "items": [
                  {
                    "DOI": "10.1016/test1",
                    "abstract": "<jats:title>Abstract</jats:title><jats:p>Recovered from &amp; Crossref.</jats:p>"
                  }
                ]
              }
            }
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(crossrefJson))

        // 3. PubMed XML returns abstract for a1 (pmid 1002)
        val pubMedXml = """
            <PubmedArticleSet>
              <PubmedArticle>
                <MedlineCitation>
                  <PMID Version="1">1002</PMID>
                  <Article>
                    <Abstract>
                      <AbstractText>Recovered from PubMed.</AbstractText>
                    </Abstract>
                  </Article>
                </MedlineCitation>
              </PubmedArticle>
            </PubmedArticleSet>
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(pubMedXml))

        // 4. Europe PMC fullTextXML returns abstract for a2 (pmcid PMC999999)
        val epmcFullTextXml = """
            <article>
              <front><article-meta>
                <abstract><p>Recovered from Europe PMC fullTextXML.</p></abstract>
              </article-meta></front>
            </article>
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(epmcFullTextXml))

        // 5. OpenAlex returns 429 for remaining DOI a3 -> falls back to S2 TLDR
        server.enqueue(MockResponse().setResponseCode(429).setBody("Rate limit exceeded"))
        server.start()

        try {
            val client = AuthorMetricsClient(
                batchUrl = server.url("/paper/batch").toString(),
                openAlexWorksUrl = server.url("/openalex/works").toString(),
                pubMedEfetchUrl = server.url("/pubmed/efetch").toString(),
                crossrefWorksUrl = server.url("/crossref/works").toString(),
                epmcFullTextBaseUrl = server.url("/epmc").toString()
            )
            val input = listOf(
                sampleArticles[0].copy(description = "", doi = "10.1016/test1", pmid = "1001", pmcid = null),
                sampleArticles[1].copy(description = "", doi = "10.1016/test2", pmid = "1002", pmcid = null),
                sampleArticles[2].copy(description = "", doi = null, pmid = null, pmcid = "PMC999999"),
                sampleArticles[3].copy(description = "", doi = "10.1016/test4", pmid = null, pmcid = null)
            )
            val enriched = client.enrichFirstAuthors(input)
            assertEquals("Recovered from & Crossref.", enriched[0].description)
            assertEquals("Recovered from PubMed.", enriched[1].description)
            assertEquals("Recovered from Europe PMC fullTextXML.", enriched[2].description)
            assertEquals("Summary: Concise TLDR summary.", enriched[3].description)
            assertEquals(5, server.requestCount)
        } finally {
            server.shutdown()
        }
    }
}
