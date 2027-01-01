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
        "IL-HOL" to FlagPalette(listOf(Color(0xFF0038B8), Color(0xFFFFFFFF), Color(0xFF0038B8))),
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
        "SN" to FlagPalette(listOf(Color(0xFF00853F), Color(0xFFFDEF42), Color(0xFFE31B23)), verticalStripes = true),
        "MW" to FlagPalette(listOf(Color(0xFF1A1A1A), Color(0xFFCE1126), Color(0xFF339E35))),
        "MZ" to FlagPalette(listOf(Color(0xFF007168), Color(0xFFFCE100), Color(0xFF1A1A1A))),
        "GM" to FlagPalette(listOf(Color(0xFFCE1126), Color(0xFF0C1C8C), Color(0xFF3A7728))),
        "ZM" to FlagPalette(listOf(Color(0xFF198A00), Color(0xFFDE2010), Color(0xFFEF7D00))),
        "ZW" to FlagPalette(listOf(Color(0xFF319208), Color(0xFFFFD200), Color(0xFFDE2010))),
        "CM" to FlagPalette(listOf(Color(0xFF007A5E), Color(0xFFCE1126), Color(0xFFFCD116)), verticalStripes = true),
        "CI" to FlagPalette(listOf(Color(0xFFF77F00), Color(0xFFFFFFFF), Color(0xFF009E60)), verticalStripes = true),
        "ML" to FlagPalette(listOf(Color(0xFF14B53A), Color(0xFFFCD116), Color(0xFFCE1126)), verticalStripes = true),
        "GN" to FlagPalette(listOf(Color(0xFFCE1126), Color(0xFFFCD116), Color(0xFF009460)), verticalStripes = true),
        "SL" to FlagPalette(listOf(Color(0xFF1EB53A), Color(0xFFFFFFFF), Color(0xFF0072C6))),
        "BW" to FlagPalette(listOf(Color(0xFF75AADB), Color(0xFF1A1A1A), Color(0xFF75AADB))),
        "JO" to FlagPalette(listOf(Color(0xFF1A1A1A), Color(0xFFFFFFFF), Color(0xFF007A3D))),
        "GA" to FlagPalette(listOf(Color(0xFF009E60), Color(0xFFFCD116), Color(0xFF3A75C4))),
        "DZ" to FlagPalette(listOf(Color(0xFF006233), Color(0xFFFFFFFF)), verticalStripes = true),
        "QA" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFF8A1538)), verticalStripes = true),
        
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
        "CU" to FlagPalette(listOf(Color(0xFF002A8F), Color(0xFFFFFFFF), Color(0xFFCF142B))),
        "PA" to FlagPalette(listOf(Color(0xFF005293), Color(0xFFFFFFFF), Color(0xFFD21034))),
        "CR" to FlagPalette(listOf(Color(0xFF002B7F), Color(0xFFFFFFFF), Color(0xFFCE1126))),
        "HT" to FlagPalette(listOf(Color(0xFF00209F), Color(0xFFD21034))),
        "DO" to FlagPalette(listOf(Color(0xFF002D62), Color(0xFFFFFFFF), Color(0xFFCE1126))),
        "BO" to FlagPalette(listOf(Color(0xFFD52B1E), Color(0xFFFCE100), Color(0xFF007934))),
        "VE" to FlagPalette(listOf(Color(0xFFFCC700), Color(0xFF00247D), Color(0xFFCF142B))),
        "UY" to FlagPalette(listOf(Color(0xFF0038A8), Color(0xFFFFFFFF), Color(0xFF0038A8))),
        "PY" to FlagPalette(listOf(Color(0xFFD52B1E), Color(0xFFFFFFFF), Color(0xFF0038A8))),
"GT" to FlagPalette(listOf(Color(0xFF4997D0), Color(0xFFFFFFFF), Color(0xFF4997D0)), verticalStripes = true),
"HN" to FlagPalette(listOf(Color(0xFF00BCE4), Color(0xFFFFFFFF), Color(0xFF00BCE4))),
"JM" to FlagPalette(listOf(Color(0xFF009B3A), Color(0xFFFED100), Color(0xFF1A1A1A))),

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
        "IS" to FlagPalette(listOf(Color(0xFF02529C), Color(0xFFFFFFFF), Color(0xFFDC1E35))),
        "BG" to FlagPalette(listOf(Color(0xFFFFFFFF), Color(0xFF00966E), Color(0xFFD62612))),
        "RS" to FlagPalette(listOf(Color(0xFFC6363C), Color(0xFF0C4076), Color(0xFFFFFFFF))),
        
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
        "BD" to FlagPalette(listOf(Color(0xFF006A4E), Color(0xFFF42A41), Color(0xFF006A4E))),
        "KH" to FlagPalette(listOf(Color(0xFF032EA1), Color(0xFFE00025), Color(0xFF032EA1))),
        "NP" to FlagPalette(listOf(Color(0xFFDC143C), Color(0xFF003893), Color(0xFFDC143C))),
        "LK" to FlagPalette(listOf(Color(0xFFFFBE29), Color(0xFF8D153A), Color(0xFF00534E))),
        "LA" to FlagPalette(listOf(Color(0xFFCE1126), Color(0xFF002868), Color(0xFFCE1126))),
        "UZ" to FlagPalette(listOf(Color(0xFF0099B5), Color(0xFFFFFFFF), Color(0xFF1EB53A))),
        "MM" to FlagPalette(listOf(Color(0xFFFECB00), Color(0xFF34B233), Color(0xFFEA2839))),
        "PG" to FlagPalette(listOf(Color(0xFFCE1126), Color(0xFF1A1A1A), Color(0xFFFCD116))),
