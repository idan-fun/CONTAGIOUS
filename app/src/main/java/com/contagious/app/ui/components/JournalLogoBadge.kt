package com.contagious.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contagious.app.model.ScientificJournal
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Publisher-authentic mini masthead emblems modeled after each journal's real-world visual
 * identity. Uses font-scale-independent sizing and zero font padding so emblems stay razor-sharp
 * and never clip at 44-48dp regardless of device font scaling.
 */
@Composable
fun JournalLogoBadge(
    journal: ScientificJournal?,
    fallbackTitle: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val id = journal?.id
    val shape = RoundedCornerShape(10.dp)
    val baseModifier = modifier
        .size(size)
        .clip(shape)

    when (id) {
        "lancet" -> LancetEmblem(
            topText = "THE",
            mainText = "LANCET",
            subText = null,
            bgColor = Color(0xFFE35205),
            topRuleColor = Color.White.copy(alpha = 0.85f),
            subColor = Color.White,
            size = size,
            modifier = baseModifier
        )
        "lancet_id" -> LancetEmblem(
            topText = "THE LANCET",
            mainText = "ID",
            subText = "INFECT DIS",
            bgColor = Color(0xFF8C1D40),
            topRuleColor = Color(0xFFE35205),
            subColor = Color(0xFFFDE68A),
            size = size,
            modifier = baseModifier
        )
        "lancet_microbe" -> LancetEmblem(
            topText = "THE LANCET",
            mainText = "Microbe",
            subText = null,
            bgColor = Color(0xFF006B54),
            topRuleColor = Color(0xFF34D399),
            subColor = Color(0xFFA7F3D0),
            size = size,
            modifier = baseModifier
        )
        "nejm" -> NejmEmblem(size = size, modifier = baseModifier)
        "jama" -> JamaEmblem(size = size, modifier = baseModifier)
        "nat_med" -> NaturePortfolioEmblem(
            subTitle = "medicine",
            accentColor = Color(0xFFC4161C),
            size = size,
            modifier = baseModifier
        )
        "nat_micro" -> NaturePortfolioEmblem(
            subTitle = "micro",
            accentColor = Color(0xFF0D9488),
            size = size,
            modifier = baseModifier
        )
        "cell_host_microbe" -> CellPressEmblem(size = size, modifier = baseModifier)
        "eid" -> CdcEidEmblem(size = size, modifier = baseModifier)
        "eurosurveillance" -> EcdcEuroSurveillanceEmblem(size = size, modifier = baseModifier)
        "plos_pathogens" -> PlosEmblem(
            subCode = "PATH",
            stripeTop = Color(0xFF6D28D9),
            stripeBottom = Color(0xFFDB2777),
            subColor = Color(0xFF6D28D9),
            size = size,
            modifier = baseModifier
        )
        "plos_ntd" -> PlosEmblem(
            subCode = "NTD",
            stripeTop = Color(0xFF5B21B6),
            stripeBottom = Color(0xFF0EA5E9),
            subColor = Color(0xFF5B21B6),
            size = size,
            modifier = baseModifier
        )
        "bmc_id" -> BmcEmblem(size = size, modifier = baseModifier)
        "cmr", "jcm", "mbio", "aac" -> AsmEmblem(
            code = journal?.shortCode ?: fallbackTitle.take(3).uppercase(),
            primary = Color(journal?.primaryColorHex ?: 0xFF1D4ED8),
            accent = Color(journal?.accentColorHex ?: 0xFF93C5FD),
            size = size,
            modifier = baseModifier
        )
        "cid", "jid", "ofid", "jac" -> OxfordAcademicEmblem(
            code = journal?.shortCode ?: fallbackTitle.take(3).uppercase(),
            subTag = if (id == "jac") "BSAC" else "IDSA",
            primary = Color(journal?.primaryColorHex ?: 0xFF002147),
            accent = Color(journal?.accentColorHex ?: 0xFF60A5FA),
            size = size,
            modifier = baseModifier
        )
        "cmi" -> LeftStripeEmblem(
            code = "CMI",
            subtitle = "ESCMID",
            primary = Color(0xFF0F766E),
            stripe = Color(0xFF5EEAD4),
            size = size,
            modifier = baseModifier
        )
        "ijid" -> TopBandEmblem(
            code = "IJID",
            topLabel = "ISID",
            primary = Color(0xFF0E4D64),
            bandColor = Color(0xFF38BDF8),
            size = size,
            modifier = baseModifier
        )
        else -> DefaultJournalEmblem(
            journal = journal,
            fallbackTitle = fallbackTitle,
            size = size,
            modifier = baseModifier
        )
    }
}

