package com.contagious.app.model

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit

const val BUY_ME_A_TEA_URL = "https://paypal.me/IdanDrinksTea"

enum class SortOption(val label: String) {
    PUBLISH_DATE_DESC("Publish Date ↓"),
    IMPACT_FACTOR_DESC("Impact Factor ↓"),
    H_INDEX_DESC("h-index ↓"),
    CITATIONS_DESC("Citations ↓")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

data class DiseaseCategory(
    val id: String,
    val name: String,
    val shortName: String,
    val description: String,
    val queryTerms: List<String>,
    val matchKeywords: List<String>
)

data class ScientificJournal(
    val id: String,
    val name: String,
    val shortCode: String,
    val mastheadSubtitle: String,
    val publisher: String,
    val issn: String,
    val eIssn: String,
    val impactFactor: Double,
    val isGeneralMedicine: Boolean,
    val isOpenAccess: Boolean,
    val primaryColorHex: Long,
    val accentColorHex: Long,
    val textColorHex: Long = 0xFFFFFFFF
)

@Serializable
data class Article(
    val id: String,
    val title: String,
    val description: String,
    val fullTextUrl: String,
    val firstAuthor: String,
    val journalId: String,
    val journalName: String,
    val impactFactor: Double,
    val publishedDateIso: String, // YYYY-MM-DD
    val categoryIds: List<String>,
    val doi: String? = null,
    val pmid: String? = null,
    val pmcid: String? = null,
    val isOpenAccess: Boolean = false,
    val firstAuthorProfileUrl: String? = null,
    val firstAuthorOrcidUrl: String? = null,
    val firstAuthorHIndex: Int? = null,
    val firstAuthorCountryCode: String? = null,
    val firstAuthorAffiliation: String? = null,
    val citedByCount: Int = 0,
    val publicationType: String? = null,
    val keywords: List<String> = emptyList(),
    val tldr: String? = null
) {
    fun publishedLocalDate(): LocalDate? = runCatching { LocalDate.parse(publishedDateIso) }.getOrNull()
}

data class CitingArticle(
    val id: String,
    val title: String,
    val authors: String,
    val journal: String,
    val pubYear: String,
    val citedByCount: Int = 0,
    val url: String
)

data class AuthorPaper(
    val id: String,
    val title: String,
    val journal: String,
    val pubYear: String,
    val citedByCount: Int = 0,
    val url: String
)

data class AuthorProfile(
    val name: String,
    val countryCode: String? = null,
    val affiliation: String? = null,
    val hIndex: Int? = null,
    val paperCount: Int? = null,
    val citationCount: Int? = null,
    val semanticScholarUrl: String,
    val orcidUrl: String? = null,
    val pubMedUrl: String,
    val googleScholarUrl: String,
    val papers: List<AuthorPaper> = emptyList(),
    val isNameSearchFallback: Boolean = false
)

data class FeedConfig(
    val selectedCategoryIds: Set<String> = ContagiousCatalog.defaultCategoryIds,
    val selectedJournalIds: Set<String> = ContagiousCatalog.defaultJournalIds,
    val maxDaysToKeep: Int = DEFAULT_MAX_DAYS,
    val sortOption: SortOption = SortOption.PUBLISH_DATE_DESC,
    val savedSortOption: SortOption = SortOption.PUBLISH_DATE_DESC,
    val removedArticleIds: Set<String> = emptySet(),
    val savedArticleIds: Set<String> = emptySet(),
    val fontScale: Float = DEFAULT_FONT_SCALE,
    val onlyWithAbstract: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK
) {
    companion object {
        const val DEFAULT_MAX_DAYS = 30
        const val MIN_DAYS = 1
        const val MAX_DAYS = 365
        const val DEFAULT_FONT_SCALE = 1.0f
        const val MIN_FONT_SCALE = 0.85f
        const val MAX_FONT_SCALE = 1.40f
    }
}

object ContagiousCatalog {

