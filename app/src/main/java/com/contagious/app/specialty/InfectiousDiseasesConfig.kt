package com.contagious.app.specialty

import com.contagious.app.R
import com.contagious.app.model.Article
import com.contagious.app.model.BUY_ME_A_TEA_URL
import com.contagious.app.model.DiseaseCategory
import com.contagious.app.model.ScientificJournal
import java.time.LocalDate

/**
 * Infectious Diseases domain configuration powering CONTAGIOUS.
 * All specialty-specific journals, topics, Europe PMC scope queries, RSS feeds,
 * branding copy, banner URLs, and offline sample articles live here.
 */
object InfectiousDiseasesConfig : SpecialtyConfig {

    override val id: String = "infectious_diseases"
    override val appName: String = "CONTAGIOUS"
    override val disciplineName: String = "Infectious Diseases"
    override val topicsSectionTitle: String = "Infectious Diseases Topics"
    override val shareSavedSubject: String = "CONTAGIOUS — Saved Articles"
    override val shareSavedHeaderPrefix: String = "CONTAGIOUS — Saved Infectious Diseases Articles"
    override val supportMessage: String =
        "CONTAGIOUS is 100% free with zero ads and zero locked features. " +
            "If it helps you keep up with infectious diseases science, you can optionally support development via PayPal.Me."
    override val supportButtonLabel: String = "Buy Me a Tea (paypal.me/IdanDrinksTea)"
    override val supportUrl: String = BUY_ME_A_TEA_URL
    override val preferencesStoreName: String = "contagious_prefs"
    override val politePoolMailto: String = "contagious.app@users.noreply.github.com"
    override val userAgent: String =
        "CONTAGIOUS-Android/1.1 (Infectious Diseases Research Feed; mailto:$politePoolMailto)"
    override val specialtyFilterChipLabel: String = "ID Specialty"
    override val generalMedicineScopeBadgeLabel: String = "ID-scoped"

    override val defaultBannerResId: Int = R.drawable.contagious_top_banner
    override val bannerContentDescription: String = "CONTAGIOUS — Infectious Diseases Research"
    override val countryBannerBaseUrls: List<String> = listOf(
        "https://idan-fun.github.io/CONTAGIOUS/assets/banners",
        "https://raw.githubusercontent.com/idan-fun/CONTAGIOUS/main/docs/assets/banners"
    )
    override val aiPicksUrl: String =
        "https://raw.githubusercontent.com/idan-fun/CONTAGIOUS/main/data/ai-picks/ai-picks-rolling-12m.json"

    override val fallbackCategoryId: String = "epidemiology"

    override val generalMedicineScopeQuery: String =
        "TITLE_ABS:(infection OR infectious OR virus OR viral OR bacteria OR bacterial OR pathogen OR " +
            "vaccine OR vaccination OR antimicrobial OR antibiotic OR sepsis OR bacteremia OR outbreak OR pandemic OR " +
            "tuberculosis OR malaria OR HIV OR influenza OR dengue OR fungal OR mpox OR pneumonia OR meningitis OR hepatitis OR measles OR RSV)"

    private val LAB_REAGENT_FALSE_POSITIVES_REGEX = Regex(
        "\\b(?:" +
            "adeno-associated\\s+vir(?:us|al)|" +
            "aav(?:-mediated|\\s+vector|\\s+delivery|\\s+gene)|" +
            "lentivir(?:al|us)\\s+(?:vector|vectors|transduction|delivery|mediated|shrna|crispr|library|particle|particles)|" +
            "retrovir(?:al|us)\\s+(?:vector|vectors|transduction|delivery)|" +
            "viral\\s+(?:vector|vectors|delivery|transduction|mediated)|" +
            "baculovirus|" +
            "antibiotic\\s+(?:selection|resistance\\s+(?:marker|cassette|gene))|" +
            "puromycin|hygromycin|blasticidin|kanamycin|geneticin|g418" +
            ")\\b",
        RegexOption.IGNORE_CASE
    )

