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

    override val fallbackCategoryId: String = "epidemiology"

    override val generalMedicineScopeQuery: String =
        "(infection OR infectious OR virus OR viral OR bacteria OR bacterial OR pathogen OR " +
            "vaccine OR antimicrobial OR antibiotic OR sepsis OR outbreak OR pandemic OR " +
            "tuberculosis OR malaria OR HIV OR influenza OR dengue OR fungal OR mpox)"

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