@Composable
private fun fixedSp(dpValue: Float): TextUnit {
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(0.5f)
    return (dpValue / fontScale).sp
}

@Composable
private fun BadgeText(
    text: String,
    color: Color,
    dpSize: Float,
    fontWeight: FontWeight = FontWeight.Bold,
    fontFamily: FontFamily = FontFamily.SansSerif,
    letterSpacing: TextUnit = 0.sp,
    modifier: Modifier = Modifier
) {
    val spSize = fixedSp(dpSize)
    Text(
        text = text,
        color = color,
        style = TextStyle(
            fontSize = spSize,
            lineHeight = spSize * 1.05f,
            fontWeight = fontWeight,
            fontFamily = fontFamily,
            letterSpacing = letterSpacing,
            textAlign = TextAlign.Center,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        ),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        modifier = modifier
    )
}

/**
 * The Lancet family: solid iconic Lancet Orange (#E35205), Burgundy (#8C1D40) for Lancet ID,
 * or Deep Emerald (#006B54) for Lancet Microbe, with classic white serif masthead.
 */
@Composable
private fun LancetEmblem(
    topText: String,
    mainText: String,
    subText: String?,
    bgColor: Color,
    topRuleColor: Color,
    subColor: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val s = size.value
    Box(
        modifier = modifier
            .background(bgColor)
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((s * 0.08f).dp)
                .background(topRuleColor)
                .align(Alignment.TopCenter)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = (s * 0.11f).dp, bottom = (s * 0.07f).dp, start = 2.dp, end = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BadgeText(
                text = topText,
                color = Color.White.copy(alpha = 0.88f),
                dpSize = if (topText.length <= 3) s * 0.135f else s * 0.115f,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Serif,
                letterSpacing = 0.4.sp
            )
            Spacer(modifier = Modifier.height((s * 0.03f).dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.45f))
            )
            Spacer(modifier = Modifier.height((s * 0.04f).dp))
            BadgeText(
                text = mainText,
                color = Color.White,
                dpSize = when {
                    mainText.length <= 2 -> s * 0.34f
                    mainText.length <= 6 -> s * 0.205f
                    else -> s * 0.185f
                },
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Serif,
                letterSpacing = if (mainText.length <= 2) 0.5.sp else 0.sp
            )
            if (subText != null) {
                Spacer(modifier = Modifier.height((s * 0.02f).dp))
                BadgeText(
                    text = subText,
                    color = subColor,
                    dpSize = s * 0.105f,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp
                )
            }
        }
    }
}

/** NEJM: classic cream-white print cover, crimson top bar, bold black serif NEJM, thin crimson rule. */
@Composable
private fun NejmEmblem(size: Dp, modifier: Modifier = Modifier) {
    val s = size.value
    Box(
        modifier = modifier
            .background(Color(0xFFFBF9F5))
            .border(1.dp, Color(0xFFB31B1B).copy(alpha = 0.35f), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((s * 0.15f).dp)
                .background(Color(0xFFB31B1B))
                .align(Alignment.TopCenter)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = (s * 0.16f).dp, bottom = (s * 0.08f).dp, start = 2.dp, end = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BadgeText(
                text = "NEJM",
                color = Color(0xFF141414),
                dpSize = s * 0.255f,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Serif,
                letterSpacing = 0.2.sp
            )
            Spacer(modifier = Modifier.height((s * 0.06f).dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(1.5.dp)
                    .background(Color(0xFFB31B1B))
            )
            Spacer(modifier = Modifier.height((s * 0.04f).dp))
            BadgeText(
                text = "EST. 1812",
                color = Color(0xFF57534E),
                dpSize = s * 0.105f,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                letterSpacing = 0.3.sp
            )
        }
    }
}

/** JAMA: pure black square, crisp white serif JAMA, signature crimson bottom bar. */
@Composable
private fun JamaEmblem(size: Dp, modifier: Modifier = Modifier) {
    val s = size.value
    Box(
        modifier = modifier
            .background(Color(0xFF0A0A0B))
            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = (s * 0.12f).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BadgeText(
                text = "JAMA",
                color = Color.White,
                dpSize = s * 0.265f,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Serif,
                letterSpacing = 0.4.sp
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((s * 0.14f).dp)
                .background(Color(0xFFC8102E))
                .align(Alignment.BottomCenter)
        )
    }
}

/** Nature Portfolio: white cover with iconic Nature Red top band ("nature") + clean specialty subtitle. */
@Composable
private fun NaturePortfolioEmblem(
    subTitle: String,
    accentColor: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val s = size.value
    Column(
        modifier = modifier
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.52f)
                .background(Color(0xFFC4161C)),
            contentAlignment = Alignment.Center
        ) {
            BadgeText(
                text = "nature",
                color = Color.White,
                dpSize = s * 0.24f,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.48f)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            BadgeText(
                text = subTitle,
                color = Color(0xFF0F172A),
                dpSize = if (subTitle.length > 6) s * 0.175f else s * 0.20f,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.SansSerif
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((s * 0.065f).dp)
                    .background(accentColor)
                    .align(Alignment.BottomCenter)
            )
        }
    }
}