    private val ID_RELEVANCE_SIGNAL_REGEX = Regex(
        "\\b(?:" +
            "infectio\\w*|virus\\w*|viral|bacteri\\w*|pathogen\\w*|vaccin\\w*|immuni[sz]ation\\w*|" +
            "antimicrobial\\w*|antibiotic\\w*|antiviral\\w*|antifungal\\w*|sepsis|septic\\w*|bacteremi\\w*|" +
            "outbreak\\w*|pandemic\\w*|epidemic\\w*|tuberculos\\w*|mycobacter\\w*|malaria\\w*|plasmodium|" +
            "hiv|aids|influenza|dengue|fungal|fungus|mycos\\w*|mpox|monkeypox|pneumoni\\w*|meningit\\w*|" +
            "endocardit\\w*|hepatit\\w*|measles|rsv|respiratory\\s+syncytial|sars-cov\\S*|covid\\S*|" +
            "ebola|marburg|chikungunya|zika|arbovir\\w*|norovir\\w*|enterovir\\w*|herpes\\w*|cytomegalovirus|cmv|" +
            "syphilis|treponema|gonorrh\\w*|chlamydia|hpv|papillomavirus|sti|stis|sexually\\s+transmitted|" +
            "staphylococc\\w*|streptococc\\w*|klebsiella|pseudomonas|clostridioides|c\\.\\s*difficile|" +
            "salmonella|shigella|acinetobacter|enterococc\\w*|legionella|bordetella|pertussis|" +
            "mrsa|esbl|carbapenem\\w*|beta-lactamase|vancomycin-resistant|stewardship|colistin|" +
            "candid\\w*|aspergill\\w*|cryptococc\\w*|mucormycos\\w*|histoplasm\\w*|coccidioid\\w*|" +
            "leishmani\\w*|chagas|trypanosom\\w*|schistosom\\w*|helminth\\w*|toxoplasm\\w*|cryptosporid\\w*|giardia|filarias\\w*|" +
            "rabies|cholera|typhoid|borrelia|lyme|rickettsia|orientia|zoonot\\w*|spillover|vector-borne|" +
            "nosocomial|hospital-acquired|phage\\s+therap\\w*|parasit\\w*" +
            ")\\b",
        RegexOption.IGNORE_CASE
    )

    override fun isScopedJournalArticleRelevant(
        title: String,
        abstractText: String,
        keywords: List<String>
    ): Boolean {
        val combined = buildString {
            append(title)
            if (abstractText.isNotBlank()) {
                append(' ')
                append(abstractText)
            }
            if (keywords.isNotEmpty()) {
                append(' ')
                append(keywords.joinToString(" "))
            }
        }
        val scrubbed = LAB_REAGENT_FALSE_POSITIVES_REGEX.replace(combined, " ")
        return ID_RELEVANCE_SIGNAL_REGEX.containsMatchIn(scrubbed)
    }

