package com.contagious.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contagious.app.model.Article
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.FeedEngine
import com.contagious.app.ui.theme.ContagiousColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArticleCard(
    article: Article,
    onOpenFullText: (Article) -> Unit,
    onRemove: (Article) -> Unit,
    onScrollToTop: () -> Unit,
    onSave: ((Article) -> Unit)? = null,
    onReturnToFeed: ((Article) -> Unit)? = null,
    onOpenAuthorProfile: ((Article) -> Unit)? = null,
    onOpenCitations: ((Article) -> Unit)? = null,
    onShare: ((Article) -> Unit)? = null,
    fontScale: Float = FeedConfig.DEFAULT_FONT_SCALE,
    canScrollToTop: Boolean = true,
    hasNewArticlesAbove: Boolean = false,
    modifier: Modifier = Modifier
) {
    val journal = ContagiousCatalog.journalById(article.journalId)
    var expanded by rememberSaveable(article.id) { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ContagiousColors.Surface),
        border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header row: Journal logo + name + Impact Factor + publish date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                JournalLogoBadge(
                    journal = journal,
                    fallbackTitle = article.journalName,
                    size = 46.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = article.journalName,
                            color = ContagiousColors.TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        val pubType = article.publicationType?.trim()?.takeIf { it.isNotEmpty() } ?: "ARTICLE"
                        val (badgeBg, badgeFg) = evidenceBadgeColors(pubType)
                        Surface(
                            color = badgeBg,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = pubType,
                                color = badgeFg,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Impact Factor pill
                        Surface(
                            color = ContagiousColors.TeaGoldSurface,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, ContagiousColors.TeaGold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = String.format(Locale.US, "IF %.1f", article.impactFactor),
                                color = ContagiousColors.TeaGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }

                        if (article.isOpenAccess) {
                            Surface(
                                color = Color(0xFF0A3A2B),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "OPEN ACCESS",
                                    color = ContagiousColors.Emerald,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = ContagiousColors.TextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = FeedEngine.formatRelativeAge(article.publishedDateIso)
                                    .takeIf { it != article.publishedDateIso && it.isNotBlank() }
                                    ?.let { "${article.publishedDateIso} · $it" }
                                    ?: article.publishedDateIso,
                                color = ContagiousColors.TextMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Article Title
            Text(
                text = article.title,
                color = ContagiousColors.TextPrimary,
                fontSize = (16.5f * fontScale).sp,
                lineHeight = (22f * fontScale).sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            // First Author (linked to public researcher profile) + h-index + tappable Citations badge
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AuthorBadgeGroup(
                    label = "First author: ",
                    authorName = article.firstAuthor,
                    countryCode = article.firstAuthorCountryCode,
                    hIndex = article.firstAuthorHIndex,
                    fontScale = fontScale,
                    onClick = onOpenAuthorProfile?.let { cb -> { cb(article) } }
                )

                if (article.citedByCount > 0) {
                    Surface(
                        color = ContagiousColors.TeaGoldSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ContagiousColors.TeaGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = onOpenCitations != null) {
                                onOpenCitations?.invoke(article)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatQuote,
                                contentDescription = "View citing articles",
                                tint = ContagiousColors.TeaGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Cited by ${formatCompactCount(article.citedByCount)}",
                                color = ContagiousColors.TeaGold,
                                fontSize = (11.5f * fontScale).sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (onOpenCitations != null) TextDecoration.Underline else TextDecoration.None
                            )
                        }
                    }
                }
            }

            // Optional 1-line Semantic Scholar TL;DR callout (shown when distinct from Summary: fallback)
            val tldrText = article.tldr?.trim()?.takeIf { it.isNotEmpty() }
            val hasRealAbstract = article.description.isNotBlank() && !article.description.trimStart().startsWith("Recently published in ")
            val isTldrDuplicatedInDescription = hasRealAbstract && article.description.trimStart().startsWith("Summary:")
            if (tldrText != null && !isTldrDuplicatedInDescription) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = Color(0xFF0A2620),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ContagiousColors.Emerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = buildAnnotatedString {
                            pushStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = ContagiousColors.Emerald))
                            append("TL;DR: ")
                            pop()
                            append(tldrText)
                        },
                        color = ContagiousColors.TextPrimary,
                        fontSize = (12.8f * fontScale).sp,
                        lineHeight = (18.5f * fontScale).sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            // Description / Abstract with bold section titles (or author keywords fallback)
            val displayDescription = when {
                hasRealAbstract -> article.description
                article.keywords.isNotEmpty() -> "Keywords: ${article.keywords.joinToString(" · ")}"
                else -> ""
            }
            if (displayDescription.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                val formattedDescription: AnnotatedString = remember(displayDescription) {
                    buildFormattedAbstract(displayDescription)
                }
                Text(
                    text = formattedDescription,
                    color = ContagiousColors.TextSecondary,
                    fontSize = (13.5f * fontScale).sp,
                    lineHeight = (20f * fontScale).sp,
                    maxLines = if (expanded) Int.MAX_VALUE else 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { expanded = !expanded }
                )
                if (displayDescription.length > 210) {
                    Text(
                        text = if (expanded) "Show less" else "Read full summary",
                        color = ContagiousColors.Emerald,
                        fontSize = (12f * fontScale).sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clickable { expanded = !expanded }
                    )
                }
            }

            // Category badges
            if (article.categoryIds.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    article.categoryIds.take(4).forEach { catId ->
                        val catName = ContagiousCatalog.categoryById(catId)?.shortName ?: catId
                        Surface(
                            color = ContagiousColors.SurfaceElevated,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder)
                        ) {
                            Text(
                                text = catName,
                                color = ContagiousColors.TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action row: Full Text + Save/To Feed + Remove + Share + Back to Top
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onOpenFullText(article) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ContagiousColors.Emerald,
                        contentColor = Color(0xFF04261B)
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Full Text",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (onSave != null) {
                    OutlinedButton(
                        onClick = { onSave(article) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ContagiousColors.Sky.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF0C2A3E),
                            contentColor = ContagiousColors.Sky
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Save",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (onReturnToFeed != null) {
                    OutlinedButton(
                        onClick = { onReturnToFeed(article) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ContagiousColors.Sky.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF0C2A3E),
                            contentColor = ContagiousColors.Sky
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "To Feed",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                OutlinedButton(
                    onClick = { onRemove(article) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ContagiousColors.Crimson.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ContagiousColors.CrimsonSoft.copy(alpha = 0.45f),
                        contentColor = Color(0xFFFDA4AF)
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Remove",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (onShare != null) {
                    OutlinedIconButton(
                        onClick = { onShare(article) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder),
                        colors = IconButtonDefaults.outlinedIconButtonColors(
                            containerColor = ContagiousColors.SurfaceElevated,
                            contentColor = ContagiousColors.TextSecondary
                        ),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share article",
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                // Compact utility action: Return to top of list (Material 3 40dp visual / 48dp touch target)
                Box(modifier = Modifier.size(40.dp)) {
                    OutlinedIconButton(
                        onClick = onScrollToTop,
                        enabled = canScrollToTop,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                hasNewArticlesAbove && canScrollToTop -> ContagiousColors.Emerald
                                canScrollToTop -> ContagiousColors.SurfaceBorder
                                else -> ContagiousColors.SurfaceBorder.copy(alpha = 0.45f)
                            }
                        ),
                        colors = IconButtonDefaults.outlinedIconButtonColors(
                            containerColor = if (hasNewArticlesAbove && canScrollToTop) {
                                Color(0xFF0A3A2B)
                            } else {
                                ContagiousColors.SurfaceElevated
                            },
                            contentColor = if (hasNewArticlesAbove && canScrollToTop) {
                                ContagiousColors.Emerald
                            } else {
                                ContagiousColors.TextSecondary
                            },
                            disabledContainerColor = ContagiousColors.SurfaceElevated.copy(alpha = 0.4f),
                            disabledContentColor = ContagiousColors.TextMuted.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerticalAlignTop,
                            contentDescription = if (hasNewArticlesAbove) {
                                "New articles above — return to top of feed"
                            } else {
                                "Return to top of feed"
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (hasNewArticlesAbove && canScrollToTop) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 2.dp, y = (-2).dp)
                                .size(8.dp)
                                .background(ContagiousColors.Emerald, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthorBadgeGroup(
    label: String,
    authorName: String,
    countryCode: String?,
    hIndex: Int?,
    fontScale: Float,
    onClick: (() -> Unit)?
) {
    Surface(
        color = ContagiousColors.SurfaceElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            1.dp,
            if (onClick != null) {
                ContagiousColors.Sky.copy(alpha = 0.4f)
            } else {
                ContagiousColors.SurfaceBorder
            }
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = onClick != null) {
                onClick?.invoke()
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            val flagBrush = remember(countryCode) {
                CountryFlagColors.paletteFor(countryCode)?.toBrush()
            }
            if (flagBrush != null) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = countryCode,
                    tint = Color.White,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawRect(brush = flagBrush, blendMode = BlendMode.SrcIn)
                        }
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = ContagiousColors.Sky,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                color = ContagiousColors.TextMuted,
                fontSize = (12f * fontScale).sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = authorName,
                color = if (onClick != null) ContagiousColors.Sky else ContagiousColors.TextSecondary,
                fontSize = (12f * fontScale).sp,
                fontWeight = FontWeight.SemiBold,
                textDecoration = if (onClick != null) TextDecoration.Underline else TextDecoration.None,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (onClick != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open researcher profile",
                    tint = ContagiousColors.Sky,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }

    hIndex?.takeIf { it > 0 }?.let { idx ->
        Surface(
            color = Color(0xFF0A3A2B),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, ContagiousColors.Emerald.copy(alpha = 0.45f))
        ) {
            Text(
                text = "h-index $idx",
                color = ContagiousColors.Emerald,
                fontSize = (11.5f * fontScale).sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

fun buildFormattedAbstract(text: String): AnnotatedString {
    val ranges = FeedEngine.findAbstractSectionRanges(text)
    if (ranges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        ranges.forEach { range ->
            addStyle(
                style = SpanStyle(
                    fontWeight = FontWeight.Bold,
                    color = ContagiousColors.TextPrimary
                ),
                start = range.first,
                end = range.last + 1
            )
        }
    }
}

private fun evidenceBadgeColors(pubType: String): Pair<Color, Color> = when (pubType) {
    "META", "SYS REV" -> Color(0xFF2B1D4A) to Color(0xFFC4B5FD)
    "RCT" -> Color(0xFF0A3A2B) to ContagiousColors.Emerald
    "GUIDE" -> ContagiousColors.TeaGoldSurface to ContagiousColors.TeaGold
    "TRIAL" -> Color(0xFF0C2A3E) to ContagiousColors.Sky
    "OBS STUDY", "COMP STUDY", "EVAL" -> Color(0xFF13333D) to Color(0xFF5EEAD4)
    "REVIEW" -> Color(0xFF1E294B) to Color(0xFF93C5FD)
    "CASE" -> Color(0xFF2D2516) to Color(0xFFFCD34D)
    "ERRATUM", "RETRACTION" -> ContagiousColors.CrimsonSoft.copy(alpha = 0.65f) to Color(0xFFFDA4AF)
    "EDITORIAL", "LETTER", "NEWS", "BRIEF" -> Color(0xFF242938) to Color(0xFFCBD5E1)
    else -> ContagiousColors.SurfaceElevated to ContagiousColors.TextMuted
}

private fun formatCompactCount(count: Int): String = when {
    count >= 1000 -> String.format(Locale.US, "%.1fk", count / 1000.0)
    else -> count.toString()
}
