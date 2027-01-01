package com.contagious.app.data

import com.contagious.app.model.Article
import com.contagious.app.model.AuthorPaper
import com.contagious.app.model.FeedEngine
import com.contagious.app.ui.components.CountryFlagColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class SemanticScholarAuthorResult(
    val name: String? = null,
    val affiliation: String? = null,
    val countryCode: String? = null,
    val hIndex: Int? = null,
    val paperCount: Int? = null,
    val citationCount: Int? = null,
    val semanticScholarUrl: String? = null,
    val orcidUrl: String? = null,
    val papers: List<AuthorPaper> = emptyList(),
    val errorMessage: String? = null
)

/**
 * Enriches articles with first-author public researcher profile URLs and h-index
 * via Semantic Scholar, and recovers missing abstracts using a fast two-wave concurrent waterfall:
 * Wave 1 (parallel, immediate UI update): PubMed E-utilities -> Batched Crossref (Polite Pool) ->
 * Official Journal RSS/Atom feeds -> Europe PMC fullTextXML (abstract or opening excerpt).
 * Wave 2 (parallel): Semantic Scholar (h-index, profile URL, abstract, TLDR) -> OpenAlex ->
 * PubMed CommentOn parent-article context.
 */
class AuthorMetricsClient(
    private val batchUrl: String = "https://api.semanticscholar.org/graph/v1/paper/batch",
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
    private val openAlexWorksUrl: String = "https://api.openalex.org/works",
    private val pubMedEfetchUrl: String = "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/efetch.fcgi",
    private val crossrefWorksUrl: String = "https://api.crossref.org/works",
    private val epmcFullTextBaseUrl: String = "https://www.ebi.ac.uk/europepmc/webservices/rest",
    private val journalRssFeeds: Map<String, List<String>> = com.contagious.app.specialty.ActiveSpecialty.current.journalRssFeeds,
    private val authorDetailsBaseUrl: String = "https://api.semanticscholar.org/graph/v1/author",
    private val openAlexAuthorsBaseUrl: String = "https://api.openalex.org/authors"
) {
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val BATCH_SIZE = 100
        private const val FIELDS = "authors.authorId,authors.name,authors.url,authors.hIndex,abstract,tldr"
        private const val AUTHOR_DETAIL_FIELDS =
            "name,url,affiliations,paperCount,citationCount,hIndex,externalIds," +
                "papers.title,papers.venue,papers.year,papers.citationCount,papers.url,papers.externalIds"
        private const val CROSSREF_BATCH_SIZE = 25
        private const val PUBMED_BATCH_SIZE = 50
        private const val OPENALEX_BATCH_SIZE = 40
        private const val EPMC_FULLTEXT_MAX_LOOKUPS = 40
        private const val EPMC_FULLTEXT_CONCURRENCY = 5
        private const val RSS_FETCH_CONCURRENCY = 6
        private const val EXCERPT_TARGET_CHARS = 350
        private const val EXCERPT_MAX_CHARS = 650

        private val POLITE_POOL_MAILTO: String
            get() = com.contagious.app.specialty.ActiveSpecialty.current.politePoolMailto
        private val USER_AGENT: String
            get() = com.contagious.app.specialty.ActiveSpecialty.current.userAgent

        internal val DEFAULT_JOURNAL_RSS_FEEDS: Map<String, List<String>>
            get() = com.contagious.app.specialty.ActiveSpecialty.current.journalRssFeeds

        private val BLOCK_TAG_REGEX = Regex(
            "</?(?:jats:)?(?:p|title|sec|br\\s*/?|div|h[1-6]|li)\\b[^>]*>",
            RegexOption.IGNORE_CASE
        )
        private val INLINE_TAG_REGEX = Regex(
            "</?(?:jats:)?(?:italic|bold|i|b|em|strong|sup|sub|sc|u|span|a|xref|ext-link|named-content|monospace|styled-content)\\b[^>]*>",
            RegexOption.IGNORE_CASE
        )
        private val HTML_TAG_REGEX = Regex("<[^>]+>")
        private val MULTI_SPACE_REGEX = Regex("\\s+")
        private val SPACE_BEFORE_PUNCT_REGEX = Regex("\\s+([.,;:!?\\)\\]])")
        private val SPACE_AFTER_OPEN_BRACKET_REGEX = Regex("([(\\[])\\s+")
        private val LEADING_ABSTRACT_TITLE_REGEX = Regex("^abstract\\s*:?\\s*\\n+", RegexOption.IGNORE_CASE)
        private val NUMERIC_DEC_ENTITY_REGEX = Regex("&#(\\d{1,7});")
        private val NUMERIC_HEX_ENTITY_REGEX = Regex("&#x([0-9a-fA-F]{1,6});")

        private val PUBMED_ARTICLE_REGEX = Regex(
            "<PubmedArticle>(.*?)</PubmedArticle>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val PUBMED_PMID_REGEX = Regex(
            "<PMID[^>]*>(\\d+)</PMID>",
            RegexOption.IGNORE_CASE
        )
        private val PUBMED_ARTICLE_TITLE_REGEX = Regex(
            "<ArticleTitle[^>]*>(.*?)</ArticleTitle>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val PUBMED_ABSTRACT_BLOCK_REGEX = Regex(
            "<Abstract\\b[^>]*>(.*?)</Abstract>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val PUBMED_OTHER_ABSTRACT_BLOCK_REGEX = Regex(
            "<OtherAbstract\\b[^>]*>(.*?)</OtherAbstract>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val PUBMED_ABSTRACT_TEXT_REGEX = Regex(
            "<AbstractText(?:\\s+[^>]*Label=\"([^\"]+)\"[^>]*)?[^>]*>(.*?)</AbstractText>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val PUBMED_COMMENT_ON_REGEX = Regex(
            "<CommentsCorrections\\s+[^>]*RefType=\"CommentOn\"[^>]*>(.*?)</CommentsCorrections>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val PUBMED_REF_SOURCE_REGEX = Regex(
            "<RefSource>(.*?)</RefSource>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val PUBMED_KEYWORD_REGEX = Regex(
            "<Keyword\\b[^>]*>(.*?)</Keyword>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )

        private val JATS_ABSTRACT_REGEX = Regex(
            "<abstract([^>]*)>(.*?)</abstract>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val JATS_SEC_REGEX = Regex(
            "<sec\\b[^>]*>(.*?)</sec>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val JATS_TITLE_REGEX = Regex(
            "<title\\b[^>]*>(.*?)</title>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val JATS_BODY_REGEX = Regex(
            "<body\\b[^>]*>(.*?)</body>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val JATS_P_REGEX = Regex(
            "<p\\b[^>]*>(.*?)</p>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val JATS_BIBR_XREF_REGEX = Regex(
            "<xref\\b[^>]*ref-type=\"bibr\"[^>]*>.*?</xref>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val JATS_NON_PROSE_REGEX = Regex(
            "<(fig|table-wrap|disp-formula|supplementary-material)\\b[^>]*>.*?</\\1>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val EMPTY_CITATION_BRACKETS_REGEX = Regex("\\[\\s*[,;\\-–—\\s]*\\]|\\(\\s*[,;\\-–—\\s]*\\)")

        private val FEED_ITEM_REGEX = Regex(
            "<(item|entry)\\b[^>]*>(.*?)</\\1>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val FEED_TITLE_REGEX = Regex(
            "<title\\b[^>]*>(.*?)</title>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val FEED_DC_TITLE_REGEX = Regex(
            "<dc:title\\b[^>]*>(.*?)</dc:title>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val FEED_DESCRIPTION_REGEX = Regex(
            "<(?:description|content|summary)\\b[^>]*>(.*?)</(?:description|content|summary)>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val FEED_PRISM_DOI_REGEX = Regex(
            "<(?:prism:doi|dc:identifier|id)\\b[^>]*>(.*?)</(?:prism:doi|dc:identifier|id)>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val FEED_SECTION_REGEX = Regex(
            "<prism:section\\b[^>]*>(.*?)</prism:section>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val FEED_TITLE_BRACKET_PREFIX_REGEX = Regex("^\\[([^\\]]{2,40})]\\s*")
        private val CDATA_REGEX = Regex("<!\\[CDATA\\[(.*?)]]>", RegexOption.DOT_MATCHES_ALL)
        private val DOI_IN_TEXT_REGEX = Regex("(10\\.\\d{4,9}/[^\\s<\"&?']+)")
        private val PLOS_BYLINE_REGEX = Regex("^<p>\\s*by\\s+.*?</p>\\s*", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")
        private val ALPHA_ONLY_TOKEN_REGEX = Regex("^[a-zA-Z]+$")
        private val OUP_ABSTRACT_BOX_REGEX = Regex(
            "<div\\s+class=\"boxTitle\"[^>]*>\\s*Abstract\\s*</div>",
            RegexOption.IGNORE_CASE
        )
        private val OUP_SUBHEADING_BOX_REGEX = Regex(
            "<div\\s+class=\"boxTitle\"[^>]*>(.*?)</div>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )

        fun isPlaceholderDescription(text: String): Boolean =
            text.trim().isEmpty() || text.trim().startsWith("Recently published in ")

        fun isFallbackSummary(text: String): Boolean {
            val trimmed = text.trimStart()
            return trimmed.startsWith("Summary:") ||
                trimmed.startsWith("Excerpt:") ||
                trimmed.startsWith("Comment on:")
        }

        fun isFullAbstract(text: String): Boolean =
            !isPlaceholderDescription(text) && !isFallbackSummary(text)

        private fun decodeHtmlEntities(text: String): String {
            val decDecoded = NUMERIC_DEC_ENTITY_REGEX.replace(text) { m ->
                val code = m.groupValues[1].toIntOrNull()
                if (code != null && code in 32..0x10FFFF) {
                    runCatching { String(Character.toChars(code)) }.getOrDefault(m.value)
                } else {
                    m.value
                }
            }
            val hexDecoded = NUMERIC_HEX_ENTITY_REGEX.replace(decDecoded) { m ->
                val code = m.groupValues[1].toIntOrNull(16)
                if (code != null && code in 32..0x10FFFF) {
                    runCatching { String(Character.toChars(code)) }.getOrDefault(m.value)
                } else {
                    m.value
                }
            }
            return hexDecoded
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&nbsp;", " ")
                .replace("\u2005", " ")
                .replace("&amp;", "&")
        }

        internal fun cleanAbstract(raw: String?): String {
            if (raw.isNullOrBlank()) return ""
            return decodeHtmlEntities(raw)
                    .replace(BLOCK_TAG_REGEX, "\n")
                    .replace(INLINE_TAG_REGEX, "")
                    .replace(HTML_TAG_REGEX, " ")
                .lines()
                .map {
                    it.replace(MULTI_SPACE_REGEX, " ")
                        .replace(SPACE_BEFORE_PUNCT_REGEX, "$1")
                        .replace(SPACE_AFTER_OPEN_BRACKET_REGEX, "$1")
                        .trim()
                }
                .filter { it.isNotEmpty() }
                .joinToString("\n")
                .replace(LEADING_ABSTRACT_TITLE_REGEX, "")
                .trim()
        }

        internal fun reconstructOpenAlexAbstract(invertedIndex: Map<String, List<Int>>?): String =
            if (invertedIndex.isNullOrEmpty()) ""
            else cleanAbstract(
                invertedIndex.flatMap { (word, positions) -> positions.map { it to word } }
                    .sortedBy { it.first }
                    .joinToString(" ") { it.second }
            )

        internal data class PubMedCommentOnRef(
            val parentPmid: String?,
            val refSource: String?
        )

        internal data class PubMedParsedBatch(
            val abstractsByPmid: Map<String, String>,
            val commentOnByPmid: Map<String, PubMedCommentOnRef>,
            val titlesByPmid: Map<String, String>,
            val keywordsByPmid: Map<String, List<String>> = emptyMap()
        )

        internal fun parsePubMedAbstractsXml(xml: String): Map<String, String> =
            parsePubMedXml(xml).abstractsByPmid

        internal fun parsePubMedXml(xml: String): PubMedParsedBatch {
            if (xml.isBlank()) return PubMedParsedBatch(emptyMap(), emptyMap(), emptyMap(), emptyMap())
            val abstracts = mutableMapOf<String, String>()
            val commentOn = mutableMapOf<String, PubMedCommentOnRef>()
            val titles = mutableMapOf<String, String>()
            val keywords = mutableMapOf<String, List<String>>()

            PUBMED_ARTICLE_REGEX.findAll(xml).forEach { articleMatch ->
                val block = articleMatch.groupValues[1]
                val pmid = PUBMED_PMID_REGEX.find(block)?.groupValues?.get(1)?.trim()
                    ?.takeIf { it.isNotEmpty() } ?: return@forEach

                PUBMED_ARTICLE_TITLE_REGEX.find(block)?.groupValues?.get(1)
                    ?.let { cleanAbstract(it).replace('\n', ' ').trim().trimEnd('.') }
                    ?.takeIf { it.isNotBlank() }
                    ?.let { titles[pmid] = it }

                val primarySource = PUBMED_ABSTRACT_BLOCK_REGEX.find(block)?.groupValues?.get(1)
                    ?: PUBMED_OTHER_ABSTRACT_BLOCK_REGEX.find(block)?.groupValues?.get(1)
                    ?: block

                val parts = PUBMED_ABSTRACT_TEXT_REGEX.findAll(primarySource).mapNotNull { match ->
                    val label = match.groupValues[1].trim()
                    val body = cleanAbstract(match.groupValues[2])
                    if (body.isBlank()) null
                    else if (label.isNotBlank()) "$label: $body" else body
                }.toList()
                if (parts.isNotEmpty()) {
                    abstracts[pmid] = parts.joinToString("\n")
                }

                val commentMatch = PUBMED_COMMENT_ON_REGEX.find(block)
                if (commentMatch != null) {
                    val cBlock = commentMatch.groupValues[1]
                    val parentPmid = PUBMED_PMID_REGEX.find(cBlock)?.groupValues?.get(1)?.trim()
                        ?.takeIf { it.isNotEmpty() }
                    val refSource = PUBMED_REF_SOURCE_REGEX.find(cBlock)?.groupValues?.get(1)
                        ?.let { cleanAbstract(it) }?.takeIf { it.isNotBlank() }
                    if (parentPmid != null || refSource != null) {
                        commentOn[pmid] = PubMedCommentOnRef(parentPmid = parentPmid, refSource = refSource)
                    }
                }

                val seenKw = LinkedHashSet<String>()
                val parsedKws = mutableListOf<String>()
                PUBMED_KEYWORD_REGEX.findAll(block).forEach { kwMatch ->
                    val kw = cleanAbstract(kwMatch.groupValues[1]).replace('\n', ' ').trim().trimEnd('.', ';', ',')
                    if (kw.length >= 2 && seenKw.add(kw.lowercase())) {
                        parsedKws.add(kw)
                    }
                }
                if (parsedKws.isNotEmpty()) {
                    keywords[pmid] = parsedKws
                }
            }
            return PubMedParsedBatch(abstracts, commentOn, titles, keywords)
        }

        internal data class RssEntry(
            val doi: String?,
            val normalizedTitle: String,
            val description: String,
            val isFullAbstract: Boolean,
            val inferredPubType: String?
        )

        internal fun normalizeTitleKey(title: String): String {
            val cleaned = cleanAbstract(title)
                .replace(FEED_TITLE_BRACKET_PREFIX_REGEX, "")
                .lowercase()
            return NON_ALNUM_REGEX.replace(cleaned, " ").trim()
        }

        private fun unwrapCdata(raw: String): String =
            CDATA_REGEX.replace(raw) { it.groupValues[1] }.trim()

        private fun mapRssSectionToPubType(sectionRaw: String?): String? {
            val s = sectionRaw?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
            return when {
                s.contains("editorial") || s == "comment" || s.contains("commentary") ||
                    s.contains("viewpoint") || s.contains("personal view") -> "EDITORIAL"
                s.contains("correspondence") || s == "letter" || s == "letters" ||
                    s.contains("reply") -> "LETTER"
                s.contains("news") || s.contains("world report") || s.contains("media watch") -> "NEWS"
                s.contains("clinical picture") || s.contains("grand round") ||
                    s.contains("case report") -> "CASE"
                s.contains("review") || s == "seminar" || s == "series" -> "REVIEW"
                else -> null
            }
        }

        private fun isValidRssProse(text: String): Boolean {
            if (text.length < 50) return false
            val lower = text.lowercase()
            if (lower.startsWith("(see the ") ||
                lower.startsWith("new england journal of medicine") ||
                lower.startsWith("listen to the jama") ||
                lower.contains("10.13039/")
            ) {
                return false
            }
            val words = text.split(MULTI_SPACE_REGEX).filter { it.isNotEmpty() }
            if (words.size < 8) return false
            val avgWordLen = words.sumOf { it.length }.toDouble() / words.size
            if (avgWordLen > 12.0) return false
            // Reject OUP concatenated keyword strings like "pediatric influenzabaloxavir marboxiloseltamivir"
            if (words.any { ALPHA_ONLY_TOKEN_REGEX.matches(it) && it.length > 30 }) return false
            val hasSentencePunct = text.contains('.') || text.contains('?') || text.contains('!')
            return hasSentencePunct || text.length >= 120
        }

        internal fun parseJournalFeedXml(xml: String): List<RssEntry> {
            if (xml.isBlank()) return emptyList()
            val results = mutableListOf<RssEntry>()
            FEED_ITEM_REGEX.findAll(xml).forEach { match ->
                val isAtomEntry = match.groupValues[1].equals("entry", ignoreCase = true)
                val block = match.groupValues[2]

                val rawTitle = FEED_TITLE_REGEX.find(block)?.groupValues?.get(1)?.let { unwrapCdata(it) }.orEmpty()
                val dcTitle = FEED_DC_TITLE_REGEX.find(block)?.groupValues?.get(1)?.let { unwrapCdata(it) }.orEmpty()
                val titleForMatch = dcTitle.ifBlank { rawTitle }
                val normalizedTitle = normalizeTitleKey(titleForMatch)

                val bracketSection = FEED_TITLE_BRACKET_PREFIX_REGEX.find(decodeHtmlEntities(rawTitle))
                    ?.groupValues?.get(1)
                val prismSection = FEED_SECTION_REGEX.find(block)?.groupValues?.get(1)?.let { unwrapCdata(it) }
                val inferredPubType = mapRssSectionToPubType(prismSection) ?: mapRssSectionToPubType(bracketSection)

                val doi = FEED_PRISM_DOI_REGEX.findAll(block).firstNotNullOfOrNull { m ->
                    val candidate = unwrapCdata(m.groupValues[1])
                        .removePrefix("doi:")
                        .removePrefix("DOI:")
                        .removePrefix("https://doi.org/")
                        .removePrefix("http://doi.org/")
                        .trim()
                    DOI_IN_TEXT_REGEX.find(candidate)?.groupValues?.get(1)?.lowercase()?.trimEnd('.', ')', ';')
                } ?: DOI_IN_TEXT_REGEX.find(block)?.groupValues?.get(1)?.lowercase()?.trimEnd('.', ')', ';')

                val rawDesc = FEED_DESCRIPTION_REGEX.find(block)?.groupValues?.get(1)
                    ?.let { unwrapCdata(it) }
                    ?.takeIf { it.isNotBlank() } ?: return@forEach

                // OUP and PLOS HTML-encode tags inside <description>/<content>; decode first so tags are stripped cleanly
                var decoded = decodeHtmlEntities(rawDesc)
                val hasOupAbstractBox = OUP_ABSTRACT_BOX_REGEX.containsMatchIn(decoded)
                if (hasOupAbstractBox) {
                    decoded = OUP_ABSTRACT_BOX_REGEX.replace(decoded, "")
                    decoded = OUP_SUBHEADING_BOX_REGEX.replace(decoded) { m ->
                        val heading = cleanAbstract(m.groupValues[1]).trimEnd(':')
                        if (heading.isNotBlank()) "\n$heading: " else "\n"
                    }
                }
                if (isAtomEntry) {
                    decoded = PLOS_BYLINE_REGEX.replace(decoded, "")
                }

                val cleaned = cleanAbstract(decoded)
                if (!isValidRssProse(cleaned)) return@forEach

                val isFull = hasOupAbstractBox || isAtomEntry
                val finalText = if (isFull) {
                    cleaned
                } else {
                    val trimmed = if (cleaned.length > EXCERPT_MAX_CHARS) {
                        val cut = cleaned.lastIndexOf(' ', EXCERPT_MAX_CHARS).takeIf { it > 200 } ?: EXCERPT_MAX_CHARS
                        cleaned.substring(0, cut).trimEnd('.', ',', ';', ':') + "…"
                    } else {
                        cleaned
                    }
                    "Excerpt: $trimmed"
                }

                if (doi != null || normalizedTitle.length >= 12) {
                    results.add(
                        RssEntry(
                            doi = doi,
                            normalizedTitle = normalizedTitle,
                            description = finalText,
                            isFullAbstract = isFull,
                            inferredPubType = inferredPubType
                        )
                    )
                }
            }
            return results
        }

        /**
         * Extracts the formal <abstract> from Europe PMC JATS fullTextXML if present,
         * or falls back to the opening 1-2 prose paragraphs of <body> prefixed with "Excerpt: ".
         */
        internal fun parseEuropePmcFullTextXml(xml: String): String? {
            if (xml.isBlank()) return null

            val abstractMatches = JATS_ABSTRACT_REGEX.findAll(xml).toList()
            val preferredAbstract = abstractMatches.firstOrNull { match ->
                val attrs = match.groupValues[1].lowercase()
                !attrs.contains("graphical") &&
                    !attrs.contains("teaser") &&
                    !attrs.contains("toc") &&
                    !attrs.contains("highlights")
            } ?: abstractMatches.firstOrNull()

            if (preferredAbstract != null) {
                val inner = preferredAbstract.groupValues[2]
                val secMatches = JATS_SEC_REGEX.findAll(inner).toList()
                val formatted = if (secMatches.isNotEmpty()) {
                    secMatches.mapNotNull { sec ->
                        val secBody = sec.groupValues[1]
                        val titleMatch = JATS_TITLE_REGEX.find(secBody)
                        val title = titleMatch?.groupValues?.get(1)?.let { cleanAbstract(it) }
                            ?.trimEnd(':').orEmpty()
                        val remaining = if (titleMatch != null) {
                            secBody.removeRange(titleMatch.range)
                        } else {
                            secBody
                        }
                        val body = cleanAbstract(remaining)
                        when {
                            body.isBlank() -> null
                            title.isNotBlank() && !title.equals("Abstract", ignoreCase = true) -> "$title: $body"
                            else -> body
                        }
                    }.joinToString("\n")
                } else {
                    cleanAbstract(inner)
                }
                if (formatted.length >= 25) {
                    return formatted
                }
            }

            // Fall back to opening body prose paragraphs when no formal abstract exists
            val bodyXml = JATS_BODY_REGEX.find(xml)?.groupValues?.get(1) ?: return null
            val proseXml = bodyXml
                .replace(JATS_NON_PROSE_REGEX, " ")
                .replace(JATS_BIBR_XREF_REGEX, "")
            val paragraphs = mutableListOf<String>()
            var totalChars = 0
            for (pMatch in JATS_P_REGEX.findAll(proseXml)) {
                val cleaned = cleanAbstract(
                    pMatch.groupValues[1].replace(EMPTY_CITATION_BRACKETS_REGEX, "")
                )
                if (cleaned.length < 40) continue
                paragraphs.add(cleaned)
                totalChars += cleaned.length
                if (paragraphs.size >= 2 || totalChars >= EXCERPT_TARGET_CHARS) break
            }
            if (paragraphs.isEmpty()) return null
            val combined = paragraphs.joinToString("\n")
            val trimmed = if (combined.length > EXCERPT_MAX_CHARS) {
                val cut = combined.lastIndexOf(' ', EXCERPT_MAX_CHARS).takeIf { it > 200 } ?: EXCERPT_MAX_CHARS
                combined.substring(0, cut).trimEnd('.', ',', ';', ':') + "…"
            } else {
                combined
            }
            return "Excerpt: $trimmed"
        }
    }

    suspend fun enrichFirstAuthors(
        articles: List<Article>,
        onProgress: (suspend (List<Article>) -> Unit)? = null
    ): List<Article> = withContext(Dispatchers.IO) {
        if (articles.isEmpty()) return@withContext articles

        val updated = articles.toMutableList()
        var wave1Changed = false

        // --- WAVE 1 (Fast, reliable, unthrottled sources in parallel) ---
        val missingIndices = updated.indices.filter { isPlaceholderDescription(updated[it].description) }

        val commentOnByIndex = mutableMapOf<Int, PubMedCommentOnRef>()
        if (missingIndices.isNotEmpty()) {
            val missingForPubMed = missingIndices.mapNotNull { idx ->
                updated[idx].pmid?.trim()?.takeIf { it.isNotEmpty() }?.let { idx to it }
            }
            val missingForCrossref = missingIndices.mapNotNull { idx ->
                updated[idx].doi?.trim()?.takeIf { it.isNotEmpty() }?.let { idx to it }
            }
            val missingForEpmcFullText = missingIndices.mapNotNull { idx ->
                updated[idx].pmcid?.trim()?.takeIf { it.isNotEmpty() }?.let { idx to it }
            }.take(EPMC_FULLTEXT_MAX_LOOKUPS)
            val journalsNeedingRss = missingIndices.map { updated[it].journalId }.distinct()
                .filter { !journalRssFeeds[it].isNullOrEmpty() }

            val (pubMedBatches, crossrefMap, fullTextMap, rssByJournal) = coroutineScope {
                val pubMedDeferred = async {
                    missingForPubMed.chunked(PUBMED_BATCH_SIZE).map { chunk ->
                        runCatching { fetchPubMedBatch(chunk.map { it.second }) }.getOrNull()
                    }
                }
                val crossrefDeferred = async {
                    buildMap<String, String> {
                        missingForCrossref.chunked(CROSSREF_BATCH_SIZE).forEach { chunk ->
                            runCatching { fetchCrossrefAbstractsBatch(chunk.map { it.second }) }
                                .getOrNull()
                                ?.let { putAll(it) }
                        }
                    }
                }
                val fullTextDeferred = async {
                    val sem = Semaphore(EPMC_FULLTEXT_CONCURRENCY)
                    missingForEpmcFullText.map { (idx, pmcid) ->
                        async {
                            sem.withPermit {
                                idx to runCatching { fetchEuropePmcFullTextAbstractOrExcerpt(pmcid) }.getOrNull()
                            }
                        }
                    }.awaitAll().mapNotNull { (idx, text) ->
                        text?.takeIf { it.isNotBlank() }?.let { idx to it }
                    }.toMap()
                }
                val rssDeferred = async {
                    val sem = Semaphore(RSS_FETCH_CONCURRENCY)
                    journalsNeedingRss.map { journalId ->
                        async {
                            val feedUrls = journalRssFeeds[journalId].orEmpty()
                            val entries = feedUrls.map { url ->
                                async {
                                    sem.withPermit {
                                        runCatching { fetchJournalRssEntries(url) }.getOrDefault(emptyList())
                                    }
                                }
                            }.awaitAll().flatten()
                            journalId to entries
                        }
                    }.awaitAll().toMap()
                }
                Quadruple(
                    pubMedDeferred.await(),
                    crossrefDeferred.await(),
                    fullTextDeferred.await(),
                    rssDeferred.await()
                )
            }

            // Merge PubMed Wave 1 results (formal abstracts, CommentOn links, and author keywords)
            val pubMedAbstracts = mutableMapOf<String, String>()
            val pubMedComments = mutableMapOf<String, PubMedCommentOnRef>()
            val pubMedKeywords = mutableMapOf<String, List<String>>()
            pubMedBatches.filterNotNull().forEach { batch ->
                pubMedAbstracts.putAll(batch.abstractsByPmid)
                pubMedComments.putAll(batch.commentOnByPmid)
                pubMedKeywords.putAll(batch.keywordsByPmid)
            }
            missingForPubMed.forEach { (idx, pmid) ->
                pubMedComments[pmid]?.let { commentOnByIndex[idx] = it }
                val existing = updated[idx]
                var next = existing
                val found = pubMedAbstracts[pmid]
                if (!found.isNullOrBlank() && !isFullAbstract(next.description)) {
                    next = next.copy(description = found)
                }
                val foundKeywords = pubMedKeywords[pmid]
                if (!foundKeywords.isNullOrEmpty() && next.keywords.isEmpty()) {
                    next = next.copy(keywords = foundKeywords)
                }
                if (next != existing) {
                    updated[idx] = next
                    wave1Changed = true
                }
            }

            // Merge Crossref Wave 1 results
            missingForCrossref.forEach { (idx, doi) ->
                val found = crossrefMap[doi.lowercase()]
                if (!found.isNullOrBlank() && !isFullAbstract(updated[idx].description)) {
                    updated[idx] = updated[idx].copy(description = found)
                    wave1Changed = true
                }
            }

            // Merge Europe PMC fullTextXML formal abstracts first
            fullTextMap.forEach { (idx, text) ->
                if (isFullAbstract(text) && !isFullAbstract(updated[idx].description)) {
                    updated[idx] = updated[idx].copy(description = text)
                    wave1Changed = true
                }
            }

            // Index RSS entries per journal by DOI and normalized title
            val rssByJournalDoi = rssByJournal.mapValues { (_, entries) ->
                entries.mapNotNull { e -> e.doi?.let { it to e } }.toMap()
            }
            val rssByJournalTitle = rssByJournal.mapValues { (_, entries) ->
                entries.filter { it.normalizedTitle.isNotEmpty() }.associateBy { it.normalizedTitle }
            }

            // Merge RSS formal abstracts and section-based pubType upgrades
            missingIndices.forEach { idx ->
                val art = updated[idx]
                val doiKey = art.doi?.trim()?.lowercase()
                val titleKey = normalizeTitleKey(art.title)
                val rssMatch = doiKey?.let { rssByJournalDoi[art.journalId]?.get(it) }
                    ?: rssByJournalTitle[art.journalId]?.get(titleKey)
                if (rssMatch != null) {
                    var next = art
                    if (rssMatch.isFullAbstract && !isFullAbstract(next.description)) {
                        next = next.copy(description = rssMatch.description)
                    }
                    if (!rssMatch.inferredPubType.isNullOrBlank() &&
                        (next.publicationType.isNullOrBlank() || next.publicationType == "ARTICLE")
                    ) {
                        next = next.copy(publicationType = rssMatch.inferredPubType)
                    }
                    if (next != art) {
                        updated[idx] = next
                        wave1Changed = true
                    }
                }
            }

            // Merge Europe PMC fullTextXML opening excerpts for articles still missing description
            fullTextMap.forEach { (idx, text) ->
                if (!isFullAbstract(text) && isPlaceholderDescription(updated[idx].description)) {
                    updated[idx] = updated[idx].copy(description = text)
                    wave1Changed = true
                }
            }

            // Merge RSS opening excerpts for articles still missing description
            missingIndices.forEach { idx ->
                val art = updated[idx]
                if (!isPlaceholderDescription(art.description)) return@forEach
                val doiKey = art.doi?.trim()?.lowercase()
                val titleKey = normalizeTitleKey(art.title)
                val rssMatch = doiKey?.let { rssByJournalDoi[art.journalId]?.get(it) }
                    ?: rssByJournalTitle[art.journalId]?.get(titleKey)
                if (rssMatch != null && rssMatch.description.isNotBlank()) {
                    updated[idx] = art.copy(description = rssMatch.description)
                    wave1Changed = true
                }
            }

            if (wave1Changed) {
                onProgress?.invoke(updated.toList())
            }
        }

        // --- WAVE 2 (Semantic Scholar author metrics/abstracts/TLDR + OpenAlex + CommentOn context in parallel) ---
        val indexedLookupIds = updated.mapIndexedNotNull { index, article ->
            val needsFirstAuthor = article.firstAuthorHIndex == null || article.firstAuthorProfileUrl.isNullOrBlank()
            if (isFullAbstract(article.description) &&
                !needsFirstAuthor &&
                !article.tldr.isNullOrBlank()
            ) {
                return@mapIndexedNotNull null
            }
            val externalId = buildLookupId(article) ?: return@mapIndexedNotNull null
            index to externalId
        }
        val missingFullForOpenAlex = updated.mapIndexedNotNull { idx, art ->
            if ((!isFullAbstract(art.description) || art.firstAuthorCountryCode.isNullOrBlank()) && !art.doi.isNullOrBlank()) {
                idx to art.doi.trim()
            } else null
        }
        val parentPmidsNeeded = commentOnByIndex.entries
            .filter { (idx, _) -> isPlaceholderDescription(updated[idx].description) }
            .mapNotNull { (_, ref) -> ref.parentPmid }
            .distinct()

        val (s2Results, openAlexMap, parentTitlesByPmid) = coroutineScope {
            val s2Deferred = async {
                indexedLookupIds.chunked(BATCH_SIZE).map { chunk ->
                    chunk to runCatching { fetchBatch(chunk.map { it.second }) }.getOrNull()
                }
            }
            val openAlexDeferred = async {
                buildMap<String, OpenAlexEnrichment> {
                    missingFullForOpenAlex.chunked(OPENALEX_BATCH_SIZE).forEach { chunk ->
                        runCatching { fetchOpenAlexAbstracts(chunk.map { it.second }) }
                            .getOrNull()
                            ?.let { putAll(it) }
                    }
                }
            }
            val parentTitlesDeferred = async {
                if (parentPmidsNeeded.isEmpty()) emptyMap()
                else buildMap<String, String> {
                    parentPmidsNeeded.chunked(PUBMED_BATCH_SIZE).forEach { chunk ->
                        runCatching { fetchPubMedBatch(chunk) }
                            .getOrNull()
                            ?.titlesByPmid
                            ?.let { putAll(it) }
                    }
                }
            }
            Triple(s2Deferred.await(), openAlexDeferred.await(), parentTitlesDeferred.await())
        }

        val tldrByIndex = mutableMapOf<Int, String>()
        s2Results.forEach { (chunk, batchResult) ->
            if (batchResult == null) return@forEach
            chunk.forEachIndexed { offset, (articleIndex, _) ->
                val paper = batchResult.getOrNull(offset) ?: return@forEachIndexed
                val firstAuthor = paper.authors.firstOrNull()
                val existing = updated[articleIndex]
                val resolvedProfileUrl = firstAuthor?.url?.takeIf { it.isNotBlank() }
                    ?: firstAuthor?.authorId?.takeIf { it.isNotBlank() }
                        ?.let { "https://www.semanticscholar.org/author/$it" }
                    ?: existing.firstAuthorProfileUrl
                val recoveredAbstract = if (!isFullAbstract(existing.description)) {
                    cleanAbstract(paper.abstractText)
                } else {
                    ""
                }
                val cleanedTldr = cleanAbstract(paper.tldr?.text).takeIf { it.isNotBlank() }
                if (isPlaceholderDescription(existing.description) && recoveredAbstract.isBlank() && cleanedTldr != null) {
                    tldrByIndex[articleIndex] = cleanedTldr
                }
                updated[articleIndex] = existing.copy(
                    firstAuthorProfileUrl = resolvedProfileUrl,
                    firstAuthorHIndex = firstAuthor?.hIndex ?: existing.firstAuthorHIndex,
                    description = recoveredAbstract.ifBlank { existing.description },
                    tldr = cleanedTldr ?: existing.tldr
                )
            }
        }

        // OpenAlex full abstracts, first-author affiliation, and country code
        missingFullForOpenAlex.forEach { (idx, doi) ->
            val found = openAlexMap[doi.lowercase()] ?: return@forEach
            val current = updated[idx]
            val nextDesc = if (!found.abstractText.isNullOrBlank() && !isFullAbstract(current.description)) {
                found.abstractText
            } else current.description
            val nextAffiliation = current.firstAuthorAffiliation ?: found.affiliation
            val nextCountry = CountryFlagColors.refineCountryCode(
                countryCode = current.firstAuthorCountryCode ?: found.countryCode,
                affiliation = nextAffiliation
            )
            if (nextDesc != current.description ||
                nextCountry != current.firstAuthorCountryCode ||
                nextAffiliation != current.firstAuthorAffiliation
            ) {
                updated[idx] = current.copy(
                    description = nextDesc,
                    firstAuthorCountryCode = nextCountry,
                    firstAuthorAffiliation = nextAffiliation
                )
            }
        }

        // Semantic Scholar TLDR fallback if still empty
        tldrByIndex.forEach { (idx, tldr) ->
            if (isPlaceholderDescription(updated[idx].description)) {
                updated[idx] = updated[idx].copy(description = "Summary: $tldr")
            }
        }

        // PubMed CommentOn parent-article context fallback if still empty
        commentOnByIndex.forEach { (idx, ref) ->
            if (isPlaceholderDescription(updated[idx].description)) {
                val parentTitle = ref.parentPmid?.let { parentTitlesByPmid[it] }
                val contextText = when {
                    !parentTitle.isNullOrBlank() && !ref.refSource.isNullOrBlank() ->
                        "Comment on: $parentTitle (${ref.refSource})"
                    !parentTitle.isNullOrBlank() ->
                        "Comment on: $parentTitle"
                    !ref.refSource.isNullOrBlank() ->
                        "Comment on: ${ref.refSource}"
                    else -> null
                }
                if (!contextText.isNullOrBlank()) {
                    updated[idx] = updated[idx].copy(description = contextText)
                }
            }
        }

        updated
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun buildLookupId(article: Article): String? {
        val doi = article.doi?.trim()?.takeIf { it.isNotEmpty() }
        if (doi != null) return "DOI:$doi"
        val pmid = article.pmid?.trim()?.takeIf { it.isNotEmpty() }
        if (pmid != null) return "PMID:$pmid"
        return null
    }

    private fun fetchBatch(paperIds: List<String>): List<S2BatchPaperDto?> {
        val url = batchUrl.toHttpUrl().newBuilder()
            .addQueryParameter("fields", FIELDS)
            .build()
        val payload = json.encodeToString(S2BatchRequest(ids = paperIds))
        val request = Request.Builder()
            .url(url)
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Semantic Scholar HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            return json.decodeFromString<List<S2BatchPaperDto?>>(body)
        }
    }

    private fun fetchCrossrefAbstractsBatch(dois: List<String>): Map<String, String> {
        val filter = dois.joinToString(",") { "doi:${it.lowercase()}" }
        val url = crossrefWorksUrl.toHttpUrl().newBuilder()
            .addQueryParameter("filter", filter)
            .addQueryParameter("select", "DOI,abstract")
            .addQueryParameter("rows", dois.size.toString())
            .addQueryParameter("mailto", POLITE_POOL_MAILTO)
            .build()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Crossref HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyMap()
            return json.decodeFromString<CrossrefBatchResponse>(body).message?.items.orEmpty()
                .mapNotNull { item ->
                    val doi = item.doi?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
                        ?: return@mapNotNull null
                    val abstract = cleanAbstract(item.abstractText).takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    doi to abstract
                }.toMap()
        }
    }

    private fun fetchPubMedBatch(pmids: List<String>): PubMedParsedBatch {
        val url = pubMedEfetchUrl.toHttpUrl().newBuilder()
            .addQueryParameter("db", "pubmed")
            .addQueryParameter("id", pmids.joinToString(","))
            .addQueryParameter("retmode", "xml")
            .build()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/xml")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("PubMed E-utilities HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            return parsePubMedXml(body)
        }
    }

    private fun fetchJournalRssEntries(feedUrl: String): List<RssEntry> {
        val request = Request.Builder()
            .url(feedUrl)
            .get()
            .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string().orEmpty()
            return parseJournalFeedXml(body)
        }
    }

    private fun fetchEuropePmcFullTextAbstractOrExcerpt(pmcid: String): String? {
        val normalizedId = pmcid.trim().uppercase()
        val url = epmcFullTextBaseUrl.toHttpUrl().newBuilder()
            .addPathSegment(normalizedId)
            .addPathSegment("fullTextXML")
            .build()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/xml")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string().orEmpty()
            return parseEuropePmcFullTextXml(body)
        }
    }

    private fun fetchOpenAlexAbstracts(dois: List<String>): Map<String, OpenAlexEnrichment> {
        val filter = "doi:" + dois.joinToString("|") { it.lowercase() }
        val url = openAlexWorksUrl.toHttpUrl().newBuilder()
            .addQueryParameter("filter", filter)
            .addQueryParameter("select", "doi,abstract_inverted_index,authorships")
            .addQueryParameter("per-page", dois.size.toString())
            .build()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("OpenAlex HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyMap()
            return json.decodeFromString<OpenAlexWorksResponse>(body).results.mapNotNull { work ->
                val doi = work.doi
                    ?.removePrefix("https://doi.org/")
                    ?.removePrefix("http://doi.org/")
                    ?.trim()
                    ?.lowercase()
                    ?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val abstract = reconstructOpenAlexAbstract(work.abstractInvertedIndex)
                    .takeIf { it.isNotBlank() }
                val firstAuthorship = work.authorships.firstOrNull()
                val affiliation = firstAuthorship?.institutions
                    ?.firstNotNullOfOrNull { it.displayName?.trim()?.takeIf { name -> name.isNotEmpty() } }
                val rawCountry = (firstAuthorship?.countries?.firstOrNull()
                    ?: firstAuthorship?.institutions?.firstOrNull { !it.countryCode.isNullOrBlank() }?.countryCode)
                    ?.trim()?.uppercase()?.takeIf { it.length == 2 }
                val country = CountryFlagColors.refineCountryCode(rawCountry, affiliation)
                if (abstract == null && country == null && affiliation == null) return@mapNotNull null
                doi to OpenAlexEnrichment(abstractText = abstract, countryCode = country, affiliation = affiliation)
            }.toMap()
        }
    }

    /**
     * Fetches on-demand first-author profile stats (h-index, paper count, citation count,
     * affiliations, ORCID) and recent publications from Semantic Scholar's author details API.
     */
    suspend fun fetchAuthorDetails(
        authorId: String,
        excludeArticle: Article? = null,
        maxPapers: Int = 15
    ): SemanticScholarAuthorResult = withContext(Dispatchers.IO) {
        val cleanId = authorId.trim()
        if (cleanId.isEmpty()) {
            return@withContext SemanticScholarAuthorResult(errorMessage = "Missing author ID")
        }
        val url = authorDetailsBaseUrl.trimEnd('/').toHttpUrl().newBuilder()
            .addPathSegment(cleanId)
            .addQueryParameter("fields", AUTHOR_DETAIL_FIELDS)
            .build()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Semantic Scholar HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                parseAuthorDetailsJson(body, excludeArticle, maxPapers)
            }
        }.getOrElse { err ->
            SemanticScholarAuthorResult(
                errorMessage = err.message ?: "Unable to load Semantic Scholar author details"
            )
        }
    }

    internal fun parseAuthorDetailsJson(
        jsonText: String,
        excludeArticle: Article? = null,
        maxPapers: Int = 15
    ): SemanticScholarAuthorResult {
        if (jsonText.isBlank()) return SemanticScholarAuthorResult()
        val dto = json.decodeFromString<S2AuthorDetailsDto>(jsonText)
        val excludeDoi = excludeArticle?.doi?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val excludePmid = excludeArticle?.pmid?.trim()?.takeIf { it.isNotEmpty() }
        val excludeTitle = excludeArticle?.title?.trim()?.lowercase()?.trimEnd('.')?.takeIf { it.isNotEmpty() }

        val papers = dto.papers.mapNotNull { p ->
            val title = cleanAbstract(p.title).replace('\n', ' ').trim().trimEnd('.')
            if (title.isBlank()) return@mapNotNull null
            val pDoi = p.externalIds?.doi?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
            val pPmid = p.externalIds?.pubMed?.trim()?.takeIf { it.isNotEmpty() }
            if ((excludeDoi != null && pDoi == excludeDoi) ||
                (excludePmid != null && pPmid == excludePmid) ||
                (excludeTitle != null && title.lowercase() == excludeTitle)
            ) {
                return@mapNotNull null
            }
            val url = when {
                pDoi != null -> "https://doi.org/$pDoi"
                pPmid != null -> "https://pubmed.ncbi.nlm.nih.gov/$pPmid/"
                !p.url.isNullOrBlank() -> p.url.trim()
                !p.paperId.isNullOrBlank() -> "https://www.semanticscholar.org/paper/${p.paperId.trim()}"
                else -> return@mapNotNull null
            }
            val id = p.paperId?.trim()?.takeIf { it.isNotEmpty() } ?: pDoi ?: pPmid ?: title.hashCode().toString()
            AuthorPaper(
                id = id,
                title = title,
                journal = p.venue?.trim()?.takeIf { it.isNotEmpty() } ?: "Published article",
                pubYear = p.year?.toString().orEmpty(),
                citedByCount = (p.citationCount ?: 0).coerceAtLeast(0),
                url = url
            )
        }.sortedWith(
            compareByDescending<AuthorPaper> { it.pubYear.toIntOrNull() ?: 0 }
                .thenByDescending { it.citedByCount }
                .thenBy { it.title }
        ).take(maxPapers)

        val rawOrcid = dto.externalIds?.orcid?.trim()?.takeIf { it.isNotEmpty() }
        val orcidUrl = rawOrcid?.let {
            if (it.startsWith("http", ignoreCase = true)) it else "https://orcid.org/$it"
        }

        val cleanedAffiliations = dto.affiliations.mapNotNull { it.trim().takeIf { a -> a.isNotEmpty() } }
        val affiliation = cleanedAffiliations.firstOrNull()
        val countryCode = cleanedAffiliations.firstNotNullOfOrNull { CountryFlagColors.detectCountryCode(it) }

        return SemanticScholarAuthorResult(
            name = dto.name?.trim()?.takeIf { it.isNotEmpty() },
            affiliation = affiliation,
            countryCode = countryCode,
            hIndex = dto.hIndex,
            paperCount = dto.paperCount,
            citationCount = dto.citationCount,
            semanticScholarUrl = dto.url?.trim()?.takeIf { it.isNotEmpty() },
            orcidUrl = orcidUrl,
            papers = papers
        )
    }

    /**
     * Fetches first-author metrics (h-index, works count, citation count, ORCID, affiliation)
     * from OpenAlex as a reliable fallback when Semantic Scholar is rate-limited or missing data.
     * Prefers direct ORCID lookup when [orcidId] is known, otherwise resolves the first author's
     * OpenAlex ID from the article's DOI or PMID.
     */
    suspend fun fetchOpenAlexAuthorDetails(
        article: Article,
        orcidId: String? = null
    ): SemanticScholarAuthorResult = withContext(Dispatchers.IO) {
        val cleanOrcid = orcidId?.trim()?.takeIf { it.isNotEmpty() }
        var lastError: String? = null

        if (cleanOrcid != null) {
            val byOrcid = runCatching { fetchOpenAlexAuthorById("orcid:$cleanOrcid") }
                .onFailure { lastError = it.message }
                .getOrNull()
            if (byOrcid != null) return@withContext byOrcid
        }

        val doi = article.doi?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val pmid = article.pmid?.trim()?.takeIf { it.isNotEmpty() }
        val filter = when {
            doi != null -> "doi:$doi"
            pmid != null -> "ids.pmid:$pmid"
            else -> return@withContext SemanticScholarAuthorResult(errorMessage = lastError)
        }

        val authorShortId = runCatching { fetchOpenAlexFirstAuthorId(filter) }
            .onFailure { lastError = it.message }
            .getOrNull()
            ?: return@withContext SemanticScholarAuthorResult(errorMessage = lastError)

        runCatching { fetchOpenAlexAuthorById(authorShortId) }
            .getOrElse { err ->
                SemanticScholarAuthorResult(
                    errorMessage = err.message ?: lastError ?: "Unable to load OpenAlex author details"
                )
            }
            ?: SemanticScholarAuthorResult(errorMessage = lastError)
    }

    private fun fetchOpenAlexFirstAuthorId(filter: String): String? {
        val url = openAlexWorksUrl.toHttpUrl().newBuilder()
            .addQueryParameter("filter", filter)
            .addQueryParameter("select", "authorships")
            .addQueryParameter("per-page", "1")
            .addQueryParameter("mailto", POLITE_POOL_MAILTO)
            .build()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (response.code == 404) return null
            if (!response.isSuccessful) {
                throw IllegalStateException("OpenAlex works HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return null
            val rawId = json.decodeFromString<OpenAlexWorksResponse>(body)
                .results
                .firstOrNull()
                ?.authorships
                ?.firstOrNull()
                ?.author
                ?.id
                ?.trim()
                ?.takeIf { it.isNotEmpty() } ?: return null
            return rawId.substringAfterLast('/').takeIf { it.isNotBlank() }
        }
    }

    private fun fetchOpenAlexAuthorById(idSegment: String): SemanticScholarAuthorResult? {
        val url = openAlexAuthorsBaseUrl.trimEnd('/').toHttpUrl().newBuilder()
            .addPathSegment(idSegment)
            .addQueryParameter("mailto", POLITE_POOL_MAILTO)
            .build()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (response.code == 404) return null
            if (!response.isSuccessful) {
                throw IllegalStateException("OpenAlex author HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return null
            return parseOpenAlexAuthorJson(body)
        }
    }

    private fun extractInstitutionAndCountry(dto: OpenAlexAuthorDto): Pair<String?, String?> {
        val primaryInstitution = dto.lastKnownInstitutions
            .firstOrNull { !it.displayName.isNullOrBlank() || !it.countryCode.isNullOrBlank() }
            ?: dto.affiliations
                .mapNotNull { it.institution }
                .firstOrNull { !it.displayName.isNullOrBlank() || !it.countryCode.isNullOrBlank() }
        val affiliation = primaryInstitution?.displayName?.trim()?.takeIf { it.isNotEmpty() }
        val rawCountryCode = primaryInstitution?.countryCode?.trim()?.uppercase()?.takeIf { it.length == 2 }
            ?: dto.lastKnownInstitutions
                .firstNotNullOfOrNull { it.countryCode?.trim()?.uppercase()?.takeIf { c -> c.length == 2 } }
            ?: dto.affiliations
                .firstNotNullOfOrNull { it.institution?.countryCode?.trim()?.uppercase()?.takeIf { c -> c.length == 2 } }
        val countryCode = CountryFlagColors.refineCountryCode(rawCountryCode, affiliation)
        return affiliation to countryCode
    }

    internal fun parseOpenAlexAuthorJson(jsonText: String): SemanticScholarAuthorResult {
        if (jsonText.isBlank()) return SemanticScholarAuthorResult()
        val dto = json.decodeFromString<OpenAlexAuthorDto>(jsonText)
        val rawOrcid = dto.orcid?.trim()?.takeIf { it.isNotEmpty() }
        val orcidUrl = rawOrcid?.let {
            if (it.startsWith("http", ignoreCase = true)) it else "https://orcid.org/$it"
        }
        val (affiliation, countryCode) = extractInstitutionAndCountry(dto)

        return SemanticScholarAuthorResult(
            name = dto.displayName?.trim()?.takeIf { it.isNotEmpty() },
            affiliation = affiliation,
            countryCode = countryCode,
            hIndex = dto.summaryStats?.hIndex,
            paperCount = dto.worksCount,
            citationCount = dto.citedByCount,
            orcidUrl = orcidUrl
        )
    }

    /**
     * Proactively resolves missing first-author countries (and affiliations) for a small lookahead
     * window of feed articles using batched OpenAlex author/work lookups (ORCID -> DOI -> OpenAlex
     * author ID) with a lightweight Semantic Scholar author fallback.
     *
     * Returns only the articles that gained a country code or affiliation.
     */
    suspend fun resolveFirstAuthorCountries(articles: List<Article>): List<Article> = withContext(Dispatchers.IO) {
        if (articles.isEmpty()) return@withContext emptyList()
        val updated = articles.toMutableList()
        val changedIndices = linkedSetOf<Int>()

        fun applyResolved(index: Int, affiliation: String?, countryCode: String?) {
            val current = updated[index]
            val nextAffiliation = current.firstAuthorAffiliation ?: affiliation
            val nextCountry = CountryFlagColors.refineCountryCode(
                countryCode = current.firstAuthorCountryCode ?: countryCode,
                affiliation = nextAffiliation
            )
            if (nextAffiliation != current.firstAuthorAffiliation || nextCountry != current.firstAuthorCountryCode) {
                updated[index] = current.copy(
                    firstAuthorAffiliation = nextAffiliation,
                    firstAuthorCountryCode = nextCountry
                )
                changedIndices.add(index)
            }
        }

        // Step 1: Batched OpenAlex /authors lookup by ORCID (works even for brand-new papers not yet in /works)
        val orcidTargets = updated.mapIndexedNotNull { idx, article ->
            if (!article.firstAuthorCountryCode.isNullOrBlank()) return@mapIndexedNotNull null
            val orcid = FeedEngine.extractOrcidId(article.firstAuthorOrcidUrl) ?: return@mapIndexedNotNull null
            idx to orcid.lowercase()
        }
        if (orcidTargets.isNotEmpty()) {
            val distinctOrcids = orcidTargets.map { it.second }.distinct()
            val byOrcid = mutableMapOf<String, Pair<String?, String?>>()
            distinctOrcids.chunked(25).forEach { chunk ->
                val authors = runCatching {
                    fetchOpenAlexAuthorsBatch(
                        filter = "orcid:" + chunk.joinToString("|"),
                        perPage = chunk.size
                    )
                }.getOrNull().orEmpty()
                authors.forEach { dto ->
                    val key = FeedEngine.extractOrcidId(dto.orcid)?.lowercase() ?: return@forEach
                    val pair = extractInstitutionAndCountry(dto)
                    if (pair.first != null || pair.second != null) {
                        byOrcid[key] = pair
                    }
                }
            }
            orcidTargets.forEach { (idx, orcidKey) ->
                val found = byOrcid[orcidKey] ?: return@forEach
                applyResolved(idx, found.first, found.second)
            }
        }

        // Step 2: Batched OpenAlex /works lookup by DOI for remaining unresolved articles
        val doiTargets = updated.mapIndexedNotNull { idx, article ->
            if (!article.firstAuthorCountryCode.isNullOrBlank()) return@mapIndexedNotNull null
            val doi = article.doi?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return@mapIndexedNotNull null
            idx to doi
        }
        val pendingAuthorIdByIndex = mutableMapOf<Int, String>()
        if (doiTargets.isNotEmpty()) {
            val distinctDois = doiTargets.map { it.second }.distinct()
            val worksByDoi = mutableMapOf<String, OpenAlexWorkCountryInfo>()
            distinctDois.chunked(OPENALEX_BATCH_SIZE).forEach { chunk ->
                runCatching { fetchOpenAlexWorksCountryInfo(chunk) }
                    .getOrNull()
                    ?.let { worksByDoi.putAll(it) }
            }
            doiTargets.forEach { (idx, doiKey) ->
                val info = worksByDoi[doiKey] ?: return@forEach
                applyResolved(idx, info.affiliation, info.countryCode)
                if (updated[idx].firstAuthorCountryCode.isNullOrBlank() && !info.authorShortId.isNullOrBlank()) {
                    pendingAuthorIdByIndex[idx] = info.authorShortId
                }
            }
        }

        // Step 3: Batched OpenAlex /authors lookup by author ID when the work lacked institution metadata
        if (pendingAuthorIdByIndex.isNotEmpty()) {
            val distinctAuthorIds = pendingAuthorIdByIndex.values.distinct()
            val byAuthorId = mutableMapOf<String, Pair<String?, String?>>()
            distinctAuthorIds.chunked(25).forEach { chunk ->
                val authors = runCatching {
                    fetchOpenAlexAuthorsBatch(
                        filter = "openalex:" + chunk.joinToString("|"),
                        perPage = chunk.size
                    )
                }.getOrNull().orEmpty()
                authors.forEach { dto ->
                    val key = dto.id?.substringAfterLast('/')?.trim()?.uppercase()
                        ?.takeIf { it.isNotEmpty() } ?: return@forEach
                    val pair = extractInstitutionAndCountry(dto)
                    if (pair.first != null || pair.second != null) {
                        byAuthorId[key] = pair
                    }
                }
            }
            pendingAuthorIdByIndex.forEach { (idx, authorId) ->
                val found = byAuthorId[authorId.uppercase()] ?: return@forEach
                applyResolved(idx, found.first, found.second)
            }
        }

        // Step 4: Lightweight Semantic Scholar author fallback for still-unresolved articles with an S2 author ID
        val s2Targets = updated.mapIndexedNotNull { idx, article ->
            if (!article.firstAuthorCountryCode.isNullOrBlank()) return@mapIndexedNotNull null
            val s2Id = FeedEngine.extractSemanticScholarAuthorId(article.firstAuthorProfileUrl)
                ?: return@mapIndexedNotNull null
            idx to s2Id
        }
        if (s2Targets.isNotEmpty()) {
            val sem = Semaphore(3)
            val s2Results = coroutineScope {
                s2Targets.map { (idx, s2Id) ->
                    async {
                        sem.withPermit {
                            idx to runCatching {
                                fetchAuthorDetails(authorId = s2Id, excludeArticle = updated[idx], maxPapers = 1)
                            }.getOrNull()
                        }
                    }
                }.awaitAll()
            }
            s2Results.forEach { (idx, result) ->
                if (result != null) {
                    applyResolved(idx, result.affiliation, result.countryCode)
                }
            }
        }

        changedIndices.map { updated[it] }
    }

    private fun fetchOpenAlexAuthorsBatch(filter: String, perPage: Int): List<OpenAlexAuthorDto> {
        val url = openAlexAuthorsBaseUrl.trimEnd('/').toHttpUrl().newBuilder()
            .addQueryParameter("filter", filter)
            .addQueryParameter("select", "id,orcid,last_known_institutions,affiliations")
            .addQueryParameter("per-page", perPage.coerceAtLeast(1).toString())
            .addQueryParameter("mailto", POLITE_POOL_MAILTO)
            .build()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            return json.decodeFromString<OpenAlexAuthorsListResponse>(body).results
        }
    }

    private fun fetchOpenAlexWorksCountryInfo(dois: List<String>): Map<String, OpenAlexWorkCountryInfo> {
        val filter = "doi:" + dois.joinToString("|") { it.lowercase() }
        val url = openAlexWorksUrl.toHttpUrl().newBuilder()
            .addQueryParameter("filter", filter)
            .addQueryParameter("select", "doi,authorships")
            .addQueryParameter("per-page", dois.size.toString())
            .addQueryParameter("mailto", POLITE_POOL_MAILTO)
            .build()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyMap()
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyMap()
            return json.decodeFromString<OpenAlexWorksResponse>(body).results.mapNotNull { work ->
                val doi = work.doi
                    ?.removePrefix("https://doi.org/")
                    ?.removePrefix("http://doi.org/")
                    ?.trim()
                    ?.lowercase()
                    ?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val firstAuthorship = work.authorships.firstOrNull() ?: return@mapNotNull null
                val affiliation = firstAuthorship.institutions
                    .firstNotNullOfOrNull { it.displayName?.trim()?.takeIf { name -> name.isNotEmpty() } }
                val rawCountry = (firstAuthorship.countries.firstOrNull()
                    ?: firstAuthorship.institutions.firstOrNull { !it.countryCode.isNullOrBlank() }?.countryCode)
                    ?.trim()?.uppercase()?.takeIf { it.length == 2 }
                val country = CountryFlagColors.refineCountryCode(rawCountry, affiliation)
                val authorShortId = firstAuthorship.author?.id
                    ?.substringAfterLast('/')
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                if (affiliation == null && country == null && authorShortId == null) return@mapNotNull null
                doi to OpenAlexWorkCountryInfo(
                    affiliation = affiliation,
                    countryCode = country,
                    authorShortId = authorShortId
                )
            }.toMap()
        }
    }
}