/** Cell Press (Cell Host & Microbe): iconic Cell blue square with bold white "Cell" + "H & M". */
@Composable
private fun CellPressEmblem(size: Dp, modifier: Modifier = Modifier) {
    val s = size.value
    Box(
        modifier = modifier
            .background(Color(0xFF005A9C))
            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BadgeText(
                text = "Cell",
                color = Color.White,
                dpSize = s * 0.30f,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif
            )
            Spacer(modifier = Modifier.height((s * 0.04f).dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(1.5.dp)
                    .background(Color(0xFF38BDF8))
            )
            Spacer(modifier = Modifier.height((s * 0.04f).dp))
            BadgeText(
                text = "H & M",
                color = Color(0xFFE0F2FE),
                dpSize = s * 0.155f,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            )
        }
    }
}

/** CDC Emerging Infectious Diseases: CDC blue with crisp white CDC header + bold EID + emerald bar. */
@Composable
private fun CdcEidEmblem(size: Dp, modifier: Modifier = Modifier) {
    val s = size.value
    Column(
        modifier = modifier
            .background(Color(0xFF005DAA))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((s * 0.27f).dp)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            BadgeText(
                text = "CDC",
                color = Color(0xFF005DAA),
                dpSize = s * 0.17f,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            BadgeText(
                text = "EID",
                color = Color.White,
                dpSize = s * 0.31f,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((s * 0.09f).dp)
                    .background(Color(0xFF22C55E))
                    .align(Alignment.BottomCenter)
            )
        }
    }
}

/** ECDC Eurosurveillance: EU navy with clean gold star arc above bold EuroS wordmark. */
@Composable
private fun EcdcEuroSurveillanceEmblem(size: Dp, modifier: Modifier = Modifier) {
    val s = size.value
    Box(
        modifier = modifier
            .background(Color(0xFF003399))
            .border(1.dp, Color(0xFFFFCC00).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height((s * 0.34f).dp)
                .align(Alignment.TopCenter)
        ) {
            val cx = this.size.width / 2f
            val cy = this.size.height * 1.15f
            val radius = this.size.width * 0.36f
            val starRadius = (this.size.width * 0.036f).coerceAtLeast(1.3f)
            val count = 7
            for (i in 0 until count) {
                val angle = PI + (PI * (i + 0.5) / count)
                val x = cx + (radius * cos(angle)).toFloat()
                val y = cy + (radius * sin(angle)).toFloat()
                drawCircle(color = Color(0xFFFFCC00), radius = starRadius, center = Offset(x, y))
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = (s * 0.28f).dp, bottom = (s * 0.06f).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BadgeText(
                text = "EuroS",
                color = Color.White,
                dpSize = s * 0.24f,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height((s * 0.03f).dp))
            BadgeText(
                text = "ECDC",
                color = Color(0xFFFFCC00),
                dpSize = s * 0.13f,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            )
        }
    }
}

/** PLOS Pathogens / NTD: crisp white card with PLOS vibrant left stripe + dark PLOS + specialty code. */
@Composable
private fun PlosEmblem(
    subCode: String,
    stripeTop: Color,
    stripeBottom: Color,
    subColor: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val s = size.value
    Row(
        modifier = modifier
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .width((s * 0.16f).dp)
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(stripeTop, stripeBottom)))
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BadgeText(
                text = "PLOS",
                color = Color(0xFF111827),
                dpSize = s * 0.23f,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.2.sp
            )
            Spacer(modifier = Modifier.height((s * 0.04f).dp))
            BadgeText(
                text = subCode,
                color = subColor,
                dpSize = s * 0.165f,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp
            )
        }
    }
}