    val categories: List<DiseaseCategory> = listOf(
        DiseaseCategory(
            id = "virology",
            name = "Virology & Emerging Viruses",
            shortName = "Virology",
            description = "Influenza, RSV, SARS-CoV-2, dengue, mpox, Ebola, measles & arboviruses",
            queryTerms = listOf(
                "influenza", "SARS-CoV-2", "COVID-19", "respiratory syncytial virus",
                "dengue", "mpox", "monkeypox", "ebola", "measles", "arbovirus",
                "norovirus", "hepatitis virus", "chikungunya", "zika", "hantavirus"
            ),
            matchKeywords = listOf(
                "virus", "viral", "influenza", "h5n1", "h7n7", "sars-cov", "covid",
                "rsv", "respiratory syncytial", "dengue", "mpox", "monkeypox", "ebola",
                "marburg", "measles", "arbovirus", "norovirus", "hepatitis", "chikungunya",
                "zika", "west nile", "rabies", "enterovirus", "adenovirus", "herpes", "cmv"
            )
        ),
        DiseaseCategory(
            id = "amr",
            name = "Antimicrobial Resistance (AMR)",
            shortName = "AMR",
            description = "MDR pathogens, MRSA, carbapenemases, ESBL & antibiotic stewardship",
            queryTerms = listOf(
                "antimicrobial resistance", "antibiotic resistance", "carbapenem",
                "MRSA", "multidrug-resistant", "antimicrobial stewardship", "ESBL"
            ),
            matchKeywords = listOf(
                "antimicrobial resistance", "antibiotic resistance", "drug-resistant",
                "multidrug-resistant", "mdr", "xdr", "panresistant", "carbapenem",
                "mrsa", "esbl", "vancomycin-resistant", "stewardship", "beta-lactamase",
                "colistin", "antifungal resistance", "echinocandin-resistant"
            )
        ),
        DiseaseCategory(
            id = "vaccines",
            name = "Vaccines & Immunology",
            shortName = "Vaccines",
            description = "mRNA vaccines, immunization efficacy, neutralizing antibodies & adjuvants",
            queryTerms = listOf(
                "vaccine", "vaccination", "immunization", "immunogenicity",
                "neutralizing antibody", "mRNA vaccine"
            ),
            matchKeywords = listOf(
                "vaccine", "vaccines", "vaccination", "immunization", "immunogenicity",
                "neutralizing antibod", "adjuvant", "booster", "mrna", "seroprotection",
                "herd immunity", "toxoid", "conjugate vaccine"
            )
        ),
        DiseaseCategory(
            id = "bacterial",
            name = "Bacterial Infections & Sepsis",
            shortName = "Bacterial",
            description = "Bacteremia, sepsis, pneumonia, meningitis, Staph, Strep & Gram-negatives",
            queryTerms = listOf(
                "sepsis", "bacteremia", "Staphylococcus", "Streptococcus",
                "Pseudomonas", "Klebsiella", "Clostridioides difficile", "meningitis"
            ),
            matchKeywords = listOf(
                "bacteria", "bacterial", "sepsis", "septic", "bacteremia", "bloodstream",
                "staphylococcus", "streptococcus", "pseudomonas", "klebsiella",
                "escherichia coli", "e. coli", "clostridioides", "c. difficile", "salmonella",
                "shigella", "legionella", "bordetella", "pertussis", "meningitis",
                "endocarditis", "pneumonia", "acinetobacter", "enterococcus", "orientia", "rickettsia"
            )
        ),
        DiseaseCategory(
            id = "hiv_sti",
            name = "HIV & Sexually Transmitted Infections",
            shortName = "HIV & STIs",
            description = "HIV, antiretrovirals, PrEP, syphilis, gonorrhea & chlamydia",
            queryTerms = listOf(
                "HIV", "antiretroviral", "syphilis", "gonorrhea", "chlamydia",
                "sexually transmitted"
            ),
            matchKeywords = listOf(
                "hiv", "aids", "antiretroviral", "prep", "pre-exposure prophylaxis",
                "syphilis", "treponema", "gonorrhea", "gonorrhoeae", "chlamydia",
                "sexually transmitted", "sti", "hpv", "papillomavirus"
            )
        ),
        DiseaseCategory(
            id = "tb",
            name = "Tuberculosis & Mycobacteria",
            shortName = "Tuberculosis",
            description = "Mycobacterium tuberculosis, MDR-TB, NTM & latent TB regimens",
            queryTerms = listOf(
                "tuberculosis", "Mycobacterium", "rifampicin", "nontuberculous mycobacteria"
            ),
            matchKeywords = listOf(
                "tuberculosis", "mycobacterium", "mycobacterial", "rifampicin",
                "isoniazid", "bedaquiline", "ntm", "bcg", "latent tb", "mdr-tb"
            )
        ),
        DiseaseCategory(
            id = "parasitology",
            name = "Parasitology & Tropical Medicine",
            shortName = "Tropical",
            description = "Malaria, Plasmodium, leishmaniasis, Chagas & vector-borne infections",
            queryTerms = listOf(
                "malaria", "Plasmodium", "leishmaniasis", "Chagas", "schistosomiasis",
                "trypanosomiasis", "helminth"
            ),
            matchKeywords = listOf(
                "malaria", "plasmodium", "parasite", "parasitic", "leishmania",
                "chagas", "trypanosoma", "schistosom", "helminth", "toxoplasma",
                "cryptosporidium", "giardia", "filariasis", "vector-borne", "mosquito", "tick-borne"
            )
        ),
        DiseaseCategory(
            id = "mycology",
            name = "Mycology & Fungal Infections",
            shortName = "Mycology",
            description = "Candida auris, Aspergillus, Cryptococcus & invasive fungal disease",
            queryTerms = listOf(
                "Candida", "Aspergillus", "Cryptococcus", "invasive fungal",
                "antifungal", "mucormycosis"
            ),
            matchKeywords = listOf(
                "fungal", "fungus", "candida", "candidemia", "aspergillus", "aspergillosis",
                "cryptococcus", "cryptococcal", "antifungal", "mucormycosis", "histoplasma",
                "coccidioides", "mycosis", "echinocandin", "azole"
            )
        ),
        DiseaseCategory(
            id = "epidemiology",
            name = "Epidemiology & Outbreak Surveillance",
            shortName = "Outbreaks",
            description = "Outbreak investigations, genomic surveillance, wastewater & pandemics",
            queryTerms = listOf(
                "outbreak", "epidemiology", "surveillance", "transmission",
                "pandemic", "wastewater surveillance"
            ),
            matchKeywords = listOf(
                "outbreak", "epidemic", "pandemic", "surveillance", "transmission",
                "incidence", "prevalence", "wastewater", "contact tracing", "nosocomial",
                "hospital-acquired", "zoonotic", "spillover", "public health", "cluster"
            )
        ),
        DiseaseCategory(
            id = "diagnostics",
            name = "Diagnostics & Therapeutics",
            shortName = "Therapeutics",
            description = "Metagenomics, rapid PCR, antivirals, monoclonals & phage therapy",
            queryTerms = listOf(
                "metagenomic", "antiviral", "monoclonal antibody", "phage therapy",
                "diagnostic", "clinical trial"
            ),
            matchKeywords = listOf(
                "diagnostic", "metagenom", "pcr", "sequencing", "crispr", "assay",
                "antiviral", "antibiotic", "monoclonal", "phage", "therapeutic",
                "clinical trial", "randomized", "treatment", "regimen", "prophylaxis"
            )
        )
    )