    override val categories: List<DiseaseCategory> = listOf(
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

    override val journals: List<ScientificJournal> = listOf(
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
        ),
        // --- Optional medical & life science journals (not in default preset; addable via Config finder) ---
        ScientificJournal(
            id = "bmj",
            name = "The BMJ",
            shortCode = "BMJ",
            mastheadSubtitle = "BMJ GROUP",
            publisher = "BMJ",
            issn = "0959-8138",
            eIssn = "1756-1833",
            impactFactor = 93.6,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF005EB8,
            accentColorHex = 0xFF60A5FA,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "nature",
            name = "Nature",
            shortCode = "Nature",
            mastheadSubtitle = "NATURE",
            publisher = "Springer Nature",
            issn = "0028-0836",
            eIssn = "1476-4687",
            impactFactor = 50.5,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF111827,
            accentColorHex = 0xFFEF4444,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "cell",
            name = "Cell",
            shortCode = "Cell",
            mastheadSubtitle = "CELL PRESS",
            publisher = "Cell Press",
            issn = "0092-8674",
            eIssn = "1097-4172",
            impactFactor = 45.5,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF0C4A6E,
            accentColorHex = 0xFF38BDF8,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "science",
            name = "Science",
            shortCode = "Science",
            mastheadSubtitle = "AAAS",
            publisher = "AAAS",
            issn = "0036-8075",
            eIssn = "1095-9203",
            impactFactor = 44.7,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF7F1D1D,
            accentColorHex = 0xFFFCA5A5,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "lancet_resp",
            name = "The Lancet Respiratory Medicine",
            shortCode = "LRM",
            mastheadSubtitle = "LANCET RESP",
            publisher = "Elsevier",
            issn = "2213-2600",
            eIssn = "2213-2619",
            impactFactor = 38.7,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF134E4A,
            accentColorHex = 0xFF5EEAD4,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "nat_biotech",
            name = "Nature Biotechnology",
            shortCode = "NatBio",
            mastheadSubtitle = "NATURE",
            publisher = "Springer Nature",
            issn = "1087-0156",
            eIssn = "1546-1696",
            impactFactor = 33.1,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF312E81,
            accentColorHex = 0xFFA5B4FC,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "nat_immunol",
            name = "Nature Immunology",
            shortCode = "NatImm",
            mastheadSubtitle = "NATURE",
            publisher = "Springer Nature",
            issn = "1529-2908",
            eIssn = "1529-2916",
            impactFactor = 27.7,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF4A1D96,
            accentColorHex = 0xFFC4B5FD,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "icm",
            name = "Intensive Care Medicine",
            shortCode = "ICM",
            mastheadSubtitle = "ESICM",
            publisher = "Springer Nature",
            issn = "0342-4642",
            eIssn = "1432-1238",
            impactFactor = 27.1,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF991B1B,
            accentColorHex = 0xFFFDBA74,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "j_hepatol",
            name = "Journal of Hepatology",
            shortCode = "JHep",
            mastheadSubtitle = "EASL",
            publisher = "Elsevier",
            issn = "0168-8278",
            eIssn = "1600-0641",
            impactFactor = 26.8,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF78350F,
            accentColorHex = 0xFFFCD34D,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "immunity",
            name = "Immunity",
            shortCode = "Immun",
            mastheadSubtitle = "CELL PRESS",
            publisher = "Cell Press",
            issn = "1074-7613",
            eIssn = "1097-4180",
            impactFactor = 25.5,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF1E3A8A,
            accentColorHex = 0xFF93C5FD,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "lancet_pub_health",
            name = "The Lancet Public Health",
            shortCode = "LPH",
            mastheadSubtitle = "LANCET PH",
            publisher = "Elsevier",
            issn = "2468-2667",
            eIssn = "2468-2667",
            impactFactor = 25.4,
            isGeneralMedicine = true,
            isOpenAccess = true,
            primaryColorHex = 0xFF166534,
            accentColorHex = 0xFF86EFAC,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "jama_pediatrics",
            name = "JAMA Pediatrics",
            shortCode = "JAMAPed",
            mastheadSubtitle = "JAMA NETWORK",
            publisher = "AMA",
            issn = "2168-6203",
            eIssn = "2168-6211",
            impactFactor = 24.7,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF1E293B,
            accentColorHex = 0xFFF472B6,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "gut",
            name = "Gut",
            shortCode = "GUT",
            mastheadSubtitle = "BMJ JOURNALS",
            publisher = "BMJ",
            issn = "0017-5749",
            eIssn = "1468-3288",
            impactFactor = 23.0,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF0F766E,
            accentColorHex = 0xFF99F6E4,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "jama_im",
            name = "JAMA Internal Medicine",
            shortCode = "JAMA IM",
            mastheadSubtitle = "JAMA NETWORK",
            publisher = "AMA",
            issn = "2168-6106",
            eIssn = "2168-6114",
            impactFactor = 22.5,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF1E3A5F,
            accentColorHex = 0xFFF87171,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "lancet_glob_health",
            name = "The Lancet Global Health",
            shortCode = "LGH",
            mastheadSubtitle = "LANCET GH",
            publisher = "Elsevier",
            issn = "2214-109X",
            eIssn = "2214-109X",
            impactFactor = 19.9,
            isGeneralMedicine = true,
            isOpenAccess = true,
            primaryColorHex = 0xFF065F46,
            accentColorHex = 0xFFA7F3D0,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "ann_intern_med",
            name = "Annals of Internal Medicine",
            shortCode = "AnnIM",
            mastheadSubtitle = "ACP",
            publisher = "ACP",
            issn = "0003-4819",
            eIssn = "1539-3704",
            impactFactor = 19.6,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF14532D,
            accentColorHex = 0xFF4ADE80,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "ajrccm",
            name = "American Journal of Respiratory and Critical Care Medicine",
            shortCode = "AJRCCM",
            mastheadSubtitle = "ATS",
            publisher = "ATS",
            issn = "1073-449X",
            eIssn = "1535-4970",
            impactFactor = 19.3,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF1D4ED8,
            accentColorHex = 0xFFBAE6FD,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "sci_transl_med",
            name = "Science Translational Medicine",
            shortCode = "SciTM",
            mastheadSubtitle = "AAAS",
            publisher = "AAAS",
            issn = "1946-6234",
            eIssn = "1946-6242",
            impactFactor = 15.8,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF0369A1,
            accentColorHex = 0xFF7DD3FC,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "nat_comm",
            name = "Nature Communications",
            shortCode = "NatCom",
            mastheadSubtitle = "NATURE OPEN",
            publisher = "Springer Nature",
            issn = "2041-1723",
            eIssn = "2041-1723",
            impactFactor = 14.7,
            isGeneralMedicine = true,
            isOpenAccess = true,
            primaryColorHex = 0xFF0F172A,
            accentColorHex = 0xFF34D399,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "j_infection",
            name = "Journal of Infection",
            shortCode = "JInf",
            mastheadSubtitle = "BIA / ELSEVIER",
            publisher = "Elsevier",
            issn = "0163-4453",
            eIssn = "1532-2742",
            impactFactor = 14.3,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF0E7490,
            accentColorHex = 0xFF67E8F9,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "microbiome",
            name = "Microbiome",
            shortCode = "Microb",
            mastheadSubtitle = "BMC OPEN",
            publisher = "Springer Nature",
            issn = "2049-2618",
            eIssn = "2049-2618",
            impactFactor = 13.8,
            isGeneralMedicine = true,
            isOpenAccess = true,
            primaryColorHex = 0xFF065F46,
            accentColorHex = 0xFF34D399,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "jci",
            name = "Journal of Clinical Investigation",
            shortCode = "JCI",
            mastheadSubtitle = "ASCI",
            publisher = "ASCI",
            issn = "0021-9738",
            eIssn = "1558-8238",
            impactFactor = 13.3,
            isGeneralMedicine = true,
            isOpenAccess = true,
            primaryColorHex = 0xFF1E40AF,
            accentColorHex = 0xFFFDE047,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "jem",
            name = "Journal of Experimental Medicine",
            shortCode = "JEM",
            mastheadSubtitle = "ROCKEFELLER",
            publisher = "Rockefeller Univ. Press",
            issn = "0022-1007",
            eIssn = "1540-9538",
            impactFactor = 12.6,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF3B0764,
            accentColorHex = 0xFFD8B4FE,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "sci_adv",
            name = "Science Advances",
            shortCode = "SciAdv",
            mastheadSubtitle = "AAAS OPEN",
            publisher = "AAAS",
            issn = "2375-2548",
            eIssn = "2375-2548",
            impactFactor = 11.7,
            isGeneralMedicine = true,
            isOpenAccess = true,
            primaryColorHex = 0xFF881337,
            accentColorHex = 0xFFFDA4AF,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "jama_netw_open",
            name = "JAMA Network Open",
            shortCode = "JNO",
            mastheadSubtitle = "JAMA OPEN",
            publisher = "AMA",
            issn = "2574-3805",
            eIssn = "2574-3805",
            impactFactor = 10.5,
            isGeneralMedicine = true,
            isOpenAccess = true,
            primaryColorHex = 0xFF0C4A6E,
            accentColorHex = 0xFF7DD3FC,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "plos_med",
            name = "PLOS Medicine",
            shortCode = "PLOSMed",
            mastheadSubtitle = "PLOS OPEN",
            publisher = "PLOS",
            issn = "1549-1277",
            eIssn = "1549-1676",
            impactFactor = 10.5,
            isGeneralMedicine = true,
            isOpenAccess = true,
            primaryColorHex = 0xFF4C1D95,
            accentColorHex = 0xFFC4B5FD,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "pnas",
            name = "PNAS",
            shortCode = "PNAS",
            mastheadSubtitle = "NATL ACAD SCI",
            publisher = "NAS",
            issn = "0027-8424",
            eIssn = "1091-6490",
            impactFactor = 9.4,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF1E3A8A,
            accentColorHex = 0xFF60A5FA,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "j_travel_med",
            name = "Journal of Travel Medicine",
            shortCode = "JTM",
            mastheadSubtitle = "ISTM / OUP",
            publisher = "Oxford Univ. Press",
            issn = "1195-1982",
            eIssn = "1708-8305",
            impactFactor = 9.1,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF075985,
            accentColorHex = 0xFF38BDF8,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "npj_vaccines",
            name = "npj Vaccines",
            shortCode = "npjVac",
            mastheadSubtitle = "NATURE OPEN",
            publisher = "Springer Nature",
            issn = "2059-0105",
            eIssn = "2059-0105",
            impactFactor = 6.9,
            isGeneralMedicine = false,
            isOpenAccess = true,
            primaryColorHex = 0xFF047857,
            accentColorHex = 0xFF6EE7B7,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "elife",
            name = "eLife",
            shortCode = "eLife",
            mastheadSubtitle = "ELIFE OPEN",
            publisher = "eLife Sciences",
            issn = "2050-084X",
            eIssn = "2050-084X",
            impactFactor = 6.4,
            isGeneralMedicine = true,
            isOpenAccess = true,
            primaryColorHex = 0xFF0369A1,
            accentColorHex = 0xFF38BDF8,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "pediatrics",
            name = "Pediatrics",
            shortCode = "Peds",
            mastheadSubtitle = "AAP",
            publisher = "AAP",
            issn = "0031-4005",
            eIssn = "1098-4275",
            impactFactor = 6.2,
            isGeneralMedicine = true,
            isOpenAccess = false,
            primaryColorHex = 0xFF1D4ED8,
            accentColorHex = 0xFF93C5FD,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "vaccine",
            name = "Vaccine",
            shortCode = "Vaccine",
            mastheadSubtitle = "ELSEVIER",
            publisher = "Elsevier",
            issn = "0264-410X",
            eIssn = "1873-2518",
            impactFactor = 4.5,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF115E59,
            accentColorHex = 0xFF5EEAD4,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "j_virol",
            name = "Journal of Virology",
            shortCode = "JVI",
            mastheadSubtitle = "ASM JOURNALS",
            publisher = "ASM",
            issn = "0022-538X",
            eIssn = "1098-5514",
            impactFactor = 4.0,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF6D28D9,
            accentColorHex = 0xFFC4B5FD,
            isDefaultPreset = false
        ),
        ScientificJournal(
            id = "pidj",
            name = "The Pediatric Infectious Disease Journal",
            shortCode = "PIDJ",
            mastheadSubtitle = "ESPID / LWW",
            publisher = "Wolters Kluwer",
            issn = "0891-3668",
            eIssn = "1532-0987",
            impactFactor = 2.9,
            isGeneralMedicine = false,
            isOpenAccess = false,
            primaryColorHex = 0xFF9D174D,
            accentColorHex = 0xFFF9A8D4,
            isDefaultPreset = false
        )
    )

