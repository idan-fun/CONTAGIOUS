package com.contagious.app.ui.components

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import java.util.Locale

data class FlagPalette(
    val colors: List<Color>,
    val verticalStripes: Boolean = false
) {
    /** Builds a crisp hard-stop flag band brush matching the flag's stripe orientation. */
    fun toBrush(): Brush {
        if (colors.size <= 1) {
            val c = colors.firstOrNull() ?: Color(0xFF38BDF8)
            return Brush.verticalGradient(listOf(c, c))
        }
        val n = colors.size
        val stops = mutableListOf<Pair<Float, Color>>()
        colors.forEachIndexed { idx, color ->
            val start = idx.toFloat() / n
            val end = (idx + 1).toFloat() / n
            stops.add(start to color)
            stops.add(end to color)
        }
        return if (verticalStripes) {
            Brush.horizontalGradient(colorStops = stops.toTypedArray())
        } else {
            Brush.verticalGradient(colorStops = stops.toTypedArray())
        }
    }
}

object CountryFlagColors {

    private val palettes: Map<String, FlagPalette> = mapOf(
        // Middle East & Africa
        "IL" to FlagPalette(listOf(Color(0xFF0038B8), Color(0xFFFFFFFF), Color(0xFF0038B8))),
        "ZA" to FlagPalette(listOf(Color(0xFFE03C31), Color(0xFF007749), Color(0xFF001489))),
        "EG" to FlagPalette(listOf(Color(0xFFCE1126), Color(0xFFFFFFFF), Color(0xFF1A1A1A))),
        "SA" to FlagPalette(listOf(Color(0xFF006C35), Color(0xFFFFFFFF), Color(0xFF006C35))),
        "AE" to FlagPalette(listOf(Color(0xFF00732F), Color(0xFFFFFFFF), Color(0xFF1A1A1A))),
        "NG" to FlagPalette(listOf(Color(0xFF008751), Color(0xFFFFFFFF), Color(0xFF008751)), verticalStripes = true),
        "KE" to FlagPalette(listOf(Color(0xFF1A1A1A), Color(0xFFBB0000), Color(0xFF006600))),
        "ET" to FlagPalette(listOf(Color(0xFF078930), Color(0xFFFCDD09), Color(0xFFDA121A))),
        "GH" to FlagPalette(listOf(Color(0xFFCE1126), Color(0xFFFCD116), Color(0xFF006B3F))),
        "MA" to FlagPalette(listOf(Color(0xFFC1272D), Color(0xFF006233), Color(0xFFC1272D))),
        "TR" to FlagPalette(listOf(Color(0xFFE30A17), Color(0xFFFFFFFF), Color(0xFFE30A17))),
        "IR" to FlagPalette(listOf(Color(0xFF239F40), Color(0xFFFFFFFF), Color(0xFFDA0000))),
        "CD" to FlagPalette(listOf(Color(0xFF007FFF), Color(0xFFF7D618), Color(0xFFCE1021))),
        "UG" to FlagPalette(listOf(Color(0xFF1A1A1A), Color(0xFFFCDC04), Color(0xFFD90000))),
        "KZ" to FlagPalette(listOf(Color(0xFF00AFCA), Color(0xFFFEC50C), Color(0xFF00AFCA))),
        "MG" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFFFC3D32), Color(0xFF007E3A))),
        "TN" to FlagPalette(listOf(Color(0xFFE70013), Color(0xFFFFFFFF), Color(0xFFE70013))),
        "LB" to FlagPalette(listOf(Color(0xFFED1C24), Color(0xFFFFFFFF), Color(0xFF00A651))),
        "PS" to FlagPalette(listOf(Color(0xFF1A1A1A), Color(0xFFFFFFFF), Color(0xFF007A3D))),

        "TZ" to FlagPalette(listOf(Color(0xFF1EB53A), Color(0xFFFCD116), Color(0xFF00A3DD))),
        "OM" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFFDB161B), Color(0xFF008000))),
        "CG" to FlagPalette(listOf(Color(0xFF009543), Color(0xFFFBDE4A), Color(0xFFDC241F))),
        "RW" to FlagPalette(listOf(Color(0xFF00A1DE), Color(0xFFFAD201), Color(0xFF20603D))),
        "BF" to FlagPalette(listOf(Color(0xFFEF2B2D), Color(0xFF009E49))),
        // Americas
        "US" to FlagPalette(listOf(Color(0xFF3C3B6E), Color(0xFFFFFFFF), Color(0xFFB22234))),
        "CA" to FlagPalette(listOf(Color(0xFFFF0000), Color(0xFFFFFFFF), Color(0xFFFF0000)), verticalStripes = true),
        "MX" to FlagPalette(listOf(Color(0xFF006847), Color(0xFFFFFFFF), Color(0xFFCE1126)), verticalStripes = true),
        "BR" to FlagPalette(listOf(Color(0xFF009C3B), Color(0xFFFFDF00), Color(0xFF002776))),
        "AR" to FlagPalette(listOf(Color(0xFF74ACDF), Color(0xFFFFFFFF), Color(0xFF74ACDF))),
        "CL" to FlagPalette(listOf(Color(0xFF0039A6), Color(0xFFFFFFFF), Color(0xFFD52B1E))),
        "CO" to FlagPalette(listOf(Color(0xFFFCD116), Color(0xFF003893), Color(0xFFCE1126))),
        "PE" to FlagPalette(listOf(Color(0xFFD91023), Color(0xFFFFFFFF), Color(0xFFD91023)), verticalStripes = true),
        "EC" to FlagPalette(listOf(Color(0xFFFFDD00), Color(0xFF034EA2), Color(0xFFED1C24))),

        // Europe
        "GB" to FlagPalette(listOf(Color(0xFF012169), Color(0xFFFFFFFF), Color(0xFFC8102E))),
        "GB-SCT" to FlagPalette(listOf(Color(0xFF005EB8), Color(0xFFFFFFFF), Color(0xFF005EB8))),
        "GB-WLS" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFFD30731), Color(0xFF00AB39))),
        "GB-NIR" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFFC8102E), Color(0xFFFFFFFF))),
        "DE" to FlagPalette(listOf(Color(0xFF1A1A1A), Color(0xFFDD0000), Color(0xFFFFCE00))),
        "FR" to FlagPalette(listOf(Color(0xFF002395), Color(0xFFFFFFFF), Color(0xFFED2939)), verticalStripes = true),
        "IT" to FlagPalette(listOf(Color(0xFF009246), Color(0xFFFFFFFF), Color(0xFFCE2B37)), verticalStripes = true),
        "ES" to FlagPalette(listOf(Color(0xFFAA151B), Color(0xFFF1BF00), Color(0xFFAA151B))),
        "NL" to FlagPalette(listOf(Color(0xFFAE1C28), Color(0xFFFFFFFF), Color(0xFF21468B))),
        "BE" to FlagPalette(listOf(Color(0xFF1A1A1A), Color(0xFFFDDA24), Color(0xFFEF3340)), verticalStripes = true),
        "CH" to FlagPalette(listOf(Color(0xFFD52B1E), Color(0xFFFFFFFF), Color(0xFFD52B1E))),
        "SE" to FlagPalette(listOf(Color(0xFF006AA7), Color(0xFFFECC00), Color(0xFF006AA7))),
        "NO" to FlagPalette(listOf(Color(0xFFBA0C2F), Color(0xFF00205B), Color(0xFFBA0C2F))),
        "DK" to FlagPalette(listOf(Color(0xFFC60C30), Color(0xFFFFFFFF), Color(0xFFC60C30))),
        "FI" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFF003580), Color(0xFFFFFFFF))),
        "AT" to FlagPalette(listOf(Color(0xFFED2939), Color(0xFFFFFFFF), Color(0xFFED2939))),
        "PL" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFFDC143C))),
        "IE" to FlagPalette(listOf(Color(0xFF169B62), Color(0xFFFFFFFF), Color(0xFFFF883E)), verticalStripes = true),
        "PT" to FlagPalette(listOf(Color(0xFF006600), Color(0xFFFF0000)), verticalStripes = true),
        "GR" to FlagPalette(listOf(Color(0xFF0D5EAF), Color(0xFFFFFFFF), Color(0xFF0D5EAF))),
        "CZ" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFF11457E), Color(0xFFD7141A))),
        "HU" to FlagPalette(listOf(Color(0xFFCD2A3E), Color(0xFFFFFFFF), Color(0xFF436F4D))),
        "RO" to FlagPalette(listOf(Color(0xFF002B7F), Color(0xFFFCD116), Color(0xFFCE1126)), verticalStripes = true),
        "UA" to FlagPalette(listOf(Color(0xFF0057B7), Color(0xFFFFD700))),
        "RU" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFF0039A6), Color(0xFFD52B1E))),
        "SK" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFF0B4EA2), Color(0xFFEE1C25))),
        "SI" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFF005DA4), Color(0xFFED1C24))),
        "HR" to FlagPalette(listOf(Color(0xFFFF0000), Color(0xFFFFFFFF), Color(0xFF171796))),
        
        // Asia-Pacific
        "CN" to FlagPalette(listOf(Color(0xFFDE2910), Color(0xFFFFDE00), Color(0xFFDE2910))),
        "JP" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFFBC002D), Color(0xFFFFFFFF))),
        "KR" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFFCD2E3A), Color(0xFF0047A0))),
        "IN" to FlagPalette(listOf(Color(0xFFFF9933), Color(0xFFFFFFFF), Color(0xFF138808))),
        "AU" to FlagPalette(listOf(Color(0xFF00008B), Color(0xFFFFFFFF), Color(0xFFFF0000))),
        "NZ" to FlagPalette(listOf(Color(0xFF00247D), Color(0xFFFFFFFF), Color(0xFFCC142B))),
        "SG" to FlagPalette(listOf(Color(0xFFEF3340), Color(0xFFFFFFFF))),
        "TW" to FlagPalette(listOf(Color(0xFF000095), Color(0xFFFE0000), Color(0xFFFE0000))),
        "HK" to FlagPalette(listOf(Color(0xFFDE2910), Color(0xFFFFFFFF), Color(0xFFDE2910))),
        "TH" to FlagPalette(listOf(Color(0xFFA51931), Color(0xFF2D2A4A), Color(0xFFA51931))),
        "VN" to FlagPalette(listOf(Color(0xFFDA251D), Color(0xFFFFFF00), Color(0xFFDA251D))),
        "ID" to FlagPalette(listOf(Color(0xFFFF0000), Color(0xFFFFFFFF))),
        "MY" to FlagPalette(listOf(Color(0xFF010066), Color(0xFFCC0001), Color(0xFFFFFFFF))),
        "PH" to FlagPalette(listOf(Color(0xFF0038A8), Color(0xFFFCD116), Color(0xFFCE1126))),
        "PK" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFF01411C), Color(0xFF01411C)), verticalStripes = true),
        "BD" to FlagPalette(listOf(Color(0xFF006A4E), Color(0xFFF42A41), Color(0xFF006A4E)))
    )

    private val countryMatchers: List<Pair<Regex, String>> = listOf(
        Regex("\\bisrael\\b") to "IL",
        Regex("\\b(united states|u\\.s\\.a\\.?|u\\.s\\.|usa)\\b") to "US",
        Regex("\\b(scotland|edinburgh|glasgow|aberdeen|dundee|st\\.? andrews|inverness|pitlochry|highlands)\\b") to "GB-SCT",
        Regex("\\b((?<!new south )wales|cymru|cardiff|swansea|bangor|aberystwyth|newport|snowdonia|eryri|conwy)\\b") to "GB-WLS",
        Regex("\\b(northern ireland|belfast|derry|londonderry|coleraine|ulster|antrim|giant's causeway)\\b") to "GB-NIR",
        Regex("\\b(united kingdom|u\\.k\\.|england|scotland|(?<!new south )wales|northern ireland|london|oxford|cambridge|uk|birmingham|edinburgh|manchester|liverpool|bristol|glasgow)\\b") to "GB",
        Regex("\\b(germany|deutschland|berlin|munich|heidelberg)\\b") to "DE",
        Regex("\\b(france|paris|lyon|marseille)\\b") to "FR",
        Regex("\\b(italy|italia|rome|milan|bologna)\\b") to "IT",
        Regex("\\b(spain|españa|madrid|barcelona)\\b") to "ES",
        Regex("\\b(netherlands|holland|amsterdam|rotterdam|utrecht|leiden)\\b") to "NL",
        Regex("\\b(switzerland|schweiz|suisse|zurich|geneva|basel|lausanne|bern)\\b") to "CH",
        Regex("\\b(sweden|sverige|stockholm|uppsala|gothenburg)\\b") to "SE",
        Regex("\\b(norway|oslo|bergen)\\b") to "NO",
        Regex("\\b(denmark|copenhagen|aarhus)\\b") to "DK",
        Regex("\\b(finland|helsinki)\\b") to "FI",
        Regex("\\b(belgium|brussels|antwerp|leuven|ghent)\\b") to "BE",
        Regex("\\b(austria|vienna|graz|innsbruck)\\b") to "AT",
        Regex("\\b(poland|warsaw|krakow)\\b") to "PL",
        Regex("\\b(ireland|dublin)\\b") to "IE",
        Regex("\\b(portugal|lisbon|porto)\\b") to "PT",
        Regex("\\b(greece|athens|thessaloniki)\\b") to "GR",
        Regex("\\b(czech republic|czechia|prague)\\b") to "CZ",
        Regex("\\b(hungary|budapest)\\b") to "HU",
        Regex("\\b(romania|bucharest)\\b") to "RO",
        Regex("\\b(ukraine|kyiv)\\b") to "UA",
        Regex("\\b(russia|russian federation|moscow)\\b") to "RU",
        Regex("\\b(canada|toronto|montreal|vancouver|ottawa|quebec|ontario)\\b") to "CA",
        Regex("\\b(australia|new south wales|unsw|nsw|sydney|melbourne|brisbane|perth|adelaide)\\b") to "AU",
        Regex("\\b(new zealand|auckland|wellington|otago)\\b") to "NZ",
        Regex("\\b(china|p\\.?r\\.? china|beijing|shanghai|guangzhou|wuhan|shenzhen)\\b") to "CN",
        Regex("\\b(hong kong)\\b") to "HK",
        Regex("\\b(taiwan|taipei)\\b") to "TW",
        Regex("\\b(japan|tokyo|osaka|kyoto|nagasaki)\\b") to "JP",
        Regex("\\b(south korea|republic of korea|korea|seoul)\\b") to "KR",
        Regex("\\b(singapore)\\b") to "SG",
        Regex("\\b(india|new delhi|mumbai|bengaluru|bangalore|chennai|vellore)\\b") to "IN",
        Regex("\\b(brazil|brasil|são paulo|sao paulo|rio de janeiro)\\b") to "BR",
        Regex("\\b(mexico|méxico)\\b") to "MX",
        Regex("\\b(argentina|buenos aires)\\b") to "AR",
        Regex("\\b(chile|santiago)\\b") to "CL",
        Regex("\\b(colombia|bogota|bogotá|medellin)\\b") to "CO",
        Regex("\\b(peru|perú|lima)\\b") to "PE",
        Regex("\\b(south africa|cape town|johannesburg|pretoria|durban)\\b") to "ZA",
        Regex("\\b(nigeria|lagos|ibadan|abuja)\\b") to "NG",
        Regex("\\b(kenya|nairobi|kilifi)\\b") to "KE",
        Regex("\\b(ethiopia|addis ababa)\\b") to "ET",
        Regex("\\b(ghana|accra)\\b") to "GH",
        Regex("\\b(egypt|cairo)\\b") to "EG",
        Regex("\\b(morocco|rabat|casablanca)\\b") to "MA",
        Regex("\\b(saudi arabia|riyadh|jeddah)\\b") to "SA",
        Regex("\\b(united arab emirates|dubai|abu dhabi)\\b") to "AE",
        Regex("\\b(turkey|türkiye|istanbul|ankara)\\b") to "TR",
        Regex("\\b(iran|tehran)\\b") to "IR",
        Regex("\\b(thailand|bangkok)\\b") to "TH",
        Regex("\\b(vietnam|viet nam|hanoi|ho chi minh)\\b") to "VN",
        Regex("\\b(indonesia|jakarta)\\b") to "ID",
        Regex("\\b(malaysia|kuala lumpur)\\b") to "MY",
        Regex("\\b(philippines|manila)\\b") to "PH",
        Regex("\\b(pakistan|karachi|islamabad|lahore)\\b") to "PK",
        Regex("\\b(bangladesh|dhaka)\\b") to "BD",
              Regex("\\b(democratic republic of the congo|dr congo|drc|kinshasa|lubumbashi)\\b") to "CD",
              Regex("\\b(uganda|kampala|entebbe|makerere)\\b") to "UG",
              Regex("\\b(kazakhstan|almaty|astana|nur-sultan)\\b") to "KZ",
              Regex("\\b(madagascar|antananarivo)\\b") to "MG",
              Regex("\\b(tunisia|tunis|sfax)\\b") to "TN",
              Regex("\\b(lebanon|beirut)\\b") to "LB",
        Regex("\\b(tanzania|dar es salaam|zanzibar|arusha|mwanza|kilimanjaro)\\b") to "TZ",
        Regex("\\b(oman|muscat)\\b") to "OM",
        Regex("\\b(republic of the congo|congo-brazzaville|brazzaville)\\b") to "CG",
        Regex("\\b(rwanda|kigali)\\b") to "RW",
        Regex("\\b(burkina faso|ouagadougou|bobo-dioulasso)\\b") to "BF",
        Regex("\\b(ecuador|quito|guayaquil|galapagos|galápagos)\\b") to "EC",
        Regex("\\b(slovakia|slovak republic|bratislava|kosice|košice)\\b") to "SK",
        Regex("\\b(slovenia|ljubljana|maribor)\\b") to "SI",
                Regex("\\b(croatia|hrvatska|zagreb|split|rijeka|dubrovnik)\\b") to "HR",
        Regex("\\b(palestine|palestinian|gaza|west bank|ramallah|nablus|bethlehem|hebron|birzeit)\\b") to "PS",

                Regex(",\\s*(ca|ny|ma|tx|md|pa|il|wa|nc|ga|fl|mi|oh|mn|co|ct|va|nj|tn|mo|az|or|ut|wi|in|la|al|ky|sc|ok|ia|ks|ar|nm|ne|wv|id|hi|nh|me|ri|mt|de|sd|nd|ak|vt|wy|dc)\\b") to "US",
        Regex("\\b(california|massachusetts|new york|texas|maryland|pennsylvania|washington|north carolina|colorado|arizona|tucson|ohio|cleveland|missouri|st\\. louis|illinois|tennessee|utah|wisconsin|oregon|alabama|virginia|new jersey|indiana|louisiana|georgia|florida|michigan|minnesota|connecticut|boston|baltimore|miami|pittsburgh|atlanta|seattle|chicago|houston|philadelphia|stanford|harvard|yale|johns hopkins|cdc|nih)\\b") to "US"
    )

    private val tldMap: Map<String, String> = mapOf(
        ".il" to "IL", ".uk" to "GB", ".de" to "DE", ".fr" to "FR", ".it" to "IT",
        ".es" to "ES", ".nl" to "NL", ".ch" to "CH", ".se" to "SE", ".no" to "NO",
        ".dk" to "DK", ".fi" to "FI", ".be" to "BE", ".at" to "AT", ".pl" to "PL",
        ".ie" to "IE", ".pt" to "PT", ".gr" to "GR", ".ca" to "CA", ".au" to "AU",
        ".nz" to "NZ", ".cn" to "CN", ".jp" to "JP", ".kr" to "KR", ".sg" to "SG",
        ".in" to "IN", ".br" to "BR", ".mx" to "MX", ".ar" to "AR", ".za" to "ZA",
        ".tr" to "TR", ".sa" to "SA", ".tw" to "TW", ".hk" to "HK", ".th" to "TH", ".cd" to "CD", ".ug" to "UG", ".kz" to "KZ", ".mg" to "MG", ".tn" to "TN", ".lb" to "LB", ".tz" to "TZ", ".om" to "OM", ".cg" to "CG", ".rw" to "RW", ".bf" to "BF", ".ec" to "EC", ".sk" to "SK", ".si" to "SI", ".hr" to "HR", ".ps" to "PS"
    )

    fun paletteFor(countryCode: String?): FlagPalette? {
        if (countryCode.isNullOrBlank()) return null
        return palettes[countryCode.uppercase(Locale.US)]
    }

    fun detectCountryCode(affiliation: String?): String? {
        if (affiliation.isNullOrBlank()) return null
        val lower = affiliation.lowercase(Locale.US)
        for ((regex, code) in countryMatchers) {
            if (regex.containsMatchIn(lower)) return code
        }
        val emailDomain = Regex("@[a-z0-9.-]+(\\.[a-z]{2})\\b").find(lower)?.groupValues?.getOrNull(1)
        if (emailDomain != null) {
            tldMap[emailDomain]?.let { return it }
        }
        return null
    }
}