    val journals: List<ScientificJournal> = listOf(
        ScientificJournal(
            id = "lancet",
            name = "The Lancet",
            shortCode = "LANCET",
            mastheadSubtitle = "THE LANCET",
            publisher = "Elsevier",
            issn = "0140-6736",
            eIssn = "1474-547X",
            impactFactor = 98.4,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF00539B,
            accentColorHex = 0xFFE35205
        ),
        ScientificJournal(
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
        ),
        ScientificJournal(
            id = "jama",
            name = "JAMA",
            shortCode = "JAMA",
            mastheadSubtitle = "J AM MED ASSOC",
            publisher = "AMA",
            issn = "0098-7484",
            eIssn = "1538-3598",
            impactFactor = 63.1,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF1D2951,
            accentColorHex = 0xFFC8102E
        ),
        ScientificJournal(
            id = "nat_med",
            name = "Nature Medicine",
            shortCode = "NatMed",
            mastheadSubtitle = "NATURE",
            publisher = "Springer Nature",
            issn = "1078-8956",
            eIssn = "1546-170X",
            impactFactor = 58.7,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF1A1F2E,
            accentColorHex = 0xFFE11D48
        ),
        ScientificJournal(
            id = "lancet_id",
            name = "The Lancet Infectious Diseases",
            shortCode = "TLID",
            mastheadSubtitle = "LANCET ID",
            publisher = "Elsevier",
            issn = "1473-3099",
            eIssn = "1474-4457",
            impactFactor = 36.4,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF7A1C1C,
            accentColorHex = 0xFFF59E0B
        ),
        ScientificJournal(
            id = "lancet_microbe",
            name = "The Lancet Microbe",
            shortCode = "TLM",
            mastheadSubtitle = "MICROBE",
            publisher = "Elsevier",
            issn = "2666-5247",
            eIssn = "2666-5247",
            impactFactor = 20.9,
            isGeneralMedicine = false,
            isOpenAccess = true,
            primaryColorHex = 0xFF065F46,
            accentColorHex = 0xFF34D399
        ),
        ScientificJournal(
            id = "cell_host_microbe",
            name = "Cell Host & Microbe",
            shortCode = "CH&M",
            mastheadSubtitle = "CELL PRESS",
            publisher = "Cell Press",
            issn = "1931-3128",
            eIssn = "1934-6069",
            impactFactor = 20.6,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF005A8D,
            accentColorHex = 0xFF38BDF8
        ),
        ScientificJournal(
            id = "nat_micro",
            name = "Nature Microbiology",
            shortCode = "NatMic",
            mastheadSubtitle = "NATURE",
            publisher = "Springer Nature",
            issn = "2058-5276",
            eIssn = "2058-5276",
            impactFactor = 20.5,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF1E3A5F,
            accentColorHex = 0xFF2DD4BF
        ),
        ScientificJournal(
            id = "cmr",
            name = "Clinical Microbiology Reviews",
            shortCode = "CMR",
            mastheadSubtitle = "ASM JOURNALS",
            publisher = "ASM",
            issn = "0893-8512",
            eIssn = "1098-6618",
            impactFactor = 19.0,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF4C1D95,
            accentColorHex = 0xFFA78BFA
        ),
        ScientificJournal(
            id = "cmi",
            name = "Clinical Microbiology and Infection",
            shortCode = "CMI",
            mastheadSubtitle = "ESCMID",
            publisher = "ESCMID / Elsevier",
            issn = "1198-743X",
            eIssn = "1469-0691",
            impactFactor = 10.9,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF0F766E,
            accentColorHex = 0xFF5EEAD4
        ),
        ScientificJournal(
            id = "eurosurveillance",
            name = "Eurosurveillance",
            shortCode = "EuroS",
            mastheadSubtitle = "ECDC",
            publisher = "ECDC",
            issn = "1025-496X",
            eIssn = "1560-7917",
            impactFactor = 9.9,
            isGeneralMedicine = false,
            isOpenAccess = true,
            primaryColorHex = 0xFF003399,
            accentColorHex = 0xFFFFCC00
        ),
        ScientificJournal(
            id = "cid",
            name = "Clinical Infectious Diseases",
            shortCode = "CID",
            mastheadSubtitle = "IDSA / OUP",
            publisher = "Oxford Univ. Press",
            issn = "1058-4838",
            eIssn = "1537-6591",
            impactFactor = 8.2,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF002147,
            accentColorHex = 0xFF60A5FA
        ),
        ScientificJournal(
            id = "eid",
            name = "Emerging Infectious Diseases",
            shortCode = "EID",
            mastheadSubtitle = "CDC",
            publisher = "CDC",
            issn = "1080-6040",
            eIssn = "1080-6059",
            impactFactor = 7.2,
            isGeneralMedicine = false,
            isOpenAccess = true,
            primaryColorHex = 0xFF0B4F6C,
            accentColorHex = 0xFF22C55E
        ),
        ScientificJournal(
            id = "jcm",
            name = "Journal of Clinical Microbiology",
            shortCode = "JCM",
            mastheadSubtitle = "ASM JOURNALS",
            publisher = "ASM",
            issn = "0095-1137",
            eIssn = "1098-660X",
            impactFactor = 6.1,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF1D4ED8,
            accentColorHex = 0xFF93C5FD
        ),
        ScientificJournal(
            id = "plos_pathogens",
            name = "PLOS Pathogens",
            shortCode = "PLOS",
            mastheadSubtitle = "PATHOGENS",
            publisher = "PLOS",
            issn = "1553-7366",
            eIssn = "1553-7374",
            impactFactor = 5.5,
            isGeneralMedicine = false,
            isOpenAccess = true,
            primaryColorHex = 0xFF5B21B6,
            accentColorHex = 0xFFF472B6
        ),
        ScientificJournal(
            id = "mbio",
            name = "mBio",
            shortCode = "mBio",
            mastheadSubtitle = "ASM OPEN",
            publisher = "ASM",
            issn = "2150-7511",
            eIssn = "2150-7511",
            impactFactor = 5.1,
            isGeneralMedicine = false,
            isOpenAccess = true,
            primaryColorHex = 0xFF9A3412,
            accentColorHex = 0xFFFB923C
        ),
        ScientificJournal(
            id = "jid",
            name = "The Journal of Infectious Diseases",
            shortCode = "JID",
            mastheadSubtitle = "IDSA / OUP",
            publisher = "Oxford Univ. Press",
            issn = "0022-1899",
            eIssn = "1537-6613",
            impactFactor = 5.0,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF1E40AF,
            accentColorHex = 0xFF93C5FD
        ),
        ScientificJournal(
            id = "ijid",
            name = "International Journal of Infectious Diseases",
            shortCode = "IJID",
            mastheadSubtitle = "ISID",
            publisher = "Elsevier",
            issn = "1201-9712",
            eIssn = "1878-3511",
            impactFactor = 4.8,
            isGeneralMedicine = false,
            isOpenAccess = true,
            primaryColorHex = 0xFF155E75,
            accentColorHex = 0xFF67E8F9
        ),
        ScientificJournal(
            id = "aac",
            name = "Antimicrobial Agents and Chemotherapy",
            shortCode = "AAC",
            mastheadSubtitle = "ASM JOURNALS",
            publisher = "ASM",
            issn = "0066-4804",
            eIssn = "1098-6596",
            impactFactor = 4.1,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF3730A3,
            accentColorHex = 0xFFA5B4FC
        ),
        ScientificJournal(
            id = "jac",
            name = "Journal of Antimicrobial Chemotherapy",
            shortCode = "JAC",
            mastheadSubtitle = "BSAC / OUP",
            publisher = "Oxford Univ. Press",
            issn = "0305-7453",
            eIssn = "1460-2091",
            impactFactor = 3.9,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF064E3B,
            accentColorHex = 0xFF6EE7B7
        ),
        ScientificJournal(
            id = "ofid",
            name = "Open Forum Infectious Diseases",
            shortCode = "OFID",
            mastheadSubtitle = "IDSA / OUP",
            publisher = "Oxford Univ. Press",
            issn = "2328-8957",
            eIssn = "2328-8957",
            impactFactor = 3.8,
            isGeneralMedicine = false,
            isOpenAccess = true,
            primaryColorHex = 0xFF0369A1,
            accentColorHex = 0xFF7DD3FC
        ),
        ScientificJournal(
            id = "plos_ntd",
            name = "PLOS Neglected Tropical Diseases",
            shortCode = "PNTD",
            mastheadSubtitle = "PLOS NTD",
            publisher = "PLOS",
            issn = "1935-2727",
            eIssn = "1935-2735",
            impactFactor = 3.4,
            isGeneralMedicine = false,
            isOpenAccess = true,
            primaryColorHex = 0xFF6D28D9,
            accentColorHex = 0xFFC4B5FD
        ),
        ScientificJournal(
            id = "bmc_id",
            name = "BMC Infectious Diseases",
            shortCode = "BMC ID",
            mastheadSubtitle = "SPRINGER NATURE",
            publisher = "Springer Nature",
            issn = "1471-2334",
            eIssn = "1471-2334",
            impactFactor = 3.4,
            isGeneralMedicine = false,
            isOpenAccess = true,
            primaryColorHex = 0xFF1E293B,
            accentColorHex = 0xFF38BDF8
        )
    )