    override val journalRssFeeds: Map<String, List<String>> = mapOf(
        "lancet" to listOf(
            "https://www.thelancet.com/rssfeed/lancet_online.xml",
            "https://www.thelancet.com/rssfeed/lancet_current.xml"
        ),
        "lancet_id" to listOf(
            "https://www.thelancet.com/rssfeed/laninf_online.xml",
            "https://www.thelancet.com/rssfeed/laninf_current.xml"
        ),
        "lancet_microbe" to listOf(
            "https://www.thelancet.com/rssfeed/lanmic_online.xml",
            "https://www.thelancet.com/rssfeed/lanmic_current.xml"
        ),
        "cell_host_microbe" to listOf(
            "https://www.cell.com/cell-host-microbe/inpress.rss",
            "https://www.cell.com/cell-host-microbe/current.rss"
        ),
        "cmi" to listOf(
            "https://www.clinicalmicrobiologyandinfection.com/inpress.rss",
            "https://www.clinicalmicrobiologyandinfection.com/current.rss"
        ),
        "ijid" to listOf(
            "https://www.ijidonline.com/inpress.rss",
            "https://www.ijidonline.com/current.rss"
        ),
        "jama" to listOf(
            "https://jamanetwork.com/rss/site_3/onlineFirst_67.xml",
            "https://jamanetwork.com/rss/site_3/67.xml"
        ),
        "cid" to listOf(
            "https://academic.oup.com/rss/site_5269/advanceAccess_3135.xml",
            "https://academic.oup.com/rss/site_5269/3135.xml"
        ),
        "jid" to listOf(
            "https://academic.oup.com/rss/site_5309/advanceAccess_3175.xml",
            "https://academic.oup.com/rss/site_5309/3175.xml"
        ),
        "plos_pathogens" to listOf(
            "https://journals.plos.org/plospathogens/feed/atom"
        ),
        "plos_ntd" to listOf(
            "https://journals.plos.org/plosntds/feed/atom"
        )
    )

