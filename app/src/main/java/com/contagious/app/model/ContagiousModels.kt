package com.contagious.app.model

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit

const val BUY_ME_A_TEA_URL = "https://paypal.me/IdanDrinksTea"

enum class SortOption(val label: String) {
    PUBLISH_DATE_DESC("Publish Date ↓"),
    IMPACT_FACTOR_DESC("Impact Factor ↓")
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
    val isOpenAccess: Boolean = false
) {
    fun publishedLocalDate(): LocalDate? = runCatching { LocalDate.parse(publishedDateIso) }.getOrNull()
}

data class FeedConfig(
    val selectedCategoryIds: Set<String> = ContagiousCatalog.defaultCategoryIds,
    val selectedJournalIds: Set<String> = ContagiousCatalog.defaultJournalIds,
    val maxDaysToKeep: Int = DEFAULT_MAX_DAYS,
    val sortOption: SortOption = SortOption.PUBLISH_DATE_DESC,
    val removedArticleIds: Set<String> = emptySet()
) {
    companion object {
        const val DEFAULT_MAX_DAYS = 30
        const val MIN_DAYS = 1
        const val MAX_DAYS = 365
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
        today: LocalDate = LocalDate.now()
    ): List<Article> {
        val maxDays = config.maxDaysToKeep.coerceIn(FeedConfig.MIN_DAYS, FeedConfig.MAX_DAYS)
        val oldestAllowedDate = today.minusDays(maxDays.toLong())
        val normalizedSearch = searchQuery.trim().lowercase()

        val filtered = articles.asSequence()
            .filter { it.id !in config.removedArticleIds }
            .filter { config.selectedJournalIds.isEmpty() || it.journalId in config.selectedJournalIds }
            .filter { article ->
                config.selectedCategoryIds.isEmpty() ||
                    article.categoryIds.any { it in config.selectedCategoryIds }
            }
            .filter { article ->
                val date = article.publishedLocalDate() ?: return@filter true
                !date.isBefore(oldestAllowedDate)
            }
            .filter { article ->
                if (normalizedSearch.isEmpty()) true
                else {
                    article.title.lowercase().contains(normalizedSearch) ||
                        article.description.lowercase().contains(normalizedSearch) ||
                        article.firstAuthor.lowercase().contains(normalizedSearch) ||
                        article.journalName.lowercase().contains(normalizedSearch)
                }
            }
            .distinctBy { it.id }
            .toList()

        return when (config.sortOption) {
            SortOption.PUBLISH_DATE_DESC -> filtered.sortedWith(
                compareByDescending<Article> { it.publishedDateIso }
                    .thenByDescending { it.impactFactor }
                    .thenBy { it.title }
            )
            SortOption.IMPACT_FACTOR_DESC -> filtered.sortedWith(
                compareByDescending<Article> { it.impactFactor }
                    .thenByDescending { it.publishedDateIso }
                    .thenBy { it.title }
            )
        }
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
}