    val defaultCategoryIds: Set<String> = categories.map { it.id }.toSet()
    val defaultJournalIds: Set<String> = journals.map { it.id }.toSet()

    private val journalByIdMap: Map<String, ScientificJournal> = journals.associateBy { it.id }
    private val categoryByIdMap: Map<String, DiseaseCategory> = categories.associateBy { it.id }

    private val journalByIssnMap: Map<String, ScientificJournal> = buildMap {
        journals.forEach { journal ->
            put(journal.issn.trim().uppercase(), journal)
            put(journal.eIssn.trim().uppercase(), journal)
        }
    }

    fun journalById(id: String): ScientificJournal? = journalByIdMap[id]

    fun categoryById(id: String): DiseaseCategory? = categoryByIdMap[id]

    fun matchJournal(issnRaw: String?, eIssnRaw: String?, titleRaw: String?): ScientificJournal? {
        val candidates = buildList {
            if (!issnRaw.isNullOrBlank()) {
                issnRaw.split(";", ",", " ").forEach { token ->
                    val clean = token.trim().uppercase()
                    if (clean.isNotEmpty()) add(clean)
                }
            }
            if (!eIssnRaw.isNullOrBlank()) {
                eIssnRaw.split(";", ",", " ").forEach { token ->
                    val clean = token.trim().uppercase()
                    if (clean.isNotEmpty()) add(clean)
                }
            }
        }
        for (issn in candidates) {
            journalByIssnMap[issn]?.let { return it }
        }
        val normalizedTitle = titleRaw?.trim()?.lowercase() ?: return null
        return journals.firstOrNull { j ->
            val jLower = j.name.lowercase()
            normalizedTitle == jLower ||
                normalizedTitle.contains(jLower) ||
                jLower.contains(normalizedTitle) ||
                normalizedTitle == j.mastheadSubtitle.lowercase()
        }
    }