"FJ" to FlagPalette(listOf(Color(0xFF68BFE5), Color(0xFFCF142B), Color(0xFF00247D))),
        "AO" to FlagPalette(listOf(Color(0xFFCC092F), Color(0xFF1A1A1A), Color(0xFFFFCB00))),
        "NA" to FlagPalette(listOf(Color(0xFF003580), Color(0xFFD21034), Color(0xFF009543))),
        "SD" to FlagPalette(listOf(Color(0xFFD21034), Color(0xFFF5F5F5), Color(0xFF007229))),
        "IQ" to FlagPalette(listOf(Color(0xFFCE1126), Color(0xFFF5F5F5), Color(0xFF007A3D))),
        "KW" to FlagPalette(listOf(Color(0xFF007A3D), Color(0xFFF5F5F5), Color(0xFFCE1126))),
        "CY" to FlagPalette(listOf(Color(0xFFD57800), Color(0xFF4E5B31), Color(0xFFF5F5F5))),
        "BH" to FlagPalette(listOf(Color(0xFFCE1126), Color(0xFFF5F5F5), Color(0xFFA6192E))),
        "LY" to FlagPalette(listOf(Color(0xFFE70013), Color(0xFF1A1A1A), Color(0xFF239E46))),
        "SY" to FlagPalette(listOf(Color(0xFF007A3D), Color(0xFFF5F5F5), Color(0xFFCE1126))),
        "YE" to FlagPalette(listOf(Color(0xFFCE1126), Color(0xFFF5F5F5), Color(0xFF1A1A1A))),
        "AF" to FlagPalette(listOf(Color(0xFF1A1A1A), Color(0xFFBF0000), Color(0xFF007A3D))),
        "MN" to FlagPalette(listOf(Color(0xFFC4272F), Color(0xFF015197), Color(0xFFF9CF02))),