/** BMC Infectious Diseases: BMC deep navy with signature cyan left stripe + white BMC / cyan INF DIS. */
@Composable
private fun BmcEmblem(size: Dp, modifier: Modifier = Modifier) {
    val s = size.value
    Row(
        modifier = modifier
            .background(Color(0xFF002D5A))
            .border(1.dp, Color(0xFF009FE3).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .width((s * 0.15f).dp)
                .fillMaxHeight()
                .background(Color(0xFF009FE3))
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BadgeText(
                text = "BMC",
                color = Color.White,
                dpSize = s * 0.245f,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.3.sp
            )
            Spacer(modifier = Modifier.height((s * 0.04f).dp))
            BadgeText(
                text = "INF DIS",
                color = Color(0xFF38BDF8),
                dpSize = s * 0.125f,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.3.sp
            )
        }
    }
}

/** ASM Journals (CMR, JCM, mBio, AAC): deep journal color with ASM side accent + crisp sans code. */
@Composable
private fun AsmEmblem(
    code: String,
    primary: Color,
    accent: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val s = size.value
    Row(
        modifier = modifier
            .background(primary)
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .width((s * 0.12f).dp)
                .fillMaxHeight()
                .background(accent)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BadgeText(
                text = code,
                color = Color.White,
                dpSize = if (code.length >= 4) s * 0.22f else s * 0.26f,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height((s * 0.05f).dp))
            BadgeText(
                text = "ASM",
                color = accent,
                dpSize = s * 0.135f,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            )
        }
    }
}

/** Oxford Academic / IDSA / BSAC (CID, JID, OFID, JAC): Oxford navy/forest with top rule + serif code. */
@Composable
private fun OxfordAcademicEmblem(
    code: String,
    subTag: String,
    primary: Color,
    accent: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val s = size.value
    Box(
        modifier = modifier
            .background(primary)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((s * 0.10f).dp)
                .background(accent)
                .align(Alignment.TopCenter)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = (s * 0.12f).dp, bottom = (s * 0.06f).dp, start = 2.dp, end = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BadgeText(
                text = code,
                color = Color.White,
                dpSize = if (code.length >= 4) s * 0.235f else s * 0.28f,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Serif,
                letterSpacing = 0.3.sp
            )
            Spacer(modifier = Modifier.height((s * 0.05f).dp))
            BadgeText(
                text = subTag,
                color = accent,
                dpSize = s * 0.13f,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            )
        }
    }
}

/** CMI (ESCMID): deep teal with mint side stripe and crisp white geometric code. */
@Composable
private fun LeftStripeEmblem(
    code: String,
    subtitle: String,
    primary: Color,
    stripe: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val s = size.value
    Row(
        modifier = modifier
            .background(primary)
            .border(1.dp, stripe.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .width((s * 0.13f).dp)
                .fillMaxHeight()
                .background(stripe)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BadgeText(
                text = code,
                color = Color.White,
                dpSize = s * 0.27f,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height((s * 0.05f).dp))
            BadgeText(
                text = subtitle,
                color = stripe,
                dpSize = s * 0.115f,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.3.sp
            )
        }
    }
}

/** IJID (ISID): crisp top society band + bold journal code. */
@Composable
private fun TopBandEmblem(
    code: String,
    topLabel: String,
    primary: Color,
    bandColor: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val s = size.value
    Column(
        modifier = modifier
            .background(primary)
            .border(1.dp, bandColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((s * 0.27f).dp)
                .background(bandColor),
            contentAlignment = Alignment.Center
        ) {
            BadgeText(
                text = topLabel,
                color = Color(0xFF042638),
                dpSize = s * 0.155f,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            BadgeText(
                text = code,
                color = Color.White,
                dpSize = s * 0.28f,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.3.sp
            )
        }
    }
}

@Composable
private fun DefaultJournalEmblem(
    journal: ScientificJournal?,
    fallbackTitle: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val s = size.value
    val primary = Color(journal?.primaryColorHex ?: 0xFF1E293B)
    val accent = Color(journal?.accentColorHex ?: 0xFF34D399)
    val code = journal?.shortCode ?: fallbackTitle.split(" ")
        .filter { it.isNotBlank() && it[0].isLetter() }
        .take(3)
        .joinToString("") { it[0].uppercase() }
        .ifBlank { "ID" }

    Box(
        modifier = modifier
            .background(primary)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((s * 0.10f).dp)
                .background(accent)
                .align(Alignment.TopCenter)
        )
        BadgeText(
            text = code,
            color = Color.White,
            dpSize = if (code.length >= 4) s * 0.22f else s * 0.27f,
            fontWeight = FontWeight.Black
        )
    }
}