    fun classifyCategories(title: String, abstractText: String): List<String> {
        val haystack = "$title $abstractText".lowercase()
        val matched = categories.filter { category ->
            category.matchKeywords.any { keyword -> haystack.contains(keyword) }
        }.map { it.id }
        return if (matched.isNotEmpty()) matched else listOf("epidemiology")
    }
}

object FeedEngine {

    /**
     * Filters articles by selected journals, selected categories, maximum age in days,
     * removed IDs, and optional search text, then sorts descending by publishing date
     * or descending by journal impact factor.
     */
    fun processFeed(
        articles: List<Article>,
        config: FeedConfig,
        searchQuery: String = "",
        today: LocalDate = LocalDate.now(),
        quickJournalId: String? = null,
        quickCategoryId: String? = null
    ): List<Article> {
        val maxDays = config.maxDaysToKeep.coerceIn(FeedConfig.MIN_DAYS, FeedConfig.MAX_DAYS)
        val oldestAllowedDate = today.minusDays(maxDays.toLong())
        val normalizedSearch = searchQuery.trim().lowercase()

        val filtered = articles.asSequence()
            .filter { it.id !in config.removedArticleIds }
            .filter { it.id !in config.savedArticleIds }
            .filter {
                !config.onlyWithAbstract ||
                    (it.description.isNotBlank() && !it.description.trimStart().startsWith("Recently published in "))
            }
            .filter {
                if (!quickJournalId.isNullOrBlank()) {
                    it.journalId == quickJournalId
                } else {
                    config.selectedJournalIds.isEmpty() || it.journalId in config.selectedJournalIds
                }
            }
            .filter { article ->
                if (!quickCategoryId.isNullOrBlank()) {
                    quickCategoryId in article.categoryIds
                } else {
                    config.selectedCategoryIds.isEmpty() ||
                        article.categoryIds.any { it in config.selectedCategoryIds }
                }
            }
            .filter { article ->
                val date = article.publishedLocalDate() ?: return@filter true
                !date.isBefore(oldestAllowedDate)
            }
            .filter { article -> matchesSearch(article, normalizedSearch) }
            .distinctBy { it.id }
            .toList()

        return sortArticles(filtered, config.sortOption)
    }