"BT" to FlagPalette(listOf(Color(0xFFFFD520), Color(0xFFFF4E12), Color(0xFFF5F5F5))),
"BN" to FlagPalette(listOf(Color(0xFFF7E017), Color(0xFFF5F5F5), Color(0xFF1A1A1A))),
"KG" to FlagPalette(listOf(Color(0xFFE8112D), Color(0xFFFFEF00), Color(0xFFB30D24))),
"MV" to FlagPalette(listOf(Color(0xFFD21034), Color(0xFF007E3A), Color(0xFFF5F5F5))),
"TJ" to FlagPalette(listOf(Color(0xFFCC0000), Color(0xFFF5F5F5), Color(0xFF006600))),
"TL" to FlagPalette(listOf(Color(0xFFDC241F), Color(0xFFFFC726), Color(0xFF1A1A1A))),
"TM" to FlagPalette(listOf(Color(0xFF00843D), Color(0xFFC8102E), Color(0xFFF5F5F5))),
"AL" to FlagPalette(listOf(Color(0xFFE41E20), Color(0xFF1A1A1A), Color(0xFFB51618))),
"AM" to FlagPalette(listOf(Color(0xFFD90012), Color(0xFF0033A0), Color(0xFFF2A800))),
"AZ" to FlagPalette(listOf(Color(0xFF00B5E2), Color(0xFFEF3340), Color(0xFF509E2F))),
"BA" to FlagPalette(listOf(Color(0xFF002395), Color(0xFFFECB00), Color(0xFFF5F5F5))),
"GE" to FlagPalette(listOf(Color(0xFFFF0000), Color(0xFFF5F5F5), Color(0xFFC8102E))),
"BY" to FlagPalette(listOf(Color(0xFFD22730), Color(0xFF007A33), Color(0xFFF5F5F5))),
"EE" to FlagPalette(listOf(Color(0xFF0072CE), Color(0xFF1A1A1A), Color(0xFFF5F5F5))),
"LT" to FlagPalette(listOf(Color(0xFFFDB913), Color(0xFF006A44), Color(0xFFC1272D))),
"LU" to FlagPalette(listOf(Color(0xFFEA141D), Color(0xFFF5F5F5), Color(0xFF51ADDA))),
"LV" to FlagPalette(listOf(Color(0xFF9E3039), Color(0xFFF5F5F5), Color(0xFF7D232B))),
"MD" to FlagPalette(listOf(Color(0xFF0046AE), Color(0xFFFFD200), Color(0xFFCC092F)))
    )

    // Pass 1: Explicit country & territory names (with negative lookbehinds for well-known false positives)
    private val explicitCountryMatchers: List<Pair<Regex, String>> = listOf(
        Regex("\\b(?<!beth )israel\\b") to "IL",
        Regex("\\b(united states|u\\.s\\.a\\.?|u\\.s\\.|usa)\\b") to "US",
        Regex("\\bscotland\\b") to "GB-SCT",
        Regex("\\b((?<!new south )wales|cymru)\\b") to "GB-WLS",
        Regex("\\bnorthern ireland\\b") to "GB-NIR",
        Regex("\\b(united kingdom|u\\.k\\.|(?<!new )england|uk)\\b") to "GB",
        Regex("\\b(germany|deutschland)\\b") to "DE",
        Regex("\\bfrance\\b") to "FR",
        Regex("\\b(italy|italia)\\b") to "IT",
        Regex("\\b(spain|españa)\\b") to "ES",
        Regex("\\bnetherlands\\b") to "NL",
        Regex("\\b(switzerland|schweiz|suisse)\\b") to "CH",
        Regex("\\b(sweden|sverige)\\b") to "SE",
        Regex("\\bnorway\\b") to "NO",
        Regex("\\bdenmark\\b") to "DK",
        Regex("\\bfinland\\b") to "FI",
        Regex("\\bbelgium\\b") to "BE",
        Regex("\\baustria\\b") to "AT",
        Regex("\\bpoland\\b") to "PL",
        Regex("\\b(?<!northern )ireland\\b") to "IE",
        Regex("\\bportugal\\b") to "PT",
        Regex("\\bgreece\\b") to "GR",
        Regex("\\b(czech republic|czechia)\\b") to "CZ",
        Regex("\\bhungary\\b") to "HU",
        Regex("\\bromania\\b") to "RO",
        Regex("\\bukraine\\b") to "UA",
        Regex("\\b(russia|russian federation)\\b") to "RU",
        Regex("\\bcanada\\b") to "CA",
        Regex("\\b(australia|new south wales)\\b") to "AU",
        Regex("\\bnew zealand\\b") to "NZ",
        Regex("\\bhong kong\\b") to "HK",
        Regex("\\btaiwan\\b") to "TW",
        Regex("\\b(china|p\\.?r\\.? china)\\b") to "CN",
        Regex("\\bjapan\\b") to "JP",
        Regex("\\b(south korea|republic of korea|korea)\\b") to "KR",
        Regex("\\bsingapore\\b") to "SG",
        Regex("\\bindia\\b") to "IN",
        Regex("\\b(brazil|brasil)\\b") to "BR",
        Regex("\\b((?<!new )mexico|méxico)\\b") to "MX",
        Regex("\\bargentina\\b") to "AR",
        Regex("\\bchile\\b") to "CL",
        Regex("\\bcolombia\\b") to "CO",
        Regex("\\b(peru|perú)\\b") to "PE",
        Regex("\\bsouth africa\\b") to "ZA",
        Regex("\\bnigeria\\b") to "NG",
        Regex("\\bkenya\\b") to "KE",
        Regex("\\bethiopia\\b") to "ET",
        Regex("\\bghana\\b") to "GH",
        Regex("\\begypt\\b") to "EG",
        Regex("\\bmorocco\\b") to "MA",
        Regex("\\bsaudi arabia\\b") to "SA",
        Regex("\\bunited arab emirates\\b") to "AE",
        Regex("\\b(turkey|türkiye)\\b") to "TR",
        Regex("\\biran\\b") to "IR",
        Regex("\\bthailand\\b") to "TH",
        Regex("\\b(vietnam|viet nam)\\b") to "VN",
        Regex("\\bindonesia\\b") to "ID",
        Regex("\\bmalaysia\\b") to "MY",
        Regex("\\bphilippines\\b") to "PH",
        Regex("\\bpakistan\\b") to "PK",
        Regex("\\bbangladesh\\b") to "BD",
        Regex("\\b(democratic republic of the congo|dr congo|drc)\\b") to "CD",
        Regex("\\buganda\\b") to "UG",
        Regex("\\bkazakhstan\\b") to "KZ",
        Regex("\\bmadagascar\\b") to "MG",
        Regex("\\btunisia\\b") to "TN",
        Regex("\\blebanon(?!,\\s*(?:nh|pa|tn|oh|or|in|mo|ky|ct|va|new hampshire|pennsylvania|tennessee|ohio|oregon)\\b)\\b") to "LB",
        Regex("\\btanzania\\b") to "TZ",
        Regex("\\boman\\b") to "OM",
        Regex("\\b(republic of the congo|congo-brazzaville)\\b") to "CG",
        Regex("\\brwanda\\b") to "RW",
        Regex("\\bburkina faso\\b") to "BF",
        Regex("\\becuador\\b") to "EC",
        Regex("\\b(slovakia|slovak republic)\\b") to "SK",
        Regex("\\bslovenia\\b") to "SI",
        Regex("\\b(croatia|hrvatska)\\b") to "HR",
        Regex("\\b(palestine|palestinian|gaza|west bank)\\b") to "PS",
        Regex("\\bsenegal\\b") to "SN",
        Regex("\\bcambodia\\b") to "KH",
        Regex("\\bnepal\\b") to "NP",
        Regex("\\bmalawi\\b") to "MW",
        Regex("\\b(mozambique|moçambique)\\b") to "MZ",
        Regex("\\b(the gambia|gambia)\\b") to "GM",
        Regex("\\bzambia\\b") to "ZM",
        Regex("\\bzimbabwe\\b") to "ZW",
        Regex("\\bsri lanka\\b") to "LK",
        Regex("\\bcameroon\\b") to "CM",
        Regex("\\b(côte d'ivoire|cote d'ivoire|ivory coast)\\b") to "CI",
        Regex("\\bmali\\b") to "ML",
        Regex("\\b(?<!papua new |equatorial )guinea(?!-bissau)\\b") to "GN",
        Regex("\\bsierra leone\\b") to "SL",
        Regex("\\bbotswana\\b") to "BW",
        Regex("\\bcuba\\b") to "CU",
        Regex("\\bpanama\\b") to "PA",
        Regex("\\bcosta rica\\b") to "CR",
        Regex("\\bhaiti\\b") to "HT",
        Regex("\\bdominican republic\\b") to "DO",
        Regex("\\bbolivia\\b") to "BO",
        Regex("\\bjordan\\b") to "JO",
        Regex("\\b(laos|lao pdr)\\b") to "LA",
        Regex("\\buzbekistan\\b") to "UZ",
        Regex("\\biceland\\b") to "IS",
        Regex("\\bbulgaria\\b") to "BG",
        Regex("\\bserbia\\b") to "RS",
        Regex("\\bgabon\\b") to "GA",
        Regex("\\b(myanmar|burma)\\b") to "MM",
        Regex("\\balgeria\\b") to "DZ",
        Regex("\\bqatar\\b") to "QA",
        Regex("\\bvenezuela\\b") to "VE",
        Regex("\\bpapua new guinea\\b") to "PG",
Regex("\\bfiji\\b") to "FJ",
Regex("\\buruguay\\b") to "UY",
Regex("\\bparaguay\\b") to "PY",
Regex("\\bguatemala\\b") to "GT",
Regex("\\bhonduras\\b") to "HN",
Regex("\\bjamaica\\b") to "JM",
        Regex("\\bangola\\b") to "AO",
        Regex("\\bnamibia\\b") to "NA",
        Regex("(?<!south )\\bsudan\\b") to "SD",
        Regex("\\biraq\\b") to "IQ",
        Regex("\\bkuwait\\b") to "KW",
        Regex("\\bcyprus\\b") to "CY",
        Regex("\\bbahrain\\b") to "BH",
        Regex("\\blibya\\b") to "LY",
        Regex("\\bsyria\\b") to "SY",
        Regex("\\byemen\\b") to "YE",
        Regex("\\bafghanistan\\b") to "AF",
        Regex("\\bmongolia\\b") to "MN",
Regex("\\bbhutan\\b") to "BT",
Regex("\\bbrunei\\b") to "BN",
Regex("\\bkyrgyzstan\\b") to "KG",
Regex("\\bmaldives\\b") to "MV",
Regex("\\btajikistan\\b") to "TJ",
Regex("\\b(timor[- ]leste|east timor)\\b") to "TL",
Regex("\\bturkmenistan\\b") to "TM",
Regex("\\balbania\\b") to "AL",
Regex("\\barmenia\\b") to "AM",
Regex("\\bazerbaijan\\b") to "AZ",
Regex("\\bbosnia\\b") to "BA",
Regex("\\bgeorgia\\b(?!\\s+(tech|state|university|southern|regents|dept))") to "GE",
Regex("\\bbelarus\\b") to "BY",
Regex("\\bestonia\\b") to "EE",
Regex("\\blithuania\\b") to "LT",
Regex("\\bluxembourg\\b") to "LU",
Regex("\\blatvia\\b") to "LV",
Regex("\\bmoldova\\b") to "MD"
    )

    // Refines an explicit UK match (GB) to a constituent nation when a Scottish/Welsh/NI city appears
    private val ukSubNationCityMatchers: List<Pair<Regex, String>> = listOf(
        Regex("\\b(edinburgh|glasgow|aberdeen|dundee|st\\.? andrews|inverness|pitlochry)\\b") to "GB-SCT",
        Regex("\\b(cardiff|swansea|bangor|aberystwyth|newport|snowdonia|eryri|conwy)\\b") to "GB-WLS",
        Regex("\\b(belfast|derry|londonderry|coleraine|ulster|antrim|giant's causeway)\\b") to "GB-NIR"
    )

    // Refines an explicit Israel match (IL) to Holon for Wolfson Medical Center / Holon affiliations
    private val ilHolonRegex = Regex("\\b(wolfson|edith wolfson|holon)\\b")

    // Case-sensitive 2-letter US state abbreviations (prevents ", in ", ", or ", ", de ", ", id ", ", md" false positives)
    private val usStateAbbrevRegex = Regex(
        ",\\s*(?:CA|NY|MA|TX|PA|IL|WA|NC|GA|FL|MI|OH|MN|CO|CT|VA|NJ|TN|MO|AZ|OR|UT|WI|IN|LA|AL|KY|SC|OK|IA|KS|AR|NM|NE|WV|ID|HI|NH|ME|RI|MT|DE|SD|ND|AK|VT|WY|DC)(?:\\s+\\d{5}|\\b)|,\\s*MD\\s+\\d{5}\\b"
    )

    // Pass 2: Cities, regions, and flagship institutions (only used when no explicit country appeared)
    private val cityAndRegionMatchers: List<Pair<Regex, String>> = listOf(
        ilHolonRegex to "IL-HOL",
        Regex("\\b(california|massachusetts|new york|new mexico|new hampshire|new jersey|texas|maryland|pennsylvania|washington|north carolina|south carolina|colorado|arizona|tucson|ohio|cleveland|missouri|st\\. louis|illinois|tennessee|utah|wisconsin|oregon|alabama|virginia|indiana|louisiana|georgia|florida|michigan|minnesota|connecticut|boston|baltimore|bethesda|miami|pittsburgh|atlanta|seattle|chicago|houston|philadelphia|stanford|harvard|yale|johns hopkins|beth israel|dartmouth|cdc|nih)\\b") to "US",
        Regex("\\b(toronto|montreal|vancouver|ottawa|quebec|ontario)\\b") to "CA",
        Regex("\\b(unsw|nsw|sydney|melbourne|brisbane|perth|adelaide)\\b") to "AU",
        Regex("\\b(auckland|wellington|otago)\\b") to "NZ",
        Regex("\\b(edinburgh|glasgow|dundee|st\\.? andrews|inverness|pitlochry)\\b") to "GB-SCT",
        Regex("\\b(cardiff|swansea|aberystwyth|snowdonia|eryri|conwy)\\b") to "GB-WLS",
        Regex("\\b(belfast|londonderry|coleraine|antrim|giant's causeway)\\b") to "GB-NIR",
        Regex("\\b(london|oxford|cambridge|birmingham|manchester|liverpool|bristol)\\b") to "GB",
        Regex("\\b(berlin|munich|heidelberg)\\b") to "DE",
        Regex("\\b(paris|lyon|marseille)\\b") to "FR",
        Regex("\\b(rome|milan|bologna)\\b") to "IT",
        Regex("\\b(madrid|barcelona)\\b") to "ES",
        Regex("\\b(holland|amsterdam|rotterdam|utrecht|leiden)\\b") to "NL",
        Regex("\\b(zurich|geneva|basel|lausanne|bern)\\b") to "CH",
        Regex("\\b(stockholm|uppsala|gothenburg)\\b") to "SE",
        Regex("\\b(oslo|bergen)\\b") to "NO",
        Regex("\\b(copenhagen|aarhus)\\b") to "DK",
        Regex("\\bhelsinki\\b") to "FI",
        Regex("\\b(brussels|antwerp|leuven|ghent)\\b") to "BE",
        Regex("\\b(vienna|graz|innsbruck)\\b") to "AT",
        Regex("\\b(warsaw|krakow)\\b") to "PL",
        Regex("\\bdublin\\b") to "IE",
        Regex("\\b(lisbon|porto)\\b") to "PT",
        Regex("\\b(athens|thessaloniki)\\b") to "GR",
        Regex("\\bprague\\b") to "CZ",
        Regex("\\bbudapest\\b") to "HU",
        Regex("\\bbucharest\\b") to "RO",
        Regex("\\bkyiv\\b") to "UA",
        Regex("\\bmoscow\\b") to "RU",
        Regex("\\btaipei\\b") to "TW",
        Regex("\\b(beijing|shanghai|guangzhou|wuhan|shenzhen)\\b") to "CN",
        Regex("\\b(tokyo|osaka|kyoto|nagasaki)\\b") to "JP",
        Regex("\\bseoul\\b") to "KR",
        Regex("\\b(new delhi|mumbai|bengaluru|bangalore|chennai|vellore)\\b") to "IN",
        Regex("\\b(são paulo|sao paulo|rio de janeiro)\\b") to "BR",
        Regex("\\bbuenos aires\\b") to "AR",
        Regex("\\bsantiago\\b") to "CL",
        Regex("\\b(bogota|bogotá|medellin)\\b") to "CO",
        Regex("\\blima\\b") to "PE",
        Regex("\\b(cape town|johannesburg|pretoria|durban)\\b") to "ZA",
        Regex("\\b(lagos|ibadan|abuja)\\b") to "NG",
        Regex("\\b(nairobi|kilifi)\\b") to "KE",
        Regex("\\baddis ababa\\b") to "ET",
        Regex("\\baccra\\b") to "GH",
        Regex("\\bcairo\\b") to "EG",
        Regex("\\b(rabat|casablanca)\\b") to "MA",
        Regex("\\b(riyadh|jeddah)\\b") to "SA",
        Regex("\\b(dubai|abu dhabi)\\b") to "AE",
        Regex("\\b(istanbul|ankara)\\b") to "TR",
        Regex("\\btehran\\b") to "IR",
        Regex("\\bbangkok\\b") to "TH",
        Regex("\\b(hanoi|ho chi minh)\\b") to "VN",
        Regex("\\bjakarta\\b") to "ID",
        Regex("\\bkuala lumpur\\b") to "MY",
        Regex("\\bmanila\\b") to "PH",
        Regex("\\b(karachi|islamabad|lahore)\\b") to "PK",
        Regex("\\bdhaka\\b") to "BD",
        Regex("\\b(kinshasa|lubumbashi)\\b") to "CD",
        Regex("\\b(kampala|entebbe|makerere)\\b") to "UG",
        Regex("\\b(almaty|astana|nur-sultan)\\b") to "KZ",
        Regex("\\bantananarivo\\b") to "MG",
        Regex("\\b(tunis|sfax)\\b") to "TN",
        Regex("\\bbeirut\\b") to "LB",
        Regex("\\b(dar es salaam|zanzibar|arusha|mwanza|kilimanjaro)\\b") to "TZ",
        Regex("\\bmuscat\\b") to "OM",
        Regex("\\bbrazzaville\\b") to "CG",
        Regex("\\bkigali\\b") to "RW",
        Regex("\\b(ouagadougou|bobo-dioulasso)\\b") to "BF",
        Regex("\\b(quito|guayaquil|galapagos|galápagos)\\b") to "EC",
        Regex("\\b(bratislava|kosice|košice)\\b") to "SK",
        Regex("\\b(ljubljana|maribor)\\b") to "SI",
        Regex("\\b(zagreb|rijeka|dubrovnik)\\b") to "HR",
        Regex("\\b(ramallah|nablus|bethlehem|hebron|birzeit)\\b") to "PS",
        Regex("\\b(dakar|gorée|goree|saint-louis|thies|thiès)\\b") to "SN",
        Regex("\\b(phnom penh|siem reap|battambang)\\b") to "KH",
        Regex("\\b(kathmandu|pokhara|bhaktapur|lalitpur|patan)\\b") to "NP",
        Regex("\\b(blantyre|lilongwe|zomba)\\b") to "MW",
        Regex("\\b(maputo|manhiça|manhica|beira|vilankulo)\\b") to "MZ",
        Regex("\\b(banjul|fajara|bakau|serrekunda)\\b") to "GM",
        Regex("\\b(lusaka|ndola|livingstone)\\b") to "ZM",
        Regex("\\b(harare|bulawayo)\\b") to "ZW",
        Regex("\\b(colombo|kandy|galle|peradeniya)\\b") to "LK",
        Regex("\\b(yaoundé|yaounde|douala|buea)\\b") to "CM",
        Regex("\\b(abidjan|yamoussoukro|bouaké|bouake)\\b") to "CI",
        Regex("\\b(bamako|djenné|djenne|timbuktu)\\b") to "ML",
        Regex("\\b(conakry|nzérékoré|nzerekore)\\b") to "GN",
        Regex("\\b(freetown|bo|kenema)\\b") to "SL",
        Regex("\\b(gaborone|maun|francistown)\\b") to "BW",
        Regex("\\b(havana|habana|santiago de cuba)\\b") to "CU",
        Regex("\\b(panama city|gorgas)\\b") to "PA",
        Regex("\\b(san josé|san jose)\\b") to "CR",
        Regex("\\b(port-au-prince|cap-haïtien|cap-haitien)\\b") to "HT",
        Regex("\\b(santo domingo|santiago de los caballeros)\\b") to "DO",
        Regex("\\b(la paz|cochabamba|santa cruz de la sierra|sucre)\\b") to "BO",
        Regex("\\b(amman|irbid|petra)\\b") to "JO",
        Regex("\\b(vientiane|luang prabang)\\b") to "LA",
        Regex("\\b(tashkent|samarkand|bukhara)\\b") to "UZ",
        Regex("\\b(reykjavik|reykjavík)\\b") to "IS",
        Regex("\\b(sofia|plovdiv|varna)\\b") to "BG",
        Regex("\\b(belgrade|beograd|novi sad|niš|nis)\\b") to "RS",
        Regex("\\b(libreville|lambarene|lambaréné|franceville)\\b") to "GA",
        Regex("\\b(yangon|rangoon|mandalay|bagan|naypyidaw)\\b") to "MM",
        Regex("\\b(algiers|oran|constantine)\\b") to "DZ",
        Regex("\\bdoha\\b") to "QA",
        Regex("\\b(caracas|maracaibo|mérida|merida)\\b") to "VE",
        Regex("\\b(port moresby|goroka|madang)\\b") to "PG",
Regex("\\b(suva|nadi|lautoka)\\b") to "FJ",
Regex("\\b(montevideo|colonia del sacramento)\\b") to "UY",
Regex("\\b(asunción|asuncion|ciudad del este)\\b") to "PY",
Regex("\\b(guatemala city|antigua guatemala|quetzaltenango)\\b") to "GT",
Regex("\\b(tegucigalpa|san pedro sula|copán|copan)\\b") to "HN",
Regex("\\b(kingston|montego bay)\\b") to "JM",
        Regex("\\b(luanda|huambo|benguela|lobito)\\b") to "AO",
        Regex("\\b(windhoek|walvis bay|swakopmund|oshakati)\\b") to "NA",
        Regex("\\b(khartoum|omdurman|port sudan|wad madani|kassala)\\b") to "SD",
        Regex("\\b(baghdad|basra|erbil|mosul|najaf|sulaymaniyah)\\b") to "IQ",
        Regex("\\b(kuwait city|hawalli|salmiya|al jahra)\\b") to "KW",
        Regex("\\b(nicosia|limassol|larnaca|paphos|famagusta)\\b") to "CY",
        Regex("\\b(manama|muharraq|riffa)\\b") to "BH",
        Regex("\\b(benghazi|misrata|sabha|leptis magna)\\b") to "LY",
        Regex("\\b(damascus|aleppo|homs|hama|latakia)\\b") to "SY",
        Regex("\\b(sanaa|sana'a|aden|taiz|hodeidah|mukalla)\\b") to "YE",
        Regex("\\b(kabul|herat|mazar-i-sharif|kandahar|jalalabad)\\b") to "AF",
        Regex("\\b(ulaanbaatar|ulan bator|erdenet|darkhan)\\b") to "MN",
Regex("\\b(thimphu|paro|punakha|phuentsholing)\\b") to "BT",
Regex("\\b(bandar seri begawan|kuala belait|seria)\\b") to "BN",
Regex("\\b(bishkek|osh|jalal-abad|karakol)\\b") to "KG",
Regex("\\b(hulhumale|hulhumalé|addu city|fuvahmulah)\\b") to "MV",
Regex("\\b(dushanbe|khujand|kulob|bokhtar|khorog)\\b") to "TJ",
Regex("\\b(dili|baucau|maliana)\\b") to "TL",
Regex("\\b(ashgabat|turkmenabat|dashoguz|balkanabat)\\b") to "TM",
Regex("\\b(tirana|durres|durrës|vlore|vlorë|shkoder|shkodër|berat)\\b") to "AL",
Regex("\\b(yerevan|gyumri|vanadzor|dilijan)\\b") to "AM",
Regex("\\b(baku|ganja|sumgayit|mingachevir)\\b") to "AZ",
Regex("\\b(sarajevo|mostar|banja luka|tuzla|zenica)\\b") to "BA",
Regex("\\b(tbilisi|batumi|kutaisi|rustavi|gori)\\b") to "GE",
Regex("\\b(minsk|gomel|mogilev|vitebsk|grodno)\\b") to "BY",
Regex("\\b(tallinn|tartu|narva|parnu|pärnu)\\b") to "EE",
Regex("\\b(vilnius|kaunas|klaipeda|klaipėda|siauliai|trakai)\\b") to "LT",
Regex("\\b(esch-sur-alzette|differdange|dudelange|kirchberg)\\b") to "LU",
Regex("\\b(riga|daugavpils|liepaja|liepāja|jelgava|jurmala)\\b") to "LV",
Regex("\\b(chisinau|chișinău|tiraspol|balti|bălți|cahul)\\b") to "MD"
    )

    private val tldMap: Map<String, String> = mapOf(
        ".il" to "IL", ".uk" to "GB", ".de" to "DE", ".fr" to "FR", ".it" to "IT",
        ".es" to "ES", ".nl" to "NL", ".ch" to "CH", ".se" to "SE", ".no" to "NO",
        ".dk" to "DK", ".fi" to "FI", ".be" to "BE", ".at" to "AT", ".pl" to "PL",
        ".ie" to "IE", ".pt" to "PT", ".gr" to "GR", ".ca" to "CA", ".au" to "AU",
        ".nz" to "NZ", ".cn" to "CN", ".jp" to "JP", ".kr" to "KR", ".sg" to "SG",
        ".in" to "IN", ".br" to "BR", ".mx" to "MX", ".ar" to "AR", ".za" to "ZA",
        ".tr" to "TR", ".sa" to "SA", ".tw" to "TW", ".hk" to "HK", ".th" to "TH", ".cd" to "CD", ".ug" to "UG", ".kz" to "KZ", ".mg" to "MG", ".tn" to "TN", ".lb" to "LB", ".tz" to "TZ", ".om" to "OM", ".cg" to "CG", ".rw" to "RW", ".bf" to "BF", ".ec" to "EC", ".sk" to "SK", ".si" to "SI", ".hr" to "HR", ".ps" to "PS", ".sn" to "SN", ".kh" to "KH", ".np" to "NP", ".mw" to "MW", ".mz" to "MZ", ".gm" to "GM", ".zm" to "ZM", ".zw" to "ZW", ".lk" to "LK", ".cm" to "CM", ".ci" to "CI", ".ml" to "ML", ".gn" to "GN", ".sl" to "SL", ".bw" to "BW", ".cu" to "CU", ".pa" to "PA", ".cr" to "CR", ".ht" to "HT", ".do" to "DO", ".bo" to "BO", ".jo" to "JO", ".la" to "LA", ".uz" to "UZ", ".is" to "IS", ".bg" to "BG", ".rs" to "RS", ".ga" to "GA", ".mm" to "MM", ".dz" to "DZ", ".qa" to "QA", ".ve" to "VE", ".pg" to "PG", ".fj" to "FJ", ".uy" to "UY", ".py" to "PY", ".gt" to "GT", ".hn" to "HN", ".jm" to "JM", ".ao" to "AO", ".na" to "NA", ".sd" to "SD", ".iq" to "IQ", ".kw" to "KW", ".cy" to "CY", ".bh" to "BH", ".ly" to "LY", ".sy" to "SY", ".ye" to "YE", ".af" to "AF", ".mn" to "MN", ".bt" to "BT", ".bn" to "BN", ".kg" to "KG", ".mv" to "MV", ".tj" to "TJ", ".tl" to "TL", ".tm" to "TM", ".al" to "AL", ".am" to "AM", ".az" to "AZ", ".ba" to "BA", ".ge" to "GE", ".by" to "BY", ".ee" to "EE", ".lt" to "LT", ".lu" to "LU", ".lv" to "LV", ".md" to "MD"
    )

    fun paletteFor(countryCode: String?): FlagPalette? {
        if (countryCode.isNullOrBlank()) return null
        return palettes[countryCode.uppercase(Locale.US)]
    }

    fun detectCountryCode(affiliation: String?): String? {
        if (affiliation.isNullOrBlank()) return null
        val lower = affiliation.lowercase(Locale.US)

        // Pass 1: Explicit country / territory names
        for ((regex, code) in explicitCountryMatchers) {
            if (regex.containsMatchIn(lower)) {
                if (code == "GB") {
                    for ((subRegex, subCode) in ukSubNationCityMatchers) {
                        if (subRegex.containsMatchIn(lower)) return subCode
                    }
                }
                if (code == "IL" && ilHolonRegex.containsMatchIn(lower)) {
                    return "IL-HOL"
                }
                return code
            }
        }

        // Pass 2: Case-sensitive 2-letter US state abbreviations, then cities & institutions
        if (usStateAbbrevRegex.containsMatchIn(affiliation)) {
            return "US"
        }
        for ((regex, code) in cityAndRegionMatchers) {
            if (regex.containsMatchIn(lower)) return code
        }

        // Pass 3: Email domain ccTLD fallback
        val emailDomain = Regex("@[a-z0-9.-]+(\\.[a-z]{2})\\b").find(lower)?.groupValues?.getOrNull(1)
        if (emailDomain != null) {
            tldMap[emailDomain]?.let { return it }
        }
        return null
    }
}
