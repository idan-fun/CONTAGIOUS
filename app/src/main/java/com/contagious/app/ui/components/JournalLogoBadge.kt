package com.contagious.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contagious.app.model.ScientificJournal

/**
 * Editorial journal cover emblem rendered crisply for every journal in the catalog.
 * Styled like a mini scientific journal masthead with publisher band and distinctive palette.
 */
@Composable
fun JournalLogoBadge(
    journal: ScientificJournal?,
    fallbackTitle: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val primary = Color(journal?.primaryColorHex ?: 0xFF1E3A5F)
    val accent = Color(journal?.accentColorHex ?: 0xFF34D399)
    val onPrimary = Color(journal?.textColorHex ?: 0xFFFFFFFF)
    val code = journal?.shortCode ?: fallbackTitle.take(4).uppercase()
    val subtitle = journal?.mastheadSubtitle ?: "JOURNAL"

    val useSerif = journal?.id in setOf("lancet", "nejm", "jama", "lancet_id", "lancet_microbe", "jid", "cid")
    val codeFontSize = when {
        code.length >= 6 -> (size.value * 0.21f).sp
        code.length == 5 -> (size.value * 0.23f).sp
        code.length == 4 -> (size.value * 0.27f).sp
        else -> (size.value * 0.30f).sp
    }
    val subFontSize = (size.value * 0.125f).coerceAtLeast(5.5f).sp
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(primary, primary.copy(alpha = 0.85f))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.65f), shape)
    ) {
        // Top publisher masthead stripe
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
                fontSize = codeFontSize,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = if (useSerif) FontFamily.Serif else FontFamily.SansSerif,
                letterSpacing = (-0.4).sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
            Text(
                text = subtitle,
                color = onPrimary.copy(alpha = 0.82f),
                fontSize = subFontSize,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                lineHeight = (size.value * 0.14f).sp
            )
        }
    }
}