    fun filterAndSortSaved(
        articles: List<Article>,
        sortOption: SortOption,
        searchQuery: String = ""
    ): List<Article> {
        val normalizedSearch = searchQuery.trim().lowercase()
        val filtered = if (normalizedSearch.isEmpty()) {
            articles
        } else {
            articles.filter { matchesSearch(it, normalizedSearch) }
        }
        return sortArticles(filtered, sortOption)
    }

    fun sortArticles(list: List<Article>, sortOption: SortOption): List<Article> {
        return when (sortOption) {
            SortOption.PUBLISH_DATE_DESC -> list.sortedWith(
                compareByDescending<Article> { it.publishedDateIso }
                    .thenByDescending { it.impactFactor }
                    .thenBy { it.title }
            )
            SortOption.IMPACT_FACTOR_DESC -> list.sortedWith(
                compareByDescending<Article> { it.impactFactor }
                    .thenByDescending { it.publishedDateIso }
                    .thenBy { it.title }
            )
            SortOption.H_INDEX_DESC -> list.sortedWith(
                compareByDescending<Article> { it.firstAuthorHIndex ?: -1 }
                    .thenByDescending { it.impactFactor }
                    .thenByDescending { it.publishedDateIso }
                    .thenBy { it.title }
            )
            SortOption.CITATIONS_DESC -> list.sortedWith(
                compareByDescending<Article> { it.citedByCount }
                    .thenByDescending { it.impactFactor }
                    .thenByDescending { it.publishedDateIso }
                    .thenBy { it.title }
            )
        }
    }

    private fun matchesSearch(article: Article, normalizedSearch: String): Boolean {
        if (normalizedSearch.isEmpty()) return true
        return article.title.lowercase().contains(normalizedSearch) ||
            article.description.lowercase().contains(normalizedSearch) ||
            article.firstAuthor.lowercase().contains(normalizedSearch) ||
            article.journalName.lowercase().contains(normalizedSearch) ||
            (article.publicationType?.lowercase()?.contains(normalizedSearch) == true) ||
            (article.tldr?.lowercase()?.contains(normalizedSearch) == true) ||
            article.keywords.any { it.lowercase().contains(normalizedSearch) }
    }

    /**
     * Returns the direct public researcher profile URL for [article]'s first author when known
     * (Semantic Scholar or ORCID), or falls back to a Semantic Scholar researcher search link.
     */
    fun resolveAuthorProfileUrl(article: Article): String {
        article.firstAuthorProfileUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        article.firstAuthorOrcidUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        val encoded = java.net.URLEncoder.encode(article.firstAuthor.trim(), "UTF-8")
        return "https://www.semanticscholar.org/search?q=$encoded"
    }

    private val ORCID_ID_REGEX = Regex("\\b(\\d{4}-\\d{4}-\\d{4}-\\d{3}[\\dX])\\b", RegexOption.IGNORE_CASE)
    private val S2_AUTHOR_ID_REGEX = Regex("semanticscholar\\.org/author/(?:[^/?#]+/)?(\\d+)", RegexOption.IGNORE_CASE)