    override fun buildOfflineSampleArticles(today: LocalDate): List<Article> = listOf(
        Article(
            id = "sample-lancet-id-1",
            title = "Global Genomic Surveillance of Carbapenem-Resistant Klebsiella pneumoniae Lineages Across 42 Referral Hospitals",
            description = "Prospective multicenter genomic sequencing reveals rapid clonal spread of high-risk hypervirulent carbapenemase-producing K. pneumoniae clusters and evaluates rapid molecular screening protocols to curtail nosocomial transmission.",
            fullTextUrl = "https://www.thelancet.com/journals/laninf/home",
            firstAuthor = "Elena Vance-Morales",
            journalId = "lancet_id",
            journalName = "The Lancet Infectious Diseases",
            impactFactor = 36.4,
            publishedDateIso = today.minusDays(1).toString(),
            categoryIds = listOf("amr", "bacterial", "epidemiology"),
            isOpenAccess = false,
            publicationType = "OBS STUDY"
        ),
        Article(
            id = "sample-nejm-2",
            title = "Phase 3 Randomized Trial of a Next-Generation Quadrivalent mRNA Influenza Vaccine in Older Adults",
            description = "In a double-blind trial involving 24,500 adults aged 65 years and older, an updated mRNA influenza candidate demonstrated superior hemagglutination-inhibition titers and reduced laboratory-confirmed hospitalization.",
            fullTextUrl = "https://www.nejm.org/infectious-disease",
            firstAuthor = "Marcus H. Lindholm",
            journalId = "nejm",
            journalName = "New England Journal of Medicine",
            impactFactor = 96.2,
            publishedDateIso = today.minusDays(2).toString(),
            categoryIds = listOf("vaccines", "virology", "diagnostics"),
            isOpenAccess = false,
            publicationType = "RCT"
        ),
        Article(
            id = "sample-eid-3",
            title = "Echinocandin-Resistant and Panresistant Candida auris Outbreak Investigations and Environmental Persistence",
            description = "Whole-genome epidemiology of clinical and environmental swabs from acute-care facilities characterizes FKS1 resistance mutations and validates sporicidal surface disinfection cycles.",
            fullTextUrl = "https://wwwnc.cdc.gov/eid/",
            firstAuthor = "Anna D. Baker",
            journalId = "eid",
            journalName = "Emerging Infectious Diseases",
            impactFactor = 7.2,
            publishedDateIso = today.minusDays(3).toString(),
            categoryIds = listOf("mycology", "amr", "epidemiology"),
            isOpenAccess = true,
            publicationType = "ARTICLE"
        ),
        Article(
            id = "sample-cid-4",
            title = "Short-Course Oral Bedaquiline-Pretomanid Regimens for Drug-Resistant Pulmonary Tuberculosis",
            description = "Longitudinal 12-month follow-up demonstrates sustained sputum culture conversion with markedly reduced peripheral neuropathy compared with standard-of-care regimens.",
            fullTextUrl = "https://academic.oup.com/cid",
            firstAuthor = "Priya N. Subramanian",
            journalId = "cid",
            journalName = "Clinical Infectious Diseases",
            impactFactor = 8.2,
            publishedDateIso = today.minusDays(5).toString(),
            categoryIds = listOf("tb", "amr", "diagnostics"),
            isOpenAccess = false,
            publicationType = "OBS STUDY"
        ),
        Article(
            id = "sample-lancet-5",
            title = "Twice-Yearly Lenacapavir Pre-Exposure Prophylaxis for HIV Prevention in High-Incidence Cohorts",
            description = "Extended cohort safety and efficacy analysis confirms high adherence and durable viral protection across diverse urban and rural clinics.",
            fullTextUrl = "https://www.thelancet.com/",
            firstAuthor = "Thandiwe M. Dlamini",
            journalId = "lancet",
            journalName = "The Lancet",
            impactFactor = 98.4,
            publishedDateIso = today.minusDays(6).toString(),
            categoryIds = listOf("hiv_sti", "diagnostics"),
            isOpenAccess = false,
            publicationType = "TRIAL"
        ),
        Article(
            id = "sample-nat-micro-6",
            title = "Bacteriophage-Antibiotic Synergy Resensitizes Multidrug-Resistant Pseudomonas aeruginosa Biofilms",
            description = "Mechanistic cryo-EM and murine lung infection models demonstrate how efflux-pump-targeting lytic phages restore beta-lactam susceptibility in chronic airway biofilms.",
            fullTextUrl = "https://www.nature.com/nmicrobiol/",
            firstAuthor = "Kenji Takahashi",
            journalId = "nat_micro",
            journalName = "Nature Microbiology",
            impactFactor = 20.5,
            publishedDateIso = today.minusDays(8).toString(),
            categoryIds = listOf("amr", "bacterial", "diagnostics"),
            isOpenAccess = false,
            publicationType = "ARTICLE"
        )
    )
}
