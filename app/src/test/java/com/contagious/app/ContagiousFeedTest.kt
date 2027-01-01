package com.contagious.app

import com.contagious.app.data.AuthorMetricsClient
import com.contagious.app.data.EuropePmcClient
import com.contagious.app.model.Article
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.FeedEngine
import com.contagious.app.model.SortOption
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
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
        assertTrue(ContagiousCatalog.defaultJournals.all { it.impactFactor >= 3.0 })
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
        assertEquals(
            """
            CONTAGIOUS — Saved Infectious Diseases Articles (2026-12-26)

            1. Carbapenem-Resistant Klebsiella Surveillance
            https://doi.org/10.1016/test1

            2. mRNA Influenza Vaccine Trial
            https://doi.org/10.1056/test2
            """.trimIndent(),
            text
        )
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
    fun `recovers missing abstracts via 2-wave concurrent waterfall with RSS, Crossref, PubMed, fullTextXML, TLDR, and CommentOn`() = runTest {
        val server = MockWebServer()
        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/paper/batch") -> MockResponse().setResponseCode(200).setBody(
                        """
                        [
                          { "paperId": "p0", "authors": [], "abstract": null, "tldr": { "text": "TLDR should not beat Crossref." } },
                          { "paperId": "p1", "authors": [], "abstract": null, "tldr": null },
                          { "paperId": "p3", "authors": [], "abstract": null, "tldr": { "text": "Concise TLDR summary." } },
                          { "paperId": "p4", "authors": [], "abstract": null, "tldr": { "text": "TLDR should not beat RSS Excerpt." } },
                          { "paperId": "p5", "authors": [], "abstract": null, "tldr": null }
                        ]
                        """.trimIndent()
                    )
                    path.startsWith("/crossref/works") -> MockResponse().setResponseCode(200).setBody(
                        """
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
                    )
                    path.startsWith("/pubmed/efetch") && path.contains("999001") -> MockResponse().setResponseCode(200).setBody(
                        """
                        <PubmedArticleSet>
                          <PubmedArticle>
                            <MedlineCitation>
                              <PMID Version="1">999001</PMID>
                              <Article>
                                <ArticleTitle>Rapid Multiplex Blood Culture Trial.</ArticleTitle>
                              </Article>
                            </MedlineCitation>
                          </PubmedArticle>
                        </PubmedArticleSet>
                        """.trimIndent()
                    )
                    path.startsWith("/pubmed/efetch") -> MockResponse().setResponseCode(200).setBody(
                        """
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
                          <PubmedArticle>
                            <MedlineCitation>
                              <PMID Version="1">1006</PMID>
                              <Article>
                                <ArticleTitle>Commentary on Rapid Diagnostics.</ArticleTitle>
                              </Article>
                              <CommentsCorrectionsList>
                                <CommentsCorrections RefType="CommentOn">
                                  <RefSource>Clin Infect Dis. 2026;83:789</RefSource>
                                  <PMID Version="1">999001</PMID>
                                </CommentsCorrections>
                              </CommentsCorrectionsList>
                            </MedlineCitation>
                          </PubmedArticle>
                        </PubmedArticleSet>
                        """.trimIndent()
                    )
                    path.startsWith("/epmc/PMC999999/fullTextXML") -> MockResponse().setResponseCode(200).setBody(
                        """
                        <article>
                          <front><article-meta>
                            <abstract><p>Recovered from Europe PMC fullTextXML.</p></abstract>
                          </article-meta></front>
                        </article>
                        """.trimIndent()
                    )
                    path.startsWith("/rss/laninf") -> MockResponse().setResponseCode(200).setBody(
                        """
                        <rdf:RDF>
                          <item>
                            <title>[Comment] Editorial on Global Resistance</title>
                            <dc:title>Editorial on Global Resistance</dc:title>
                            <dc:identifier>10.1016/test5</dc:identifier>
                            <prism:section>Comment</prism:section>
                            <description>In The Lancet Infectious Diseases, new global surveillance data show rising carbapenem resistance across referral hospitals.</description>
                          </item>
                        </rdf:RDF>
                        """.trimIndent()
                    )
                    path.startsWith("/openalex/works") -> MockResponse().setResponseCode(429).setBody("Rate limit exceeded")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        server.start()

        try {
            val client = AuthorMetricsClient(
                batchUrl = server.url("/paper/batch").toString(),
                openAlexWorksUrl = server.url("/openalex/works").toString(),
                pubMedEfetchUrl = server.url("/pubmed/efetch").toString(),
                crossrefWorksUrl = server.url("/crossref/works").toString(),
                epmcFullTextBaseUrl = server.url("/epmc").toString(),
                journalRssFeeds = mapOf("lancet_id" to listOf(server.url("/rss/laninf").toString()))
            )
            val input = listOf(
                sampleArticles[0].copy(id = "r0", description = "", doi = "10.1016/test1", pmid = "1001", pmcid = null),
                sampleArticles[1].copy(id = "r1", description = "", doi = "10.1016/test2", pmid = "1002", pmcid = null),
                sampleArticles[2].copy(id = "r2", description = "", doi = null, pmid = null, pmcid = "PMC999999"),
                sampleArticles[3].copy(id = "r3", description = "", doi = "10.1016/test4", pmid = null, pmcid = null),
                sampleArticles[0].copy(id = "r4", title = "Editorial on Global Resistance", description = "", doi = "10.1016/test5", pmid = null, pmcid = null, publicationType = "ARTICLE"),
                sampleArticles[3].copy(id = "r5", title = "Commentary on Rapid Diagnostics", description = "", doi = "10.1093/test6", pmid = "1006", pmcid = null)
            )

            val progressSnapshots = mutableListOf<List<Article>>()
            val enriched = client.enrichFirstAuthors(input) { partial ->
                progressSnapshots.add(partial)
            }

            // Wave 1 should fire onProgress immediately with Crossref, PubMed, fullTextXML, and RSS results
            assertEquals(1, progressSnapshots.size)
            assertEquals("Recovered from & Crossref.", progressSnapshots[0][0].description)
            assertEquals("Recovered from PubMed.", progressSnapshots[0][1].description)
            assertEquals("Recovered from Europe PMC fullTextXML.", progressSnapshots[0][2].description)
            assertTrue(progressSnapshots[0][4].description.startsWith("Excerpt: In The Lancet Infectious Diseases"))
            assertEquals("EDITORIAL", progressSnapshots[0][4].publicationType)

            // Final Wave 2 output adds TLDR and CommentOn context without clobbering Wave 1 results
            assertEquals("Recovered from & Crossref.", enriched[0].description)
            assertEquals("Recovered from PubMed.", enriched[1].description)
            assertEquals("Recovered from Europe PMC fullTextXML.", enriched[2].description)
            assertEquals("Summary: Concise TLDR summary.", enriched[3].description)
            assertTrue(enriched[4].description.startsWith("Excerpt: In The Lancet Infectious Diseases"))
            assertEquals("Comment on: Rapid Multiplex Blood Culture Trial (Clin Infect Dis. 2026;83:789)", enriched[5].description)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `parses journal RSS and Atom feeds while rejecting OUP keyword mash and grant dumps`() {
        val oupRss = """
            <rss><channel>
              <item>
                <title>Good Structured Abstract Article</title>
                <prism:doi>10.1093/cid/ciag749</prism:doi>
                <description>&lt;span class="paragraphSection"&gt;&lt;div class="boxTitle"&gt;Abstract&lt;/div&gt;&lt;div class="boxTitle"&gt;Background&lt;/div&gt;Asymptomatic tuberculosis in children aged &amp;lt;2 years remains uncertain across household contacts.&lt;/span&gt;</description>
              </item>
              <item>
                <title>Keyword Mash Commentary</title>
                <prism:doi>10.1093/infdis/jiag501</prism:doi>
                <description>&lt;span class="paragraphSection"&gt;pediatric influenzabaloxavir marboxiloseltamivircomplications&lt;/span&gt;</description>
              </item>
              <item>
                <title>Grant Dump Commentary</title>
                <prism:doi>10.1093/cid/ciag750</prism:doi>
                <description>&lt;span class="paragraphSection"&gt;NIH10.13039/501100012264R-202309-711901R01AI147321-01&lt;/span&gt;</description>
              </item>
            </channel></rss>
        """.trimIndent()

        val oupEntries = AuthorMetricsClient.parseJournalFeedXml(oupRss)
        assertEquals(1, oupEntries.size)
        assertEquals("10.1093/cid/ciag749", oupEntries[0].doi)
        assertTrue(oupEntries[0].isFullAbstract)
        assertEquals(
            "Background: Asymptomatic tuberculosis in children aged <2 years remains uncertain across household contacts.",
            oupEntries[0].description
        )

        val plosAtom = """
            <feed>
              <entry>
                <title>Tuberculosis Granuloma Atlas</title>
                <id>10.1371/journal.ppat.1014861</id>
                <content type="html">&lt;p&gt;by Sunmin Song, Yuri Jung&lt;/p&gt;
                Pulmonary tuberculosis is characterized by the formation of structured immune granulomas in human lung tissue.</content>
              </entry>
            </feed>
        """.trimIndent()

        val plosEntries = AuthorMetricsClient.parseJournalFeedXml(plosAtom)
        assertEquals(1, plosEntries.size)
        assertEquals("10.1371/journal.ppat.1014861", plosEntries[0].doi)
        assertTrue(plosEntries[0].isFullAbstract)
        assertFalse(plosEntries[0].description.contains("by Sunmin Song"))
        assertTrue(plosEntries[0].description.startsWith("Pulmonary tuberculosis is characterized"))
    }

    @Test
    fun `filters empty corrections and infers LETTER badge from unambiguous reply titles`() {
        val mockJson = """
            {
              "hitCount": 3,
              "resultList": {
                "result": [
                  {
                    "id": "c1",
                    "doi": "10.1093/ofid/corr1",
                    "title": "Correction to: Vaccine Effectiveness Study.",
                    "abstractText": "",
                    "firstPublicationDate": "2026-12-20",
                    "journalInfo": { "journal": { "title": "Open Forum Infectious Diseases", "issn": "2328-8957" } },
                    "pubTypeList": { "pubType": ["correction", "Corrected and Republished Article"] }
                  },
                  {
                    "id": "c2",
                    "doi": "10.1016/lancet/err1",
                    "title": "Department of Error.",
                    "abstractText": "",
                    "firstPublicationDate": "2026-12-20",
                    "journalInfo": { "journal": { "title": "The Lancet", "issn": "0140-6736" } },
                    "pubTypeList": { "pubType": ["Journal Article"] }
                  },
                  {
                    "id": "c3",
                    "doi": "10.1093/infdis/jiag619",
                    "title": "Reply to Dhand et al.: Toward Trajectory in Host-Response Biosignatures.",
                    "abstractText": "",
                    "firstPublicationDate": "2026-12-24",
                    "journalInfo": { "journal": { "title": "The Journal of Infectious Diseases", "issn": "0022-1899" } },
                    "pubTypeList": { "pubType": ["Journal Article"] }
                  }
                ]
              }
            }
        """.trimIndent()
        val client = EuropePmcClient()
        val parsed = client.parseResponseJson(mockJson)
        assertEquals(1, parsed.size)
        assertEquals("10.1093/infdis/jiag619", parsed[0].doi)
        assertEquals("LETTER", parsed[0].publicationType)
    }

    @Test
    fun `filters articles without abstract when onlyWithAbstract is enabled`() {
        val mixed = listOf(
            sampleArticles[0],
            sampleArticles[1].copy(description = ""),
            sampleArticles[2].copy(description = "Excerpt: Opening paragraph from journal RSS.")
        )
        val filtered = FeedEngine.processFeed(
            articles = mixed,
            config = FeedConfig(maxDaysToKeep = 30, onlyWithAbstract = true),
            today = today
        )
        assertEquals(listOf("a3", "a1"), filtered.map { it.id })
    }

    @Test
    fun `prioritizes unseen filtered articles for enrichment even when onlyWithAbstract is enabled`() {
        val articles = listOf(
            sampleArticles[0].copy(id = "seen_high_if", description = ""), // lancet_id, IF 36.4, seen
            sampleArticles[1].copy(id = "new_top_if", description = ""),   // nejm, IF 96.2, unseen
            sampleArticles[2].copy(id = "new_low_if", description = ""),   // eid, IF 7.2, unseen
            sampleArticles[0].copy(id = "removed_item", description = ""), // removed -> excluded
            sampleArticles[3].copy(id = "too_old", description = "")       // older than 30d -> excluded
        )
        val config = FeedConfig(
            maxDaysToKeep = 30,
            sortOption = SortOption.IMPACT_FACTOR_DESC,
            removedArticleIds = setOf("removed_item"),
            onlyWithAbstract = true
        )
        val prioritized = FeedEngine.prioritizeForEnrichment(
            articles = articles,
            config = config,
            previouslySeenIds = setOf("seen_high_if"),
            today = today
        )
        // Unseen eligible items first (sorted by IF desc), then seen eligible items; removed/too_old excluded
        assertEquals(listOf("new_top_if", "new_low_if", "seen_high_if"), prioritized.map { it.id })
    }

    @Test
    fun `parses author keywords from Europe PMC and PubMed without defeating onlyWithAbstract filter`() {
        val mockJson = """
            {
              "hitCount": 1,
              "resultList": {
                "result": [
                  {
                    "id": "43242110",
                    "pmid": "43242110",
                    "doi": "10.1093/infdis/jiag501",
                    "title": "Baloxavir Treatment of Children With Influenza.",
                    "abstractText": "",
                    "firstPublicationDate": "2026-12-26",
                    "journalInfo": { "journal": { "title": "The Journal of Infectious Diseases", "issn": "0022-1899" } },
                    "keywordList": { "keyword": ["Complications", "Oseltamivir", "oseltamivir", "Baloxavir Marboxil"] }
                  }
                ]
              }
            }
        """.trimIndent()

        val parsed = EuropePmcClient().parseResponseJson(mockJson)
        assertEquals(1, parsed.size)
        val article = parsed.first()
        assertEquals(listOf("Complications", "Oseltamivir", "Baloxavir Marboxil"), article.keywords)

        // Keywords: heading is bolded by FeedEngine
        val displayText = "Keywords: ${article.keywords.joinToString(" · ")}"
        val headings = FeedEngine.findAbstractSectionRanges(displayText)
            .map { displayText.substring(it.first, it.last + 1) }
        assertEquals(listOf("Keywords:"), headings)

        // Search matches keywords, while onlyWithAbstract still excludes keyword-only items
        val searchResult = FeedEngine.processFeed(
            articles = listOf(article),
            config = FeedConfig(maxDaysToKeep = 30, onlyWithAbstract = false),
            searchQuery = "oseltamivir",
            today = today
        )
        assertEquals(1, searchResult.size)

        val abstractOnlyResult = FeedEngine.processFeed(
            articles = listOf(article),
            config = FeedConfig(maxDaysToKeep = 30, onlyWithAbstract = true),
            today = today
        )
        assertTrue(abstractOnlyResult.isEmpty())

        // PubMed XML <Keyword> extraction
        val pubMedXml = """
            <PubmedArticleSet>
              <PubmedArticle>
                <MedlineCitation>
                  <PMID Version="1">43226670</PMID>
                  <Article><ArticleTitle>Structural Vulnerability.</ArticleTitle></Article>
                  <KeywordList>
                    <Keyword>Tuberculosis</Keyword>
                    <Keyword>HIV</Keyword>
                    <Keyword>hiv</Keyword>
                  </KeywordList>
                </MedlineCitation>
              </PubmedArticle>
            </PubmedArticleSet>
        """.trimIndent()
        val pmBatch = AuthorMetricsClient.parsePubMedXml(pubMedXml)
        assertEquals(listOf("Tuberculosis", "HIV"), pmBatch.keywordsByPmid["43226670"])
    }

    @Test
    fun `builds single article share text with title and url`() {
        val shareText = FeedEngine.buildArticleShareText(sampleArticles[0])
        assertEquals(
            "Carbapenem-Resistant Klebsiella Surveillance\nhttps://doi.org/10.1016/test1",
            shareText
        )

        val trimmedShareText = FeedEngine.buildArticleShareText(
            sampleArticles[0].copy(
                title = "  Antimicrobial Stewardship  ",
                fullTextUrl = "  https://pubmed.ncbi.nlm.nih.gov/12345/  "
            )
        )
        assertEquals(
            "Antimicrobial Stewardship\nhttps://pubmed.ncbi.nlm.nih.gov/12345/",
            trimmedShareText
        )
    }

    @Test
    fun `enriches TLDR via Semantic Scholar batch API and matches it in search`() = runTest {
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/paper/batch") -> MockResponse().setResponseCode(200).setBody(
                        """
                        [
                          {
                            "tldr": { "text": "Combination therapy cut 28-day ICU mortality by 32% in carbapenem-resistant sepsis." },
                            "authors": [
                              { "authorId": "111", "name": "Elena Rossi", "hIndex": 18 }
                            ]
                          }
                        ]
                        """.trimIndent()
                    )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        server.start()

        try {
            val client = AuthorMetricsClient(
                batchUrl = server.url("/paper/batch").toString(),
                openAlexWorksUrl = server.url("/openalex/works").toString(),
                pubMedEfetchUrl = server.url("/pubmed/efetch").toString(),
                crossrefWorksUrl = server.url("/crossref/works").toString(),
                epmcFullTextBaseUrl = server.url("/epmc").toString(),
                journalRssFeeds = emptyMap()
            )
            val input = listOf(
                sampleArticles[0].copy(
                    id = "s2_tldr",
                    doi = "10.1016/tldr-test",
                    firstAuthor = "Elena Rossi",
                    firstAuthorHIndex = null,
                    tldr = null
                )
            )
            val enriched = client.enrichFirstAuthors(input)
            assertEquals(1, enriched.size)
            val item = enriched.first()
            // Full abstract is preserved while TL;DR is populated separately
            assertEquals(sampleArticles[0].description, item.description)
            assertEquals(
                "Combination therapy cut 28-day ICU mortality by 32% in carbapenem-resistant sepsis.",
                item.tldr
            )
            assertEquals(18, item.firstAuthorHIndex)

            // Search matches TL;DR
            assertEquals(
                1,
                FeedEngine.processFeed(
                    articles = enriched,
                    config = FeedConfig(maxDaysToKeep = 30),
                    searchQuery = "ICU mortality by 32%",
                    today = today
                ).size
            )
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `fetches and sorts citing articles from Europe PMC citations endpoint`() = runTest {
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return if (path.startsWith("/europepmc/webservices/rest/MED/43242110/citations")) {
                    MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "hitCount": 4,
                          "citationList": {
                            "citation": [
                              {
                                "id": "PPR9001",
                                "source": "PPR",
                                "title": "Preprint Follow-up on Pediatric Antivirals.",
                                "authorString": "Kim J, Park S.",
                                "journalAbbreviation": "medRxiv",
                                "pubYear": "2025",
                                "citedByCount": 1
                              },
                              {
                                "id": "44100222",
                                "source": "MED",
                                "title": "Multicenter Validation of Baloxavir in Children.",
                                "authorString": "Patel R, Chen L.",
                                "journalAbbreviation": "Clin Infect Dis",
                                "pubYear": 2026,
                                "citedByCount": 7
                              }
                            ]
                          }
                        }
                        """.trimIndent()
                    )
                } else {
                    MockResponse().setResponseCode(404)
                }
            }
        }
        server.start()

        try {
            val client = EuropePmcClient(
                baseUrl = server.url("/europepmc/webservices/rest/search").toString()
            )
            val result = client.fetchCitations(
                sampleArticles[0].copy(pmid = "43242110", pmcid = null, citedByCount = 4)
            )
            assertNull(result.errorMessage)
            assertEquals(4, result.totalCount)
            assertEquals(2, result.citations.size)
            // Newest citing article sorted first
            assertEquals("Multicenter Validation of Baloxavir in Children", result.citations[0].title)
            assertEquals("2026", result.citations[0].pubYear)
            assertEquals(7, result.citations[0].citedByCount)
            assertEquals("https://pubmed.ncbi.nlm.nih.gov/44100222/", result.citations[0].url)

            assertEquals("Preprint Follow-up on Pediatric Antivirals", result.citations[1].title)
            assertEquals("2025", result.citations[1].pubYear)
            assertEquals("https://europepmc.org/article/PPR/PPR9001", result.citations[1].url)

            // Missing both PMID and PMCID returns helpful message without crashing
            val missingIdResult = client.fetchCitations(
                sampleArticles[0].copy(pmid = null, pmcid = null, citedByCount = 2)
            )
            assertTrue(missingIdResult.citations.isEmpty())
            assertNotNull(missingIdResult.errorMessage)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `preserves first author affiliation and ORCID and builds all researcher profile links`() {
        val mockJson = """
            {
              "hitCount": 1,
              "resultList": {
                "result": [
                  {
                    "id": "55001",
                    "pmid": "55001",
                    "doi": "10.1093/cid/auth1",
                    "title": "Antifungal Stewardship in ICU Patients.",
                    "abstractText": "Prospective cohort.",
                    "firstPublicationDate": "2026-12-28",
                    "journalInfo": { "journal": { "title": "Clinical Infectious Diseases", "issn": "1058-4838" } },
                    "authorList": {
                      "author": [
                        {
                          "fullName": "Noa Ben-David",
                          "authorId": { "type": "ORCID", "value": "0000-0002-1825-0097" },
                          "authorAffiliationDetailsList": {
                            "authorAffiliation": [
                              { "affiliation": "Department of Infectious Diseases, Tel Aviv Sourasky Medical Center, Israel." }
                            ]
                          }
                        }
                      ]
                    }
                  }
                ]
              }
            }
        """.trimIndent()

        val parsed = EuropePmcClient().parseResponseJson(mockJson).single()
        assertEquals(
            "Department of Infectious Diseases, Tel Aviv Sourasky Medical Center, Israel",
            parsed.firstAuthorAffiliation
        )
        assertEquals("IL", parsed.firstAuthorCountryCode)
        assertEquals("https://orcid.org/0000-0002-1825-0097", parsed.firstAuthorOrcidUrl)

        // Even after Semantic Scholar updates firstAuthorProfileUrl, both ORCID and S2 links are preserved
        val withS2 = parsed.copy(
            firstAuthorProfileUrl = "https://www.semanticscholar.org/author/1741101",
            firstAuthorHIndex = 24
        )
        val initial = FeedEngine.buildInitialAuthorProfile(withS2)
        assertEquals("Noa Ben-David", initial.name)
        assertEquals("IL", initial.countryCode)
        assertEquals(24, initial.hIndex)
        assertEquals(
            "Department of Infectious Diseases, Tel Aviv Sourasky Medical Center, Israel",
            initial.affiliation
        )
        assertEquals("https://www.semanticscholar.org/author/1741101", initial.semanticScholarUrl)
        assertEquals("https://orcid.org/0000-0002-1825-0097", initial.orcidUrl)
        assertTrue(initial.pubMedUrl.startsWith("https://pubmed.ncbi.nlm.nih.gov/?term="))
        assertTrue(initial.googleScholarUrl.startsWith("https://scholar.google.com/scholar?q=author"))
        assertEquals("1741101", FeedEngine.extractSemanticScholarAuthorId(withS2.firstAuthorProfileUrl))
        assertEquals("0000-0002-1825-0097", FeedEngine.extractOrcidId(withS2.firstAuthorOrcidUrl))
    }

    @Test
    fun `fetches Semantic Scholar author details and excludes current article`() = runTest {
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return if (path.startsWith("/author/1741101")) {
                    MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "authorId": "1741101",
                          "name": "Elena Vance",
                          "url": "https://www.semanticscholar.org/author/1741101",
                          "affiliations": ["University of Oxford"],
                          "paperCount": 82,
                          "citationCount": 3420,
                          "hIndex": 31,
                          "externalIds": { "ORCID": "0000-0001-2345-6789" },
                          "papers": [
                            {
                              "paperId": "current-paper",
                              "title": "Carbapenem-Resistant Klebsiella Surveillance",
                              "venue": "The Lancet Infectious Diseases",
                              "year": 2026,
                              "citationCount": 5,
                              "externalIds": { "DOI": "10.1016/test1" }
                            },
                            {
                              "paperId": "older-paper",
                              "title": "Beta-Lactamase Inhibitor Stewardship",
                              "venue": "Clin Infect Dis",
                              "year": 2024,
                              "citationCount": 42,
                              "externalIds": { "PubMed": "38000111" }
                            },
                            {
                              "paperId": "newer-paper",
                              "title": "Rapid Sepsis Genomics in Referral ICUs",
                              "venue": "Nature Microbiology",
                              "year": 2025,
                              "citationCount": 19,
                              "externalIds": { "DOI": "10.1038/sepsis2025" }
                            }
                          ]
                        }
                        """.trimIndent()
                    )
                } else {
                    MockResponse().setResponseCode(404)
                }
            }
        }
        server.start()

        try {
            val client = AuthorMetricsClient(
                authorDetailsBaseUrl = server.url("/author").toString()
            )
            val result = client.fetchAuthorDetails(
                authorId = "1741101",
                excludeArticle = sampleArticles[0].copy(doi = "10.1016/test1")
            )
            assertNull(result.errorMessage)
            assertEquals("University of Oxford", result.affiliation)
            assertEquals(31, result.hIndex)
            assertEquals(82, result.paperCount)
            assertEquals(3420, result.citationCount)
            assertEquals("https://orcid.org/0000-0001-2345-6789", result.orcidUrl)
            // Current paper excluded; remaining papers sorted newest-first
            assertEquals(2, result.papers.size)
            assertEquals("Rapid Sepsis Genomics in Referral ICUs", result.papers[0].title)
            assertEquals("https://doi.org/10.1038/sepsis2025", result.papers[0].url)
            assertEquals("Beta-Lactamase Inhibitor Stewardship", result.papers[1].title)
            assertEquals("https://pubmed.ncbi.nlm.nih.gov/38000111/", result.papers[1].url)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `fetches author papers from Europe PMC via ORCID exact query and name fallback`() = runTest {
        val recordedQueries = mutableListOf<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                recordedQueries.add(request.requestUrl?.queryParameter("query").orEmpty())
                return MockResponse().setResponseCode(200).setBody(
                    """
                    {
                      "hitCount": 12,
                      "resultList": {
                        "result": [
                          {
                            "id": "current1",
                            "pmid": "90001",
                            "doi": "10.1016/test1",
                            "title": "Carbapenem-Resistant Klebsiella Surveillance.",
                            "journalTitle": "Lancet Infect Dis",
                            "pubYear": "2026",
                            "citedByCount": 0
                          },
                          {
                            "id": "other1",
                            "pmid": "88002",
                            "doi": "10.1093/cid/other2",
                            "title": "Ceftazidime-Avibactam Outcomes in Bacteremia.",
                            "journalTitle": "Clin Infect Dis",
                            "pubYear": "2025",
                            "citedByCount": 14
                          }
                        ]
                      }
                    }
                    """.trimIndent()
                )
            }
        }
        server.start()

        try {
            val client = EuropePmcClient(
                baseUrl = server.url("/europepmc/webservices/rest/search").toString()
            )
            val current = sampleArticles[0].copy(pmid = "90001", doi = "10.1016/test1")

            val orcidResult = client.fetchAuthorPapers(current, orcidId = "0000-0002-1825-0097")
            assertNull(orcidResult.errorMessage)
            assertFalse(orcidResult.isNameSearchFallback)
            assertEquals(12, orcidResult.totalCount)
            assertEquals(1, orcidResult.papers.size)
            assertEquals("Ceftazidime-Avibactam Outcomes in Bacteremia", orcidResult.papers[0].title)
            assertEquals("https://doi.org/10.1093/cid/other2", orcidResult.papers[0].url)

            val nameResult = client.fetchAuthorPapers(current, orcidId = null)
            assertTrue(nameResult.isNameSearchFallback)
            assertEquals(1, nameResult.papers.size)

            assertEquals("AUTHORID:\"0000-0002-1825-0097\"", recordedQueries[0])
            assertEquals("AUTH:\"Elena Vance\"", recordedQueries[1])
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `formatCompactDate returns concise relative or calendar dates`() {
        assertEquals("Today", FeedEngine.formatCompactDate("2026-12-26", today = today))
        assertEquals("Yesterday", FeedEngine.formatCompactDate("2026-12-25", today = today))
        assertEquals("6d ago", FeedEngine.formatCompactDate("2026-12-20", today = today))
        assertEquals("Dec 10", FeedEngine.formatCompactDate("2026-12-10", today = today))
        assertEquals("Oct 1, 2025", FeedEngine.formatCompactDate("2025-10-01", today = today))
    }

    @Test
    fun `isHighSignalPublicationType hides generic ARTICLE badge`() {
        assertFalse(FeedEngine.isHighSignalPublicationType(null))
        assertFalse(FeedEngine.isHighSignalPublicationType(""))
        assertFalse(FeedEngine.isHighSignalPublicationType("ARTICLE"))
        assertFalse(FeedEngine.isHighSignalPublicationType(" article "))
        assertTrue(FeedEngine.isHighSignalPublicationType("RCT"))
        assertTrue(FeedEngine.isHighSignalPublicationType("META"))
        assertTrue(FeedEngine.isHighSignalPublicationType("GUIDE"))
        assertTrue(FeedEngine.isHighSignalPublicationType("RETRACTION"))
    }

    @Test
    fun `processFeed supports quick journal and category filters`() {
        val config = FeedConfig(maxDaysToKeep = 30)
        val byJournal = FeedEngine.processFeed(
            articles = sampleArticles,
            config = config,
            today = today,
            quickJournalId = "nejm"
        )
        assertEquals(listOf("a2"), byJournal.map { it.id })

        val byCategory = FeedEngine.processFeed(
            articles = sampleArticles,
            config = config,
            today = today,
            quickCategoryId = "mycology"
        )
        assertEquals(listOf("a3"), byCategory.map { it.id })
    }

    @Test
    fun `filterAndSortSaved searches and sorts independently`() {
        val byImpact = FeedEngine.filterAndSortSaved(
            articles = sampleArticles,
            sortOption = SortOption.IMPACT_FACTOR_DESC,
            searchQuery = ""
        )
        assertEquals(listOf("a2", "a1", "a4", "a3"), byImpact.map { it.id })

        val searched = FeedEngine.filterAndSortSaved(
            articles = sampleArticles,
            sortOption = SortOption.PUBLISH_DATE_DESC,
            searchQuery = "klebsiella"
        )
        assertEquals(listOf("a1"), searched.map { it.id })
    }

    @Test
    fun `resolveMostVisibleArticleIndex picks main card in viewport over outgoing top card`() {
        // Header at list index 0; article 0 only has 140px left at top; article 1 fills 660px; divider at raw index 2; article 2 below
        val visible = listOf(
            Triple(1, -500, 640), // article 0: visible [0..140] = 140px
            Triple(2, 160, 680),  // article 1: visible [160..840] = 680px
            Triple(3, 860, 48),   // divider (raw index 2) -> skipped
            Triple(4, 920, 500)   // article 2: visible [920..1000] = 80px
        )
        val picked = com.contagious.app.ui.screens.resolveMostVisibleArticleIndex(
            visibleItemMetrics = visible,
            viewportStart = 0,
            viewportEnd = 1000,
            headerItemCount = 1,
            dividerIndex = 2,
            articleCount = 4
        )
        assertEquals(1, picked)

        // When scrolled past the divider, maps list index 4 -> article index 2 cleanly
        val pastDivider = listOf(
            Triple(3, -10, 48),   // divider -> skipped
            Triple(4, 50, 700),   // article 2: visible [50..750] = 700px
            Triple(5, 770, 500)   // article 3: visible [770..1000] = 230px
        )
        val pickedAfterDivider = com.contagious.app.ui.screens.resolveMostVisibleArticleIndex(
            visibleItemMetrics = pastDivider,
            viewportStart = 0,
            viewportEnd = 1000,
            headerItemCount = 1,
            dividerIndex = 2,
            articleCount = 4
        )
        assertEquals(2, pickedAfterDivider)
    }

    @Test
    fun `swapping ActiveSpecialty isolates catalog, classification, share header, and Europe PMC queries`() = runTest {
        val original = com.contagious.app.specialty.ActiveSpecialty.current
        val recordedQueries = java.util.concurrent.CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                recordedQueries.add(request.requestUrl?.queryParameter("query").orEmpty())
                return MockResponse().setResponseCode(200).setBody("""{"hitCount":0,"resultList":{"result":[]}}""")
            }
        }
        server.start()

        val pediatricsConfig = object : com.contagious.app.specialty.SpecialtyConfig {
            override val id = "pediatrics"
            override val appName = "PEDIATRIX"
            override val disciplineName = "Pediatrics"
            override val topicsSectionTitle = "Pediatrics Topics"
            override val shareSavedSubject = "PEDIATRIX — Saved Articles"
            override val shareSavedHeaderPrefix = "PEDIATRIX — Saved Pediatrics Articles"
            override val supportMessage = "Free pediatrics reader."
            override val supportButtonLabel = "Support"
            override val supportUrl = "https://example.org"
            override val preferencesStoreName = "pediatrix_prefs"
            override val userAgent = "PEDIATRIX-Android/1.0"
            override val politePoolMailto = "pediatrix@example.org"
            override val defaultBannerResId = com.contagious.app.R.drawable.contagious_top_banner
            override val bannerContentDescription = "PEDIATRIX — Pediatrics Research"
            override val countryBannerBaseUrls = emptyList<String>()
            override val fallbackCategoryId = "general_peds"
            override val generalMedicineScopeQuery = "(pediatric OR neonatal OR child)"
            override val journalRssFeeds = emptyMap<String, List<String>>()
            override val categories = listOf(
                com.contagious.app.model.DiseaseCategory(
                    id = "neonatology",
                    name = "Neonatology",
                    shortName = "NICU",
                    description = "Preterm and neonatal care",
                    queryTerms = listOf("neonatal", "preterm"),
                    matchKeywords = listOf("neonate", "neonatal", "preterm", "nicu")
                ),
                com.contagious.app.model.DiseaseCategory(
                    id = "general_peds",
                    name = "General Pediatrics",
                    shortName = "General",
                    description = "General child health",
                    queryTerms = listOf("pediatric"),
                    matchKeywords = listOf("pediatric", "child")
                )
            )
            override val journals = listOf(
                com.contagious.app.model.ScientificJournal(
                    id = "pediatrics_aap",
                    name = "Pediatrics",
                    shortCode = "PEDS",
                    mastheadSubtitle = "AAP",
                    publisher = "AAP",
                    issn = "0031-4005",
                    eIssn = "1098-4275",
                    impactFactor = 6.2,
                    isGeneralMedicine = false,
                    isOpenAccess = false,
                    primaryColorHex = 0xFF004B87,
                    accentColorHex = 0xFF38BDF8
                ),
                com.contagious.app.model.ScientificJournal(
                    id = "nejm",
                    name = "New England Journal of Medicine",
                    shortCode = "NEJM",
                    mastheadSubtitle = "N ENGL J MED",
                    publisher = "MMS",
                    issn = "0028-4793",
                    eIssn = "1533-4406",
                    impactFactor = 96.2,
                    isGeneralMedicine = true,
                    isOpenAccess = false,
                    primaryColorHex = 0xFF8C1D40,
                    accentColorHex = 0xFFF3D03E
                )
            )
            override fun buildOfflineSampleArticles(today: LocalDate): List<Article> = listOf(
                sampleArticles[0].copy(
                    id = "peds_sample_1",
                    title = "Preterm NICU Oxygenation Trial",
                    journalId = "pediatrics_aap",
                    journalName = "Pediatrics",
                    categoryIds = listOf("neonatology")
                )
            )
        }

        try {
            com.contagious.app.specialty.ActiveSpecialty.current = pediatricsConfig

            assertEquals(listOf("neonatology", "general_peds"), ContagiousCatalog.categories.map { it.id })
            assertEquals("Pediatrics", ContagiousCatalog.matchJournal("0031-4005", null, null)?.name)
            assertEquals(listOf("neonatology"), ContagiousCatalog.classifyCategories("Preterm NICU outcomes", ""))
            assertEquals(listOf("general_peds"), ContagiousCatalog.classifyCategories("Unrelated title", ""))

            val samples = com.contagious.app.data.OfflineSampleData.buildSampleArticles(today)
            assertEquals(listOf("peds_sample_1"), samples.map { it.id })

            val shareText = FeedEngine.buildSavedArticlesShareText(samples, today)
            assertTrue(shareText.startsWith("PEDIATRIX — Saved Pediatrics Articles ($today)"))

            val client = EuropePmcClient(baseUrl = server.url("/europepmc/webservices/rest/search").toString())
            client.fetchRecentArticles(
                config = FeedConfig(
                    selectedCategoryIds = ContagiousCatalog.defaultCategoryIds,
                    selectedJournalIds = ContagiousCatalog.defaultJournalIds,
                    maxDaysToKeep = 7
                ),
                today = today
            )
            assertTrue(recordedQueries.any { it.contains("(pediatric OR neonatal OR child)") })
            assertFalse(recordedQueries.any { it.contains("carbapenem") || it.contains("mpox") })
        } finally {
            com.contagious.app.specialty.ActiveSpecialty.current = original
            server.shutdown()
        }
    }

    @Test
    fun `ArticleFileStore persists cached articles, saved articles, and saved notes atomically`() = runTest {
        val tempDir = kotlin.io.path.createTempDirectory("contagious_file_store_test").toFile()
        try {
            val store = com.contagious.app.data.ArticleFileStore(tempDir)
            assertFalse(store.hasCachedArticlesFile())
            assertFalse(store.hasSavedArticlesFile())
            assertTrue(store.readCachedArticles().isEmpty())
            assertTrue(store.readSavedArticles().isEmpty())
            assertTrue(store.readSavedNotes().isEmpty())

            // Cached articles respect maxRetained and clean up temp files
            store.writeCachedArticles(sampleArticles, maxRetained = 2)
            assertTrue(store.hasCachedArticlesFile())
            assertEquals(listOf("a1", "a2"), store.readCachedArticles().map { it.id })
            assertFalse(java.io.File(tempDir, "cached_articles.json.tmp").exists())

            // Saved articles atomic update
            val saved = store.updateSavedArticles { listOf(sampleArticles[0]) + it }
            assertTrue(store.hasSavedArticlesFile())
            assertEquals(listOf("a1"), saved.map { it.id })
            assertEquals(listOf("a1"), store.readSavedArticles().map { it.id })

            // Saved notes add, update, and delete
            store.updateSavedNotes { it + ("a1" to "Discuss at Friday ID conference") }
            assertEquals(mapOf("a1" to "Discuss at Friday ID conference"), store.readSavedNotes())

            store.updateSavedNotes { it - "a1" }
            assertTrue(store.readSavedNotes().isEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `watchlist keyword matching scans title, abstract, tldr, and keywords and filters feed`() {
        val watchlist = listOf("Klebsiella", "mRNA", "lenacapavir", "carbapenemase")
        val tldrArticle = sampleArticles[1].copy(
            id = "a_tldr",
            title = "Twice-Yearly HIV Prevention Study",
            description = "Multicenter clinical trial in high-risk cohorts.",
            tldr = "Twice-yearly lenacapavir achieved near-complete HIV protection."
        )
        val kwArticle = sampleArticles[0].copy(
            id = "a_kw",
            title = "Hospital Outbreak Report",
            description = "Genomic investigation of ward transmission.",
            keywords = listOf("carbapenemase", "stewardship")
        )

        assertEquals(
            listOf("Klebsiella", "carbapenemase"),
            FeedEngine.findMatchedWatchlistKeywords(sampleArticles[0], watchlist)
        )
        assertEquals(
            listOf("lenacapavir"),
            FeedEngine.findMatchedWatchlistKeywords(tldrArticle, watchlist)
        )
        assertEquals(
            listOf("carbapenemase"),
            FeedEngine.findMatchedWatchlistKeywords(kwArticle, watchlist)
        )

        val config = FeedConfig(
            selectedCategoryIds = emptySet(),
            selectedJournalIds = emptySet(),
            maxDaysToKeep = 30,
            watchlistKeywords = listOf("lenacapavir", "Klebsiella")
        )
        val allArticles = listOf(sampleArticles[0], sampleArticles[1], tldrArticle)

        val filtered = FeedEngine.processFeed(
            articles = allArticles,
            config = config,
            onlyWatchlistMatches = true,
            today = today
        )
        assertEquals(setOf("a1", "a_tldr"), filtered.map { it.id }.toSet())
    }

    @Test
    fun `saved article search matches text inside personal notes`() {
        val notes = mapOf(
            "a1" to "Present in Tuesday journal club on meropenem-vaborbactam",
            "a2" to "Check CDC seasonal guidance"
        )
        val result = FeedEngine.filterAndSortSaved(
            articles = sampleArticles.take(2),
            sortOption = SortOption.PUBLISH_DATE_DESC,
            searchQuery = "journal club",
            notesByArticleId = notes
        )
        assertEquals(listOf("a1"), result.map { it.id })

        val noMatch = FeedEngine.filterAndSortSaved(
            articles = sampleArticles.take(2),
            sortOption = SortOption.PUBLISH_DATE_DESC,
            searchQuery = "journal club",
            notesByArticleId = emptyMap()
        )
        assertTrue(noMatch.isEmpty())
    }

    @Test
    fun `shouldCommitCardSwipe blocks short flings and requires deliberate drag fraction`() {
        val width = 1000
        // Accidental short horizontal flicks during vertical scroll must not commit
        assertFalse(com.contagious.app.ui.components.shouldCommitCardSwipe(0f, width))
        assertFalse(com.contagious.app.ui.components.shouldCommitCardSwipe(120f, width))
        assertFalse(com.contagious.app.ui.components.shouldCommitCardSwipe(449f, width))
        assertFalse(com.contagious.app.ui.components.shouldCommitCardSwipe(-449f, width))

        // Deliberate drags (>= 45% of card width) commit in both LTR and RTL directions
        assertTrue(com.contagious.app.ui.components.shouldCommitCardSwipe(450f, width))
        assertTrue(com.contagious.app.ui.components.shouldCommitCardSwipe(620f, width))
        assertTrue(com.contagious.app.ui.components.shouldCommitCardSwipe(-450f, width))

        // Guard against unmeasured layout or non-finite offsets
        assertFalse(com.contagious.app.ui.components.shouldCommitCardSwipe(500f, 0))
        assertFalse(com.contagious.app.ui.components.shouldCommitCardSwipe(Float.NaN, width))
    }

    @Test
    fun `quickPublicationType filters feed by study type and hideLettersAndEditorials excludes commentary`() {
        val mixed = listOf(
            sampleArticles[0].copy(id = "t_rct", publicationType = "RCT"),
            sampleArticles[1].copy(id = "t_meta", publicationType = "META"),
            sampleArticles[0].copy(id = "t_guide", publicationType = "GUIDE"),
            sampleArticles[1].copy(id = "t_letter", publicationType = "LETTER"),
            sampleArticles[0].copy(id = "t_editorial", publicationType = "EDITORIAL"),
            sampleArticles[1].copy(id = "t_article", publicationType = "ARTICLE")
        )

        val baseConfig = FeedConfig(
            selectedCategoryIds = emptySet(),
            selectedJournalIds = emptySet(),
            maxDaysToKeep = 30
        )

        // Tap-to-filter by study type (case-insensitive)
        val rctOnly = FeedEngine.processFeed(
            articles = mixed,
            config = baseConfig,
            quickPublicationType = "rct",
            today = today
        )
        assertEquals(listOf("t_rct"), rctOnly.map { it.id })

        val metaOnly = FeedEngine.processFeed(
            articles = mixed,
            config = baseConfig,
            quickPublicationType = "META",
            today = today
        )
        assertEquals(listOf("t_meta"), metaOnly.map { it.id })

        // Hide letters & editorials excludes LETTER and EDITORIAL while keeping evidence/research articles
        assertTrue(FeedEngine.isLetterOrEditorial("LETTER"))
        assertTrue(FeedEngine.isLetterOrEditorial("editorial"))
        assertFalse(FeedEngine.isLetterOrEditorial("RCT"))
        assertFalse(FeedEngine.isLetterOrEditorial("GUIDE"))
        assertFalse(FeedEngine.isLetterOrEditorial("ARTICLE"))

        val hideConfig = baseConfig.copy(hideLettersAndEditorials = true)
        val withoutCommentary = FeedEngine.processFeed(
            articles = mixed,
            config = hideConfig,
            today = today
        )
        assertEquals(
            setOf("t_rct", "t_meta", "t_guide", "t_article"),
            withoutCommentary.map { it.id }.toSet()
        )
    }

    @Test
    fun `findHighlightRanges finds case-insensitive non-overlapping ranges with longer term precedence`() {
        val text = "Carbapenem-resistant Klebsiella pneumoniae and carbapenemase outbreaks."
        val ranges = FeedEngine.findHighlightRanges(
            text = text,
            terms = listOf("a", "carbapenem", "carbapenemase", "Klebsiella")
        )
        val matchedSubstrings = ranges.map { text.substring(it) }
        assertEquals(listOf("Carbapenem", "Klebsiella", "carbapenemase"), matchedSubstrings)
    }

    @Test
    fun `buildSavedArticlesShareText includes personal notes when present and omits when blank`() {
        val articles = sampleArticles.take(2)
        val shareText = FeedEngine.buildSavedArticlesShareText(
            articles = articles,
            today = today,
            notesByArticleId = mapOf(
                "a1" to "Discuss at Friday ID conference",
                "a2" to "   "
            )
        )
        assertTrue(shareText.contains("1. ${articles[0].title}\nNote: Discuss at Friday ID conference\n${articles[0].fullTextUrl}"))
        assertTrue(shareText.contains("2. ${articles[1].title}\n${articles[1].fullTextUrl}"))
        assertFalse(shareText.contains("Note:    "))
    }

    @Test
    fun `selectNewWatchlistDigestMatches returns only unseen and unnotified watchlist matches within 7 days`() {
        val recentMatch = sampleArticles[0].copy(
            id = "w_new",
            title = "H5N1 Avian Influenza Surveillance",
            publishedDateIso = today.minusDays(2).toString()
        )
        val alreadySeenMatch = sampleArticles[0].copy(
            id = "w_seen",
            title = "H5N1 Household Transmission",
            publishedDateIso = today.minusDays(1).toString()
        )
        val alreadyNotifiedMatch = sampleArticles[0].copy(
            id = "w_notified",
            title = "H5N1 Antiviral Susceptibility",
            publishedDateIso = today.minusDays(1).toString()
        )
        val staleMatch = sampleArticles[0].copy(
            id = "w_old",
            title = "H5N1 Retrospective Analysis",
            publishedDateIso = today.minusDays(12).toString()
        )
        val nonMatch = sampleArticles[1].copy(
            id = "w_other",
            title = "Seasonal RSV Vaccine Trial",
            publishedDateIso = today.minusDays(1).toString()
        )

        val config = FeedConfig(
            selectedCategoryIds = emptySet(),
            selectedJournalIds = emptySet(),
            maxDaysToKeep = 30,
            watchlistKeywords = listOf("H5N1")
        )
        val digest = FeedEngine.selectNewWatchlistDigestMatches(
            articles = listOf(recentMatch, alreadySeenMatch, alreadyNotifiedMatch, staleMatch, nonMatch),
            config = config,
            seenArticleIds = setOf("w_seen"),
            alreadyNotifiedIds = setOf("w_notified"),
            today = today
        )
        assertEquals(listOf("w_new"), digest.map { it.id })

        val emptyWatchlistDigest = FeedEngine.selectNewWatchlistDigestMatches(
            articles = listOf(recentMatch),
            config = config.copy(watchlistKeywords = emptyList()),
            seenArticleIds = emptySet(),
            alreadyNotifiedIds = emptySet(),
            today = today
        )
        assertTrue(emptyWatchlistDigest.isEmpty())
    }

    @Test
    fun `SpecialtyConfig exposes specialty journal filter labels and notification channel defaults`() {
        val idConfig = com.contagious.app.specialty.InfectiousDiseasesConfig
        assertEquals("ID Specialty", idConfig.specialtyFilterChipLabel)
        assertEquals("ID-scoped", idConfig.generalMedicineScopeBadgeLabel)
        assertEquals("infectious_diseases_watchlist_digest", idConfig.notificationChannelId)
        assertEquals("CONTAGIOUS Watchlist Digest", idConfig.notificationChannelName)
    }

    @Test
    fun `detectCountryCode maps New South Wales to AU and Wales to GB-WLS`() {
        val resolver = com.contagious.app.ui.components.CountryFlagColors
        assertEquals("AU", resolver.detectCountryCode("University of New South Wales, Sydney, Australia"))
        assertEquals("AU", resolver.detectCountryCode("Kirby Institute, University of New South Wales"))
        assertEquals("AU", resolver.detectCountryCode("NSW Health Pathology, Randwick"))
        assertEquals("GB-WLS", resolver.detectCountryCode("Cardiff University, Wales, United Kingdom"))
        assertEquals("GB-WLS", resolver.detectCountryCode("Cardiff University, United Kingdom"))
        assertEquals("GB-WLS", resolver.detectCountryCode("Public Health Wales, Swansea"))
        assertEquals("GB-SCT", resolver.detectCountryCode("University of Edinburgh, United Kingdom"))
        assertEquals("GB-NIR", resolver.detectCountryCode("Queen's University Belfast, UK"))
    }

    @Test
    fun `detectCountryCode avoids common biomedical affiliation false positives`() {
        val resolver = com.contagious.app.ui.components.CountryFlagColors
        // Beth Israel -> US, not IL
        assertEquals("US", resolver.detectCountryCode("Beth Israel Deaconess Medical Center, Boston, MA, USA"))
        assertEquals("US", resolver.detectCountryCode("Mount Sinai Beth Israel, New York"))
        assertEquals("IL", resolver.detectCountryCode("Tel Aviv Sourasky Medical Center, Tel Aviv, Israel"))

        // US/CA cities that share names with UK or other countries
        assertEquals("US", resolver.detectCountryCode("Broad Institute, Cambridge, MA"))
        assertEquals("US", resolver.detectCountryCode("University of Alabama at Birmingham, AL"))
        assertEquals("US", resolver.detectCountryCode("New England Medical Center, Boston"))
        assertEquals("CA", resolver.detectCountryCode("Western University, London, Ontario, Canada"))
        assertEquals("CA", resolver.detectCountryCode("Western University, London, Ontario"))
        assertEquals("US", resolver.detectCountryCode("Dartmouth-Hitchcock Medical Center, Lebanon, NH"))
        assertEquals("US", resolver.detectCountryCode("University of Georgia, Athens, GA"))
        assertEquals("US", resolver.detectCountryCode("University of New Mexico, Albuquerque, NM"))
        assertEquals("US", resolver.detectCountryCode("USAMRIID, Aberdeen Proving Ground, MD 21010"))
        assertEquals("US", resolver.detectCountryCode("Hoag Hospital, Newport Beach, CA"))

        // Hong Kong & Taiwan take precedence over China
        assertEquals("HK", resolver.detectCountryCode("The University of Hong Kong, Hong Kong, China"))
        assertEquals("TW", resolver.detectCountryCode("National Taiwan University, Taipei, Taiwan"))

        // Genuine non-US institutions still resolve accurately
        assertEquals("GB", resolver.detectCountryCode("University of Cambridge"))
        assertEquals("GB", resolver.detectCountryCode("University of Birmingham"))
        assertEquals("LB", resolver.detectCountryCode("American University of Beirut, Lebanon"))
        assertEquals("GR", resolver.detectCountryCode("National and Kapodistrian University of Athens"))
        assertEquals("MX", resolver.detectCountryCode("UNAM, Mexico City, Mexico"))

        // Generic words & lowercase tokens do not false-match
        assertNull(resolver.detectCountryCode("Department of Medicine, in collaboration with split-dose study group"))
        assertNull(resolver.detectCountryCode("John Smith, MD, Clinical Research Group"))
    }

    @Test
    fun `detectCountryCode and refineCountryCode match universities and hospitals without explicit country`() {
        val resolver = com.contagious.app.ui.components.CountryFlagColors
        // UK universities & hospitals
        assertEquals("GB-SCT", resolver.detectCountryCode("University of Glasgow"))
        assertEquals("GB-SCT", resolver.detectCountryCode("MRC-University of Glasgow Centre for Virus Research"))
        assertEquals("GB-SCT", resolver.detectCountryCode("University of Aberdeen"))
        assertEquals("GB", resolver.detectCountryCode("University of Leicester"))
        assertEquals("GB", resolver.detectCountryCode("University Hospitals of Leicester NHS Trust"))
        assertEquals("GB", resolver.detectCountryCode("Glenfield Hospital"))
        assertEquals("GB", resolver.detectCountryCode("University of Leeds"))
        assertEquals("GB", resolver.detectCountryCode("University of Sheffield"))
        assertEquals("GB", resolver.detectCountryCode("University of Nottingham"))
        assertEquals("GB", resolver.detectCountryCode("University of Southampton"))
        assertEquals("GB", resolver.detectCountryCode("Imperial College Healthcare NHS Trust"))
        assertEquals("GB", resolver.detectCountryCode("Great Ormond Street Hospital"))
        assertEquals("GB", resolver.detectCountryCode("London School of Hygiene & Tropical Medicine"))

        // US, Israel, Europe, Asia, Australia, Canada universities & hospitals
        assertEquals("US", resolver.detectCountryCode("Mayo Clinic"))
        assertEquals("US", resolver.detectCountryCode("Massachusetts General Hospital"))
        assertEquals("US", resolver.detectCountryCode("Vanderbilt University Medical Center"))
        assertEquals("IL", resolver.detectCountryCode("Sheba Medical Center"))
        assertEquals("IL", resolver.detectCountryCode("Hadassah Medical Center"))
        assertEquals("IL-HOL", resolver.detectCountryCode("Edith Wolfson Medical Center"))
        assertEquals("DE", resolver.detectCountryCode("Charité - Universitätsmedizin"))
        assertEquals("FR", resolver.detectCountryCode("Institut Pasteur"))
        assertEquals("SE", resolver.detectCountryCode("Karolinska Institutet"))
        assertEquals("NL", resolver.detectCountryCode("Radboud University Medical Center"))
        assertEquals("CA", resolver.detectCountryCode("McGill University Health Centre"))
        assertEquals("AU", resolver.detectCountryCode("Peter Doherty Institute for Infection and Immunity"))

        // refineCountryCode upgrades GB -> GB-SCT / GB-WLS / GB-NIR and backfills null from affiliation
        assertEquals("GB-SCT", resolver.refineCountryCode("GB", "University of Glasgow"))
        assertEquals("GB", resolver.refineCountryCode("GB", "University of Leicester"))
        assertEquals("GB", resolver.refineCountryCode(null, "University of Leicester"))
        assertEquals("IL-HOL", resolver.refineCountryCode("IL", "Wolfson Medical Center"))
        assertEquals("DE", resolver.refineCountryCode("DE", "Unknown Institute"))
    }

    @Test
    fun `parseOpenAlexAuthorJson extracts and refines countryCode from institution`() {
        val client = AuthorMetricsClient()
        val glasgow = client.parseOpenAlexAuthorJson(
            """
            {
              "id": "https://openalex.org/A1",
              "display_name": "Ewan McGregor",
              "works_count": 20,
              "cited_by_count": 400,
              "summary_stats": { "h_index": 11 },
              "last_known_institutions": [
                { "display_name": "University of Glasgow", "country_code": "GB" }
              ]
            }
            """.trimIndent()
        )
        assertEquals("University of Glasgow", glasgow.affiliation)
        assertEquals("GB-SCT", glasgow.countryCode)

        val leicester = client.parseOpenAlexAuthorJson(
            """
            {
              "id": "https://openalex.org/A2",
              "display_name": "Priya Patel",
              "works_count": 15,
              "cited_by_count": 250,
              "summary_stats": { "h_index": 9 },
              "affiliations": [
                { "institution": { "display_name": "University of Leicester", "country_code": "GB" } }
              ]
            }
            """.trimIndent()
        )
        assertEquals("University of Leicester", leicester.affiliation)
        assertEquals("GB", leicester.countryCode)
    }

    @Test
    fun `EuropePmcClient detects country across multiple first-author affiliations`() {
        val mockJson = """
            {
              "resultList": {
                "result": [
                  {
                    "id": "40000001",
                    "pmid": "40000001",
                    "doi": "10.1093/cid/ciaf999",
                    "title": "Antimicrobial stewardship outcomes in acute respiratory infection",
                    "pubYear": "2026",
                    "firstPublicationDate": "2026-04-01",
                    "abstractText": "Cohort study of antimicrobial stewardship in hospitalized adults.",
                    "journalInfo": {
                      "journal": {
                        "title": "Clinical Infectious Diseases",
                        "issn": "1058-4838"
                      }
                    },
                    "authorList": {
                      "author": [
                        {
                          "firstName": "Sarah",
                          "lastName": "Patel",
                          "authorAffiliationDetailsList": {
                            "authorAffiliation": [
                              { "affiliation": "Department of Respiratory Sciences" },
                              { "affiliation": "University of Leicester" }
                            ]
                          }
                        }
                      ]
                    }
                  }
                ]
              }
            }
        """.trimIndent()
        val articles = EuropePmcClient().parseResponseJson(mockJson)
        assertEquals(1, articles.size)
        assertEquals("Department of Respiratory Sciences", articles.first().firstAuthorAffiliation)
        assertEquals("GB", articles.first().firstAuthorCountryCode)
    }

    @Test
    fun `resolveFirstAuthorCountries batches ORCID, DOI-to-author, and Semantic Scholar lookups`() = runTest {
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/authors") && path.contains("orcid%3A") || path.startsWith("/authors") && path.contains("orcid:") -> {
                        MockResponse().setBody(
                            """
                            {
                              "results": [
                                {
                                  "id": "https://openalex.org/A100",
                                  "orcid": "https://orcid.org/0000-0001-1111-2222",
                                  "last_known_institutions": [
                                    { "display_name": "University of Glasgow", "country_code": "GB" }
                                  ]
                                }
                              ]
                            }
                            """.trimIndent()
                        )
                    }
                    path.startsWith("/works") -> {
                        MockResponse().setBody(
                            """
                            {
                              "results": [
                                {
                                  "doi": "https://doi.org/10.1093/cid/ciaf777",
                                  "authorships": [
                                    {
                                      "author": { "id": "https://openalex.org/A200" },
                                      "countries": [],
                                      "institutions": []
                                    }
                                  ]
                                }
                              ]
                            }
                            """.trimIndent()
                        )
                    }
                    path.startsWith("/authors") && (path.contains("openalex%3A") || path.contains("openalex:")) -> {
                        MockResponse().setBody(
                            """
                            {
                              "results": [
                                {
                                  "id": "https://openalex.org/A200",
                                  "last_known_institutions": [
                                    { "display_name": "University of Leicester", "country_code": "GB" }
                                  ]
                                }
                              ]
                            }
                            """.trimIndent()
                        )
                    }
                    path.startsWith("/s2/author/998877") -> {
                        MockResponse().setBody(
                            """
                            {
                              "name": "Sam Taylor",
                              "affiliations": ["University of Leeds"],
                              "hIndex": 12,
                              "paperCount": 30,
                              "citationCount": 500,
                              "papers": []
                            }
                            """.trimIndent()
                        )
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        server.start()
        try {
            val client = AuthorMetricsClient(
                openAlexWorksUrl = server.url("/works").toString(),
                openAlexAuthorsBaseUrl = server.url("/authors").toString(),
                authorDetailsBaseUrl = server.url("/s2/author").toString()
            )
            val base = sampleArticles.first().copy(
                firstAuthorCountryCode = null,
                firstAuthorAffiliation = null,
                firstAuthorOrcidUrl = null,
                firstAuthorProfileUrl = null,
                doi = null
            )
            val artOrcid = base.copy(
                id = "a1",
                firstAuthorOrcidUrl = "https://orcid.org/0000-0001-1111-2222"
            )
            val artDoi = base.copy(
                id = "a2",
                doi = "10.1093/cid/ciaf777"
            )
            val artS2 = base.copy(
                id = "a3",
                firstAuthorProfileUrl = "https://www.semanticscholar.org/author/998877"
            )
            val resolved = client.resolveFirstAuthorCountries(listOf(artOrcid, artDoi, artS2))
                .associateBy { it.id }

            assertEquals("GB-SCT", resolved["a1"]?.firstAuthorCountryCode)
            assertEquals("University of Glasgow", resolved["a1"]?.firstAuthorAffiliation)
            assertEquals("GB", resolved["a2"]?.firstAuthorCountryCode)
            assertEquals("University of Leicester", resolved["a2"]?.firstAuthorAffiliation)
            assertEquals("GB", resolved["a3"]?.firstAuthorCountryCode)
            assertEquals("University of Leeds", resolved["a3"]?.firstAuthorAffiliation)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `fetchOpenAlexAuthorDetails resolves author metrics by ORCID and by DOI fallback`() = runTest {
        val server = MockWebServer()
        // 1. Direct ORCID lookup
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "id": "https://openalex.org/A5012345678",
                  "display_name": "Jane Doe",
                  "orcid": "https://orcid.org/0000-0001-2345-6789",
                  "works_count": 42,
                  "cited_by_count": 1350,
                  "summary_stats": { "h_index": 18 },
                  "last_known_institutions": [
                    { "display_name": "Johns Hopkins University", "country_code": "US" }
                  ]
                }
                """.trimIndent()
            )
        )
        // 2. DOI -> work authorships -> author lookup (with verified 0 h-index / citations)
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "results": [
                    {
                      "authorships": [
                        {
                          "author": {
                            "id": "https://openalex.org/A5099999999",
                            "display_name": "Alex Rivera"
                          }
                        }
                      ]
                    }
                  ]
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "id": "https://openalex.org/A5099999999",
                  "display_name": "Alex Rivera",
                  "orcid": "0000-0002-9876-5432",
                  "works_count": 3,
                  "cited_by_count": 0,
                  "summary_stats": { "h_index": 0 },
                  "affiliations": [
                    { "institution": { "display_name": "Hospital Clinic de Barcelona", "country_code": "ES" } }
                  ]
                }
                """.trimIndent()
            )
        )
        server.start()
        try {
            val client = AuthorMetricsClient(
                openAlexWorksUrl = server.url("/works").toString(),
                openAlexAuthorsBaseUrl = server.url("/authors").toString()
            )

            val byOrcid = client.fetchOpenAlexAuthorDetails(
                article = sampleArticles.first().copy(id = "oa1", doi = "10.1093/cid/ciaf001"),
                orcidId = "0000-0001-2345-6789"
            )
            assertNull(byOrcid.errorMessage)
            assertEquals(18, byOrcid.hIndex)
            assertEquals(42, byOrcid.paperCount)
            assertEquals(1350, byOrcid.citationCount)
            assertEquals("https://orcid.org/0000-0001-2345-6789", byOrcid.orcidUrl)
            assertEquals("Johns Hopkins University", byOrcid.affiliation)

            val byDoi = client.fetchOpenAlexAuthorDetails(
                article = sampleArticles.first().copy(id = "oa2", doi = "10.1093/cid/ciaf002"),
                orcidId = null
            )
            assertNull(byDoi.errorMessage)
            assertEquals(0, byDoi.hIndex)
            assertEquals(3, byDoi.paperCount)
            assertEquals(0, byDoi.citationCount)
            assertEquals("https://orcid.org/0000-0002-9876-5432", byDoi.orcidUrl)
            assertEquals("Hospital Clinic de Barcelona", byDoi.affiliation)

            val req1 = server.takeRequest()
            assertTrue(req1.path.orEmpty().startsWith("/authors/orcid:0000-0001-2345-6789"))
            val req2 = server.takeRequest()
            assertTrue(req2.path.orEmpty().contains("filter=doi%3A10.1093%2Fcid%2Fciaf002"))
            val req3 = server.takeRequest()
            assertTrue(req3.path.orEmpty().startsWith("/authors/A5099999999"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `EuropePmcClient fetchAuthorPapers falls back to author name when ORCID returns 0 papers`() = runTest {
        val server = MockWebServer()
        // First query (AUTHORID) returns 0 results
        server.enqueue(
            MockResponse().setBody(
                """{"hitCount":0,"resultList":{"result":[]}}"""
            )
        )
        // Fallback query (AUTH) returns another paper
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "hitCount": 2,
                  "resultList": {
                    "result": [
                      {
                        "id": "99990001",
                        "pmid": "99990001",
                        "doi": "10.1093/cid/other1",
                        "title": "Antimicrobial Stewardship Outcomes in ICU Patients",
                        "journalTitle": "Clinical Infectious Diseases",
                        "pubYear": "2025",
                        "citedByCount": 14
                      }
                    ]
                  }
                }
                """.trimIndent()
            )
        )
        server.start()
        try {
            val client = EuropePmcClient(baseUrl = server.url("/search").toString())
            val article = sampleArticles.first().copy(
                id = "epmc_fallback_1",
                firstAuthor = "Maria Garcia",
                doi = "10.1093/cid/current1"
            )
            val result = client.fetchAuthorPapers(
                article = article,
                orcidId = "0000-0003-1111-2222"
            )
            assertNull(result.errorMessage)
            assertTrue(result.isNameSearchFallback)
            assertEquals(1, result.papers.size)
            assertEquals("Antimicrobial Stewardship Outcomes in ICU Patients", result.papers.first().title)

            val firstReq = server.takeRequest().requestUrl?.queryParameter("query").orEmpty()
            val secondReq = server.takeRequest().requestUrl?.queryParameter("query").orEmpty()
            assertTrue(firstReq.contains("AUTHORID:\"0000-0003-1111-2222\""))
            assertTrue(secondReq.contains("AUTH:\"Maria Garcia\""))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `optional medical and life science journals are excluded from default preset and searchable by type-ahead`() {
        val defaultIds = ContagiousCatalog.defaultJournalIds
        val optionalJournals = ContagiousCatalog.optionalJournals
        assertTrue(optionalJournals.size >= 30)
        assertTrue(optionalJournals.none { it.id in defaultIds })
        assertTrue("bmj" !in defaultIds)
        assertTrue("nature" !in defaultIds)
        assertTrue("cell" !in defaultIds)
        assertTrue("lancet_id" in defaultIds)

        // All journal IDs across default + optional are unique
        val allIds = ContagiousCatalog.journals.map { it.id }
        assertEquals(allIds.size, allIds.toSet().size)

        // Blank query returns empty
        assertTrue(ContagiousCatalog.searchOptionalJournals("   ").isEmpty())

        // Exact shortCode / prefix match ranks first
        val bmjMatches = ContagiousCatalog.searchOptionalJournals("bmj")
        assertTrue(bmjMatches.isNotEmpty())
        assertEquals("bmj", bmjMatches.first().id)

        val natureMatches = ContagiousCatalog.searchOptionalJournals("nat")
        assertTrue(natureMatches.any { it.id == "nature" })
        assertEquals("nature", natureMatches.first().id)

        val pedsMatches = ContagiousCatalog.searchOptionalJournals("pediat")
        assertTrue(pedsMatches.any { it.id == "pediatrics" })
        assertTrue(pedsMatches.any { it.id == "jama_pediatrics" })
        assertTrue(pedsMatches.any { it.id == "pidj" })

        // Publisher match also works
        val aaasMatches = ContagiousCatalog.searchOptionalJournals("AAAS")
        assertTrue(aaasMatches.any { it.id == "science" })
        assertTrue(aaasMatches.any { it.id == "sci_adv" })

        // Microbiome must be ID-scoped so soil/plant microbiome papers do not leak in
        assertTrue(ContagiousCatalog.journalById("microbiome")?.isGeneralMedicine == true)
    }

    @Test
    fun `broad optional journals enforce TITLE_ABS ID scoping and reject lab-reagent false positives`() = runTest {
        val idConfig = com.contagious.app.specialty.InfectiousDiseasesConfig
        assertTrue(idConfig.generalMedicineScopeQuery.startsWith("TITLE_ABS:"))

        // Real ID articles from broad journals pass client-side guard
        assertTrue(
            idConfig.isScopedJournalArticleRelevant(
                title = "Maternal RSV vaccination prevents severe infant bronchiolitis",
                abstractText = "Phase 3 randomized clinical trial evaluating vaccine efficacy."
            )
        )
        assertTrue(
            idConfig.isScopedJournalArticleRelevant(
                title = "Gut microbiome restoration against recurrent Clostridioides difficile infection",
                abstractText = "Live biotherapeutic reduced recurrence compared with placebo."
            )
        )

        // Lab-reagent false positives & non-ID clinical trials are rejected
        assertFalse(
            idConfig.isScopedJournalArticleRelevant(
                title = "Adeno-associated viral vector gene therapy restores retinal photoreceptors",
                abstractText = "AAV-mediated delivery of RPE65 improved visual acuity in mice."
            )
        )
        assertFalse(
            idConfig.isScopedJournalArticleRelevant(
                title = "Lentiviral vector CRISPR screen identifies glioma dependencies",
                abstractText = "Cells underwent lentiviral transduction and puromycin antibiotic selection."
            )
        )
        assertFalse(
            idConfig.isScopedJournalArticleRelevant(
                title = "Rhizosphere microbiome shifts under drought stress in wheat soils",
                abstractText = "Soil metagenomic survey across agricultural plots."
            )
        )
        assertFalse(
            idConfig.isScopedJournalArticleRelevant(
                title = "Phase 3 clinical trial of PCSK9 monoclonal antibody in hyperlipidemia",
                abstractText = "Randomized trial assessing LDL cholesterol reduction."
            )
        )

        // EuropePmcClient intersects TITLE_ABS ID scope with categoryClause (never replacing ID scope)
        // and drops lab-vector false positives parsed from broad journals while keeping real ID papers
        val server = MockWebServer()
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "hitCount": 2,
                  "resultList": {
                    "result": [
                      {
                        "id": "nat_false_pos",
                        "pmid": "8800001",
                        "doi": "10.1038/s41586-026-00001-1",
                        "title": "Adeno-associated viral vector gene therapy for retinal dystrophy",
                        "abstractText": "AAV vector delivery restored retinal function in non-human primates.",
                        "firstPublicationDate": "2026-12-24",
                        "journalInfo": { "journal": { "title": "Nature", "issn": "0028-0836" } }
                      },
                      {
                        "id": "nat_real_id",
                        "pmid": "8800002",
                        "doi": "10.1038/s41586-026-00002-2",
                        "title": "Broadly neutralizing antibody protects against H5N1 influenza infection",
                        "abstractText": "Monoclonal antibody therapy protected ferrets from lethal influenza.",
                        "firstPublicationDate": "2026-12-25",
                        "journalInfo": { "journal": { "title": "Nature", "issn": "0028-0836" } }
                      }
                    ]
                  }
                }
                """.trimIndent()
            )
        )
        server.start()
        try {
            val client = EuropePmcClient(baseUrl = server.url("/search").toString())
            val config = FeedConfig(
                selectedJournalIds = setOf("nature"),
                selectedCategoryIds = setOf("diagnostics"), // broad terms like "clinical trial", "monoclonal antibody"
                maxDaysToKeep = 14
            )
            val result = client.fetchRecentArticles(config = config, today = today)
            val sentQuery = server.takeRequest().requestUrl?.queryParameter("query").orEmpty()
            assertTrue(sentQuery.contains("TITLE_ABS:"))
            assertTrue(sentQuery.contains("monoclonal antibody"))
            assertTrue(sentQuery.contains("AND"))
            assertEquals(listOf("10.1038/s41586-026-00002-2"), result.articles.map { it.id })
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `matchJournal avoids short-title substring collisions and empty selection defaults to default preset`() {
        // Exact single-word titles still resolve accurately
        assertEquals("science", ContagiousCatalog.matchJournal(null, null, "Science")?.id)
        assertEquals("nature", ContagiousCatalog.matchJournal(null, null, "Nature")?.id)
        assertEquals("cell", ContagiousCatalog.matchJournal(null, null, "Cell")?.id)
        assertEquals("bmj", ContagiousCatalog.matchJournal(null, null, "BMJ")?.id)
        assertEquals("bmj", ContagiousCatalog.matchJournal(null, null, "The BMJ")?.id)

        // Longer related titles are NOT hijacked by shorter single-word catalog entries
        assertEquals("sci_adv", ContagiousCatalog.matchJournal(null, null, "Science Advances")?.id)
        assertEquals("sci_transl_med", ContagiousCatalog.matchJournal(null, null, "Science Translational Medicine")?.id)
        assertEquals("nat_comm", ContagiousCatalog.matchJournal(null, null, "Nature Communications")?.id)
        assertEquals("cell_host_microbe", ContagiousCatalog.matchJournal(null, null, "Cell Host & Microbe")?.id)
        assertNull(ContagiousCatalog.matchJournal(null, null, "Nature Reviews Genetics"))
        assertNull(ContagiousCatalog.matchJournal(null, null, "Gut Pathogens"))

        // Empty selectedJournalIds in FeedEngine.processFeed defaults to default preset (excludes cached optional journals)
        val natureArticle = sampleArticles.first().copy(
            id = "opt_nature_1",
            journalId = "nature",
            journalName = "Nature"
        )
        val emptySelectionConfig = FeedConfig(
            selectedCategoryIds = emptySet(),
            selectedJournalIds = emptySet(),
            maxDaysToKeep = 30
        )
        val processedDefault = FeedEngine.processFeed(
            articles = listOf(sampleArticles.first(), natureArticle),
            config = emptySelectionConfig,
            today = today
        )
        assertEquals(listOf(sampleArticles.first().id), processedDefault.map { it.id })

        // Explicitly selecting "nature" includes it
        val withNatureConfig = emptySelectionConfig.copy(
            selectedJournalIds = ContagiousCatalog.defaultJournalIds + "nature"
        )
        val processedWithNature = FeedEngine.processFeed(
            articles = listOf(sampleArticles.first(), natureArticle),
            config = withNatureConfig,
            today = today
        )
        assertEquals(setOf(sampleArticles.first().id, "opt_nature_1"), processedWithNature.map { it.id }.toSet())
    }

    @Test
    fun `every catalog journal has a dedicated publisher emblem in JournalLogoBadge`() {
        val missing = ContagiousCatalog.journals
            .map { it.id }
            .filterNot { it in com.contagious.app.ui.components.DEDICATED_EMBLEM_JOURNAL_IDS }
        assertTrue("Journals missing dedicated logo emblem: $missing", missing.isEmpty())
    }

    @Test
    fun `computeSingleLinePresetWidths fits all 7 duration presets on one full-width row and wraps on overflow`() {
        // Simulated natural widths (px at 3x density) for 7d, 14d, 30d, 60d, 90d, 180d, 365d
        val naturalWidths = listOf(63, 83, 83, 83, 83, 103, 103)
        val gapPx = 12 // 4dp at 3x
        val compactPhoneInnerWidth = 888 // 296dp (360dp screen minus 64dp card/list insets)

        val distributed = com.contagious.app.ui.screens.computeSingleLinePresetWidths(
            naturalWidths = naturalWidths,
            maxWidth = compactPhoneInnerWidth,
            gapPx = gapPx
        )
        assertNotNull(distributed)
        assertEquals(7, distributed!!.size)
        // Exact full-width fill: sum of pill widths + 6 gaps == maxWidth
        assertEquals(compactPhoneInnerWidth, distributed.sum() + gapPx * (distributed.size - 1))
        // Extra width is distributed uniformly across pills (within 1px rounding)
        val extras = distributed.zip(naturalWidths) { actual, natural -> actual - natural }
        assertTrue(extras.all { it >= 30 })
        assertTrue(extras.max() - extras.min() <= 1)

        // Exact fit with zero spare space stays on one line without modifying natural widths
        val exactWidth = naturalWidths.sum() + gapPx * (naturalWidths.size - 1)
        assertEquals(
            naturalWidths,
            com.contagious.app.ui.screens.computeSingleLinePresetWidths(naturalWidths, exactWidth, gapPx)
        )

        // Overflow (e.g., extreme accessibility font scale) returns null to trigger wrap fallback
        assertNull(
            com.contagious.app.ui.screens.computeSingleLinePresetWidths(naturalWidths, exactWidth - 1, gapPx)
        )
        assertEquals(
            emptyList<Int>(),
            com.contagious.app.ui.screens.computeSingleLinePresetWidths(emptyList(), compactPhoneInnerWidth, gapPx)
        )
    }
}