    fun extractOrcidId(urlOrId: String?): String? {
        if (urlOrId.isNullOrBlank()) return null
        return ORCID_ID_REGEX.find(urlOrId.trim())?.groupValues?.get(1)?.uppercase()
    }

    fun extractSemanticScholarAuthorId(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return S2_AUTHOR_ID_REGEX.find(url.trim())?.groupValues?.get(1)
    }

    /**
     * Builds the instant baseline [AuthorProfile] for [article]'s first author using
     * already-available metadata plus direct profile links (Semantic Scholar, ORCID, PubMed,
     * Google Scholar) so the author bottom sheet renders immediately before network enrichment.
     */
    fun buildInitialAuthorProfile(article: Article): AuthorProfile {
        val name = article.firstAuthor.trim().ifBlank { "Research Consortium" }
        val encoded = java.net.URLEncoder.encode(name, "UTF-8")
        val orcidId = extractOrcidId(article.firstAuthorOrcidUrl)
            ?: extractOrcidId(article.firstAuthorProfileUrl)
        val orcidUrl = orcidId?.let { "https://orcid.org/$it" }
        val s2AuthorId = extractSemanticScholarAuthorId(article.firstAuthorProfileUrl)
        val semanticScholarUrl = if (s2AuthorId != null) {
            "https://www.semanticscholar.org/author/$s2AuthorId"
        } else {
            "https://www.semanticscholar.org/search?q=$encoded"
        }
        val pubMedUrl = "https://pubmed.ncbi.nlm.nih.gov/?term=$encoded%5BAuthor%5D"
        val googleScholarUrl = "https://scholar.google.com/scholar?q=author%3A%22$encoded%22"

        return AuthorProfile(
            name = name,
            countryCode = article.firstAuthorCountryCode,
            affiliation = article.firstAuthorAffiliation?.trim()?.takeIf { it.isNotEmpty() },
            hIndex = article.firstAuthorHIndex,
            semanticScholarUrl = semanticScholarUrl,
            orcidUrl = orcidUrl,
            pubMedUrl = pubMedUrl,
            googleScholarUrl = googleScholarUrl
        )
    }

    /**
     * Returns the index of the first previously shown article in [visibleArticles] when a
     * chronological boundary exists (at least one new item above and one previously shown
     * item below). Returns null for Impact Factor sort, active search, or when no boundary exists.
     */
    fun findPreviouslyShownDividerIndex(
        visibleArticles: List<Article>,
        previouslySeenIds: Set<String>,
        sortOption: SortOption,
        searchQuery: String = ""
    ): Int? {
        if (sortOption != SortOption.PUBLISH_DATE_DESC) return null
        if (searchQuery.isNotBlank() || previouslySeenIds.isEmpty()) return null
        val firstSeenIndex = visibleArticles.indexOfFirst { it.id in previouslySeenIds }
        return firstSeenIndex.takeIf { it > 0 }
    }

    /**
     * Orders articles for background abstract & author-metric enrichment:
     * 1. New (unseen) articles matching the active filters (in the active sort order)
     * 2. Remaining visible articles matching the active filters (in the active sort order)
     *
     * Always evaluates eligibility with [FeedConfig.onlyWithAbstract] disabled so articles
     * currently missing an abstract still get enriched and can appear once recovered.
     * Removed, saved, and filtered-out articles are excluded so enrichment budget goes to
     * what the user is actually viewing.
     */
    fun prioritizeForEnrichment(
        articles: List<Article>,
        config: FeedConfig,
        previouslySeenIds: Set<String>,
        searchQuery: String = "",
        today: LocalDate = LocalDate.now()
    ): List<Article> {
        val eligible = processFeed(
            articles = articles,
            config = config.copy(onlyWithAbstract = false),
            searchQuery = searchQuery,
            today = today
        )
        if (previouslySeenIds.isEmpty()) return eligible
        val (seen, unseen) = eligible.partition { it.id in previouslySeenIds }
        return unseen + seen
    }

    /**
     * Builds a clean plain-text share payload containing the article's title and URL.
     */
    fun buildArticleShareText(article: Article): String {
        val title = article.title.trim()
        val url = article.fullTextUrl.trim()
        return when {
            title.isNotEmpty() && url.isNotEmpty() -> "$title\n$url"
            title.isNotEmpty() -> title
            else -> url
        }
    }