@Serializable
private data class S2BatchRequest(
    val ids: List<String>
)

@Serializable
private data class S2BatchPaperDto(
    val paperId: String? = null,
    val authors: List<S2AuthorDto> = emptyList(),
    @SerialName("abstract") val abstractText: String? = null,
    val tldr: S2TldrDto? = null
)

@Serializable
private data class S2TldrDto(
    val text: String? = null
)

@Serializable
private data class S2AuthorDto(
    val authorId: String? = null,
    val name: String? = null,
    val url: String? = null,
    val hIndex: Int? = null
)

@Serializable
private data class S2AuthorDetailsDto(
    val authorId: String? = null,
    val name: String? = null,
    val url: String? = null,
    val affiliations: List<String> = emptyList(),
    val paperCount: Int? = null,
    val citationCount: Int? = null,
    val hIndex: Int? = null,
    val externalIds: S2AuthorExternalIdsDto? = null,
    val papers: List<S2AuthorPaperDto> = emptyList()
)

@Serializable
private data class S2AuthorExternalIdsDto(
    @SerialName("ORCID") val orcid: String? = null
)

@Serializable
private data class S2AuthorPaperDto(
    val paperId: String? = null,
    val title: String? = null,
    val venue: String? = null,
    val year: Int? = null,
    val citationCount: Int? = null,
    val url: String? = null,
    val externalIds: S2PaperExternalIdsDto? = null
)

