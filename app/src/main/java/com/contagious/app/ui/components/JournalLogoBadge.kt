package com.contagious.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contagious.app.model.ScientificJournal
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Publisher-authentic mini masthead emblems modeled after each journal's real-world visual
 * identity (Lancet, NEJM, JAMA, Nature, Cell Press, PLOS, Oxford/IDSA, CDC, ECDC, ASM, BMC).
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
            eyebrow = "THE",
            wordmark = "LANCET",
            primary = Color(0xFF00539B),
            accent = Color(0xFFE35205),
            size = size,
            modifier = baseModifier
        )
        "lancet_id" -> LancetEmblem(
            eyebrow = "THE LANCET",
            wordmark = "Infect Dis",
            primary = Color(0xFF7A1C1C),
            accent = Color(0xFFF59E0B),
            size = size,
            modifier = baseModifier,
            inverted = true
        )
        "lancet_microbe" -> LancetEmblem(
            eyebrow = "THE LANCET",
            wordmark = "Microbe",
            primary = Color(0xFF006B4F),
            accent = Color(0xFF34D399),
            size = size,
            modifier = baseModifier,
            inverted = true
        )
        "nejm" -> NejmEmblem(size = size, modifier = baseModifier)
        "jama" -> JamaEmblem(size = size, modifier = baseModifier)
        "nat_med" -> NaturePortfolioEmblem(
            subTitle = "medicine",
            bandColor = Color(0xFFE11D48),
            bgColor = Color(0xFF151922),
            size = size,
            modifier = baseModifier
        )
        "nat_micro" -> NaturePortfolioEmblem(
            subTitle = "micro",
            bandColor = Color(0xFF0D9488),
            bgColor = Color(0xFF122638),
            size = size,
            modifier = baseModifier
        )
        "cell_host_microbe" -> CellPressEmblem(size = size, modifier = baseModifier)
        "eid" -> CdcEidEmblem(size = size, modifier = baseModifier)
        "eurosurveillance" -> EcdcEuroSurveillanceEmblem(size = size, modifier = baseModifier)
        "plos_pathogens" -> PlosEmblem(
            subCode = "PATH",
            stripeColor = Color(0xFF5B21B6),
            accentColor = Color(0xFFDB2777),
            size = size,
            modifier = baseModifier
        )
        "plos_ntd" -> PlosEmblem(
            subCode = "NTD",
            stripeColor = Color(0xFF6D28D9),
            accentColor = Color(0xFF9333EA),
            size = size,
            modifier = baseModifier
        )
        "bmc_id" -> BmcEmblem(size = size, modifier = baseModifier)
        "cmr", "jcm", "mbio", "aac" -> AsmEmblem(
            code = journal?.shortCode ?: fallbackTitle.take(3).uppercase(),
            primary = Color(journal?.primaryColorHex ?: 0xFF1D4ED8),
            accent = Color(journal?.accentColorHex ?: 0xFF93C5FD),
            isOpen = journal?.isOpenAccess == true,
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
        "ijid" -> TopWhiteBandEmblem(
            code = "IJID",
            subtitle = "ISID",
            primary = Color(0xFF155E75),
            accent = Color(0xFF38BDF8),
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

/** White cover with Lancet-style navy/specialty frame and double rule (or inverted specialty). */
@Composable
private fun LancetEmblem(
    eyebrow: String,
    wordmark: String,
    primary: Color,
    accent: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    inverted: Boolean = false
) {
    val bg = if (inverted) primary else Color(0xFFFDFDFD)
    val fg = if (inverted) Color.White else primary
    val borderColor = if (inverted) accent.copy(alpha = 0.7f) else primary

    Box(
        modifier = modifier
            .background(bg)
            .border(width = (size.value * 0.055f).dp.coerceAtLeast(1.5.dp), color = borderColor, shape = RoundedCornerShape(10.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = eyebrow,
                color = if (inverted) Color.White.copy(alpha = 0.85f) else primary.copy(alpha = 0.85f),
                fontSize = (size.value * 0.11f).coerceAtLeast(5.sp).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
            Spacer(modifier = Modifier.height(1.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(1.5.dp)
                    .background(accent)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = wordmark,
                color = fg,
                fontSize = when {
                    wordmark.length >= 9 -> (size.value * 0.16f).sp
                    wordmark.length >= 7 -> (size.value * 0.18f).sp
                    else -> (size.value * 0.21f).sp
                },
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Serif,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
            Spacer(modifier = Modifier.height(1.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(1.dp)
                    .background(accent.copy(alpha = 0.7f))
            )
        }
    }
}

/** Iconic NEJM cream/parchment masthead with crimson double rules and serif wordmark. */
@Composable
private fun NejmEmblem(size: Dp, modifier: Modifier = Modifier) {
    val crimson = Color(0xFF8C1D40)
    val parchment = Color(0xFFFAF6EE)
    Box(
        modifier = modifier
            .background(parchment)
            .border(1.dp, crimson.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(modifier = Modifier.fillMaxWidth(0.84f).height(2.dp).background(crimson))
            Spacer(modifier = Modifier.height(1.5.dp))
            Box(modifier = Modifier.fillMaxWidth(0.84f).height(0.8.dp).background(crimson.copy(alpha = 0.7f)))
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "NEJM",
                color = crimson,
                fontSize = (size.value * 0.28f).sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Serif,
                letterSpacing = 0.3.sp,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(1.5.dp))
            Box(modifier = Modifier.fillMaxWidth(0.84f).height(0.8.dp).background(crimson.copy(alpha = 0.7f)))
            Spacer(modifier = Modifier.height(1.5.dp))
            Box(modifier = Modifier.fillMaxWidth(0.84f).height(2.dp).background(crimson))
        }
    }
}

/** Bold JAMA white masthead with heavy dark top rule and AMA crimson bottom bar. */
@Composable
private fun JamaEmblem(size: Dp, modifier: Modifier = Modifier) {
    val ink = Color(0xFF141C2B)
    val red = Color(0xFFC8102E)
    Box(
        modifier = modifier
            .background(Color.White)
            .border(1.dp, Color(0xFFD1D5DB), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((size.value * 0.14f).dp)
                .background(ink)
                .align(Alignment.TopCenter)
        )
        Text(
            text = "JAMA",
            color = ink,
            fontSize = (size.value * 0.30f).sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Serif,
            letterSpacing = (-0.5).sp,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.align(Alignment.Center)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((size.value * 0.14f).dp)
                .background(red)
                .align(Alignment.BottomCenter)
        )
    }
}

/** Nature Portfolio masthead: colored top banner with lowercase serif "nature" + subtitle. */
@Composable
private fun NaturePortfolioEmblem(
    subTitle: String,
    bandColor: Color,
    bgColor: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(bgColor)
            .border(1.dp, bandColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.46f)
                    .background(bandColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "nature",
                    color = Color.White,
                    fontSize = (size.value * 0.22f).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = (-0.3).sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.54f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = subTitle,
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = (size.value * 0.18f).sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

/** Cell Press cover style: blue spine + clean white cover + bold blue acronym. */
@Composable
private fun CellPressEmblem(size: Dp, modifier: Modifier = Modifier) {
    val cellBlue = Color(0xFF005A8D)
    Box(
        modifier = modifier
            .background(Color.White)
            .border(1.dp, cellBlue.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width((size.value * 0.18f).dp)
                .background(cellBlue)
                .align(Alignment.CenterStart)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = (size.value * 0.18f).dp, end = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Cell",
                color = cellBlue.copy(alpha = 0.85f),
                fontSize = (size.value * 0.15f).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif,
                maxLines = 1
            )
            Text(
                text = "H&M",
                color = cellBlue,
                fontSize = (size.value * 0.25f).sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif,
                letterSpacing = (-0.4).sp,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/** CDC Emerging Infectious Diseases emblem. */
@Composable
private fun CdcEidEmblem(size: Dp, modifier: Modifier = Modifier) {
    val cdcBlue = Color(0xFF005EAA)
    val deepNavy = Color(0xFF073156)
    Box(
        modifier = modifier
            .background(Brush.verticalGradient(listOf(cdcBlue, deepNavy)))
            .border(1.2.dp, Color(0xFF93C5FD).copy(alpha = 0.7f), RoundedCornerShape(10.dp))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.16f))
                    .padding(vertical = 1.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "CDC",
                    color = Color.White,
                    fontSize = (size.value * 0.14f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    maxLines = 1
                )
            }
            Text(
                text = "EID",
                color = Color.White,
                fontSize = (size.value * 0.34f).sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.2.sp,
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((size.value * 0.10f).dp)
                    .background(Color(0xFF22C55E))
            )
        }
    }
}

/** ECDC Eurosurveillance emblem with EU-inspired ring of gold stars/dots. */
@Composable
private fun EcdcEuroSurveillanceEmblem(size: Dp, modifier: Modifier = Modifier) {
    val euBlue = Color(0xFF003399)
    val euGold = Color(0xFFFFCC00)
    Box(
        modifier = modifier
            .background(euBlue)
            .border(1.dp, euGold.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension * 0.39f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val dotRadius = this.size.minDimension * 0.032f
            for (i in 0 until 12) {
                val angle = (i * 30.0) * PI / 180.0
                drawCircle(
                    color = euGold.copy(alpha = 0.9f),
                    radius = dotRadius,
                    center = Offset(
                        x = center.x + (radius * cos(angle)).toFloat(),
                        y = center.y + (radius * sin(angle)).toFloat()
                    )
                )
            }
        }
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "ES",
                color = Color.White,
                fontSize = (size.value * 0.28f).sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            Text(
                text = "ECDC",
                color = euGold,
                fontSize = (size.value * 0.11f).coerceAtLeast(5.sp).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

/** PLOS minimalist white masthead with vibrant vertical color bar. */
@Composable
private fun PlosEmblem(
    subCode: String,
    stripeColor: Color,
    accentColor: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color.White)
            .border(1.dp, stripeColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width((size.value * 0.16f).dp)
                .align(Alignment.CenterStart)
        ) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f).background(stripeColor))
            Box(modifier = Modifier.fillMaxWidth().weight(0.55f).background(accentColor))
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = (size.value * 0.16f).dp, end = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "PLOS",
                color = stripeColor,
                fontSize = (size.value * 0.19f).sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.3.sp,
                maxLines = 1
            )
            Text(
                text = subCode,
                color = Color(0xFF1F2937),
                fontSize = (size.value * 0.17f).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

/** BMC (BioMed Central) white cover with signature blue header bar. */
@Composable
private fun BmcEmblem(size: Dp, modifier: Modifier = Modifier) {
    val bmcBlue = Color(0xFF0065A4)
    Box(
        modifier = modifier
            .background(Color.White)
            .border(1.dp, bmcBlue.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.45f)
                    .background(bmcBlue),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "BMC",
                    color = Color.White,
                    fontSize = (size.value * 0.23f).sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.4.sp,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.55f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Infect Dis",
                    color = bmcBlue,
                    fontSize = (size.value * 0.16f).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

/** ASM Journals emblem with crisp diagonal corner accent triangle. */
@Composable
private fun AsmEmblem(
    code: String,
    primary: Color,
    accent: Color,
    isOpen: Boolean,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(primary)
            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                moveTo(w * 0.52f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.48f)
                close()
            }
            drawPath(path = path, color = accent)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (isOpen) "ASM OA" else "ASM",
                color = accent,
                fontSize = (size.value * 0.12f).coerceAtLeast(5.5f).sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp,
                maxLines = 1
            )
            Text(
                text = code,
                color = Color.White,
                fontSize = when {
                    code.length >= 4 -> (size.value * 0.27f).sp
                    else -> (size.value * 0.31f).sp
                },
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.3).sp,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/** Oxford Univ. Press / IDSA / BSAC classic double-framed serif emblem. */
@Composable
private fun OxfordAcademicEmblem(
    code: String,
    subTag: String,
    primary: Color,
    accent: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val outerShape = RoundedCornerShape(10.dp)
    val innerShape = RoundedCornerShape(7.dp)
    Box(
        modifier = modifier
            .background(primary)
            .border(1.dp, accent.copy(alpha = 0.7f), outerShape)
            .padding(2.5.dp)
            .border(0.75.dp, Color.White.copy(alpha = 0.45f), innerShape),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = code,
                color = Color.White,
                fontSize = when {
                    code.length >= 4 -> (size.value * 0.24f).sp
                    else -> (size.value * 0.29f).sp
                },
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                letterSpacing = 0.2.sp,
                maxLines = 1,
                softWrap = false
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(1.dp)
                    .background(accent)
            )
            Text(
                text = subTag,
                color = accent,
                fontSize = (size.value * 0.12f).coerceAtLeast(5.sp).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LeftStripeEmblem(
    code: String,
    subtitle: String,
    primary: Color,
    stripe: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(primary)
            .border(1.dp, stripe.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width((size.value * 0.14f).dp)
                .background(stripe)
                .align(Alignment.CenterStart)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = (size.value * 0.14f).dp, end = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = code,
                color = Color.White,
                fontSize = (size.value * 0.29f).sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = subtitle,
                color = stripe,
                fontSize = (size.value * 0.12f).coerceAtLeast(5.sp).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TopWhiteBandEmblem(
    code: String,
    subtitle: String,
    primary: Color,
    accent: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(primary)
            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.32f)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = subtitle,
                    color = primary,
                    fontSize = (size.value * 0.13f).sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.68f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = code,
                    color = Color.White,
                    fontSize = (size.value * 0.28f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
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
    val primary = Color(journal?.primaryColorHex ?: 0xFF1E3A5F)
    val accent = Color(journal?.accentColorHex ?: 0xFF34D399)
    val onPrimary = Color(journal?.textColorHex ?: 0xFFFFFFFF)
    val code = journal?.shortCode ?: fallbackTitle.take(4).uppercase()
    val subtitle = journal?.mastheadSubtitle ?: "JOURNAL"

    Box(
        modifier = modifier
            .background(Brush.verticalGradient(listOf(primary, primary.copy(alpha = 0.85f))))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((size.value * 0.14f).dp)
                .background(accent)
                .align(Alignment.TopCenter)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(top = (size.value * 0.10f).dp, start = 2.dp, end = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = code,
                color = onPrimary,
                fontSize = (size.value * 0.26f).sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
            Text(
                text = subtitle,
                color = onPrimary.copy(alpha = 0.82f),
                fontSize = (size.value * 0.125f).coerceAtLeast(5.5f).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}