    /**
     * Builds a clean plain-text summary of saved articles for sharing to any Android app.
     */
    fun buildSavedArticlesShareText(
        articles: List<Article>,
        today: LocalDate = LocalDate.now()
    ): String {
        if (articles.isEmpty()) return ""
        return buildString {
            appendLine("CONTAGIOUS — Saved Infectious Diseases Articles ($today)")
            appendLine()
            articles.forEachIndexed { index, article ->
                appendLine("${index + 1}. ${article.title}")
                val pubType = article.publicationType?.trim()?.takeIf { it.isNotEmpty() } ?: "ARTICLE"
                appendLine("   [$pubType] ${article.journalName} (IF ${String.format(java.util.Locale.US, "%.1f", article.impactFactor)}) · ${article.publishedDateIso} · ${article.firstAuthor}")
                val identifiers = listOfNotNull(
                    article.doi?.takeIf { it.isNotBlank() }?.let { "DOI: $it" },
                    article.pmid?.takeIf { it.isNotBlank() }?.let { "PMID: $it" }
                )
                if (identifiers.isNotEmpty()) {
                    appendLine("   ${identifiers.joinToString(" · ")}")
                }
                appendLine("   ${article.fullTextUrl}")
                if (index < articles.lastIndex) {
                    appendLine()
                }
            }
        }.trimEnd()
    }

    fun formatRelativeAge(publishedDateIso: String, today: LocalDate = LocalDate.now()): String {
        val date = runCatching { LocalDate.parse(publishedDateIso) }.getOrNull() ?: return publishedDateIso
        val days = ChronoUnit.DAYS.between(date, today)
        return when {
            days <= 0L -> "Today"
            days == 1L -> "Yesterday"
            days < 7L -> "${days}d ago"
            days < 30L -> "${days / 7}w ago"
            else -> publishedDateIso
        }
    }

    /**
     * Concise date label for card metadata rows so dates don't truncate beside IF / Open Access pills.
     */
    fun formatCompactDate(publishedDateIso: String, today: LocalDate = LocalDate.now()): String {
        val date = runCatching { LocalDate.parse(publishedDateIso) }.getOrNull() ?: return publishedDateIso
        val days = ChronoUnit.DAYS.between(date, today)
        return when {
            days <= 0L -> "Today"
            days == 1L -> "Yesterday"
            days < 14L -> "${days}d ago"
            date.year == today.year -> date.format(java.time.format.DateTimeFormatter.ofPattern("MMM d", java.util.Locale.US))
            else -> date.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.US))
        }
    }

    /**
     * Returns true for study-type badges that convey meaningful clinical/editorial signal,
     * hiding generic "ARTICLE" labels to reduce card badge fatigue.
     */
    fun isHighSignalPublicationType(pubType: String?): Boolean {
        val normalized = pubType?.trim()?.uppercase() ?: return false
        return normalized.isNotEmpty() && normalized != "ARTICLE"
    }

    private val ABSTRACT_SECTION_HEADINGS = listOf(
        "Materials and Methods",
        "Patients and Methods",
        "Main Outcomes and Measures",
        "Clinical Significance",
        "Trial Registration",
        "Study Design",
        "Background",
        "Introduction",
        "Objectives",
        "Objective",
        "Purpose",
        "Aims",
        "Aim",
        "Rationale",
        "Importance",
        "Context",
        "Methodology",
        "Methods",
        "Method",
        "Design",
        "Setting",
        "Participants",
        "Patients",
        "Interventions",
        "Intervention",
        "Results",
        "Result",
        "Findings",
        "Interpretation",
        "Discussion",
        "Conclusions",
        "Conclusion",
        "Significance",
        "Limitations",
        "Funding",
        "Summary",
        "Excerpt",
        "Comment on",
        "Keywords"
    )

    private val ABSTRACT_SECTION_REGEX: Regex = run {
        val joined = ABSTRACT_SECTION_HEADINGS.joinToString("|") { Regex.escape(it) }
        Regex(
            "(?:^|(?<=\\n)|(?<=\\.\\s))($joined)(?:\\s*[:.])?(?=\\s|$)",
            setOf(RegexOption.IGNORE_CASE)
        )
    }

    /**
     * Returns character ranges of biomedical abstract section titles (e.g. Background, Methods,
     * Results, Conclusions) so the UI can highlight them in bold.
     */
    fun findAbstractSectionRanges(text: String): List<IntRange> {
        if (text.isBlank()) return emptyList()
        return ABSTRACT_SECTION_REGEX.findAll(text).mapNotNull { match ->
            val matchedText = match.value
            val hasPunctuation = matchedText.endsWith(":") || matchedText.endsWith(".")
            val headingGroup = match.groups[1]?.value ?: return@mapNotNull null
            // If there's no colon/period, require the heading to start with an uppercase letter
            // so lowercase prose words like "results" mid-sentence aren't bolded.
            if (!hasPunctuation && headingGroup.firstOrNull()?.isUpperCase() != true) {
                return@mapNotNull null
            }
            match.range
        }.toList()
    }
}