@Serializable
private data class S2PaperExternalIdsDto(
    @SerialName("DOI") val doi: String? = null,
    @SerialName("PubMed") val pubMed: String? = null
)

@Serializable
private data class OpenAlexWorksResponse(
    val results: List<OpenAlexWorkDto> = emptyList()
)

@Serializable
private data class OpenAlexWorkDto(
    val doi: String? = null,
    @SerialName("abstract_inverted_index") val abstractInvertedIndex: Map<String, List<Int>>? = null,
    val authorships: List<OpenAlexAuthorshipDto> = emptyList()
)

@Serializable
private data class OpenAlexAuthorshipDto(
    val author: OpenAlexAuthorRefDto? = null,
    val countries: List<String> = emptyList(),
    val institutions: List<OpenAlexInstitutionDto> = emptyList()
)

@Serializable
private data class OpenAlexAuthorRefDto(
    val id: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    val orcid: String? = null
)

@Serializable
private data class OpenAlexInstitutionDto(
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("country_code") val countryCode: String? = null
)

@Serializable
private data class OpenAlexAuthorDto(
    val id: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    val orcid: String? = null,
    @SerialName("works_count") val worksCount: Int? = null,
    @SerialName("cited_by_count") val citedByCount: Int? = null,
    @SerialName("summary_stats") val summaryStats: OpenAlexSummaryStatsDto? = null,
    val affiliations: List<OpenAlexAuthorAffiliationDto> = emptyList(),
    @SerialName("last_known_institutions") val lastKnownInstitutions: List<OpenAlexInstitutionDto> = emptyList()
)

@Serializable
private data class OpenAlexSummaryStatsDto(
    @SerialName("h_index") val hIndex: Int? = null
)

@Serializable
private data class OpenAlexAuthorAffiliationDto(
    val institution: OpenAlexInstitutionDto? = null
)

@Serializable
private data class OpenAlexAuthorsListResponse(
    val results: List<OpenAlexAuthorDto> = emptyList()
)

private data class OpenAlexWorkCountryInfo(
    val affiliation: String? = null,
    val countryCode: String? = null,
    val authorShortId: String? = null
)

private data class OpenAlexEnrichment(
    val abstractText: String? = null,
    val countryCode: String? = null,
    val affiliation: String? = null
)

@Serializable
private data class CrossrefBatchResponse(
    val message: CrossrefBatchMessage? = null
)

@Serializable
private data class CrossrefBatchMessage(
    val items: List<CrossrefBatchItem> = emptyList()
)

@Serializable
private data class CrossrefBatchItem(
    @SerialName("DOI") val doi: String? = null,
    @SerialName("abstract") val abstractText: String? = null
)
