package com.contagious.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contagious.app.model.AiPickEntry
import com.contagious.app.model.Article
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.FeedEngine
import com.contagious.app.ui.theme.ContagiousColors
import com.contagious.app.ui.theme.DarkContagiousPalette
import java.util.Locale
import kotlin.math.abs

internal const val SWIPE_POSITIONAL_THRESHOLD_FRACTION = 0.55f
internal const val SWIPE_MIN_COMMIT_FRACTION = 0.45f

/**
 * Returns true only when the card has been deliberately dragged across at least
 * [minCommitFraction] of its width. This guards against Material 3 [SwipeToDismissBox]'s
 * low built-in fling velocity threshold (125 dp/s), which otherwise commits accidental
 * diagonal vertical scroll gestures after only a few millimeters of horizontal movement.
 */
internal fun shouldCommitCardSwipe(
    draggedOffsetPx: Float,
    cardWidthPx: Int,
    minCommitFraction: Float = SWIPE_MIN_COMMIT_FRACTION
): Boolean {
    if (cardWidthPx <= 0 || !draggedOffsetPx.isFinite()) return false
    return abs(draggedOffsetPx) / cardWidthPx.toFloat() >= minCommitFraction
}

@OptIn(ExperimentalMaterial3Api::class)
private class SwipeGestureTracker {
    var state: SwipeToDismissBoxState? = null
    var cardWidthPx: Int = 0
}

/**
 * Wraps [ArticleCard] in a Material 3 [SwipeToDismissBox] for deliberate one-thumb triage:
 * - Swipe right (≥ 45% of card width): Save (Feed) or Return to Feed (Saved)
 * - Swipe left (≥ 45% of card width): Remove
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableArticleCard(
    article: Article,
    onOpenFullText: (Article) -> Unit,
    onRemove: (Article) -> Unit,
    onSave: ((Article) -> Unit)? = null,
    onReturnToFeed: ((Article) -> Unit)? = null,
    onOpenAuthorProfile: ((Article) -> Unit)? = null,
    onOpenCitations: ((Article) -> Unit)? = null,
    onShare: ((Article) -> Unit)? = null,
    onFilterByJournal: ((String) -> Unit)? = null,
    onFilterByCategory: ((String) -> Unit)? = null,
    onFilterByPublicationType: ((String) -> Unit)? = null,
    activeJournalFilterId: String? = null,
    activeCategoryFilterId: String? = null,
    activePublicationTypeFilter: String? = null,
    matchedWatchlistKeywords: List<String> = emptyList(),
    onToggleWatchlistFilter: (() -> Unit)? = null,
    highlightSearchQuery: String = "",
    savedNote: String? = null,
    onEditNote: ((Article) -> Unit)? = null,
    aiPick: AiPickEntry? = null,
    showAiPickBadge: Boolean = true,
    onAiPickClick: (Article, AiPickEntry) -> Unit = { _, _ -> },
    fontScale: Float = FeedConfig.DEFAULT_FONT_SCALE,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val startAction = onSave ?: onReturnToFeed
    val isSaveAction = onSave != null
    val currentArticle by rememberUpdatedState(article)
    val currentStartAction by rememberUpdatedState(startAction)
    val currentOnRemove by rememberUpdatedState(onRemove)

    val tracker = remember { SwipeGestureTracker() }
    var cardWidthPx by remember { mutableIntStateOf(0) }

    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { totalDistance -> totalDistance * SWIPE_POSITIONAL_THRESHOLD_FRACTION },
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.Settled) {
                return@rememberSwipeToDismissBoxState true
            }
            val offsetPx = runCatching { tracker.state?.requireOffset() ?: 0f }.getOrDefault(0f)
            if (!shouldCommitCardSwipe(offsetPx, tracker.cardWidthPx)) {
                return@rememberSwipeToDismissBoxState false
            }
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    val action = currentStartAction
                    if (action != null) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        action(currentArticle)
                        true
                    } else {
                        false
                    }
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentOnRemove(currentArticle)
                    true
                }
                SwipeToDismissBoxValue.Settled -> true
            }
        }
    )
    tracker.state = dismissState

    val isSwipeArmed by remember(dismissState) {
        derivedStateOf {
            val offsetPx = runCatching { dismissState.requireOffset() }.getOrDefault(0f)
            shouldCommitCardSwipe(offsetPx, cardWidthPx)
        }
    }
    LaunchedEffect(isSwipeArmed) {
        if (isSwipeArmed) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = startAction != null,
        enableDismissFromEndToStart = true,
        modifier = modifier.onSizeChanged { size ->
            cardWidthPx = size.width
            tracker.cardWidthPx = size.width
        },
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val bgColor by animateColorAsState(
                targetValue = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> if (isSwipeArmed) {
                        ContagiousColors.SkyContainer
                    } else {
                        ContagiousColors.SkyContainer.copy(alpha = 0.42f)
                    }
                    SwipeToDismissBoxValue.EndToStart -> if (isSwipeArmed) {
                        ContagiousColors.CrimsonSoft
                    } else {
                        ContagiousColors.CrimsonSoft.copy(alpha = 0.42f)
                    }
                    SwipeToDismissBoxValue.Settled -> ContagiousColors.Canvas
                },
                label = "SwipeBackgroundColor"
            )
            val iconScale by animateFloatAsState(
                targetValue = if (isSwipeArmed) 1.15f else 0.92f,
                label = "SwipeIconScale"
            )
            val contentAlpha = if (isSwipeArmed) 1f else 0.65f
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bgColor)
                    .padding(horizontal = 22.dp),
                contentAlignment = alignment
            ) {
                when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isSaveAction) {
                                    Icons.Default.Bookmark
                                } else {
                                    Icons.AutoMirrored.Filled.Undo
                                },
                                contentDescription = null,
                                tint = ContagiousColors.Sky.copy(alpha = contentAlpha),
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(iconScale)
                            )
                            Text(
                                text = when {
                                    isSaveAction && isSwipeArmed -> "Release to save"
                                    isSaveAction -> "Save"
                                    isSwipeArmed -> "Release to return"
                                    else -> "Return to Feed"
                                },
                                color = ContagiousColors.Sky.copy(alpha = contentAlpha),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                    SwipeToDismissBoxValue.EndToStart -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isSwipeArmed) "Release to remove" else "Remove",
                                color = ContagiousColors.OnCrimsonSoft.copy(alpha = contentAlpha),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = ContagiousColors.OnCrimsonSoft.copy(alpha = contentAlpha),
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(iconScale)
                            )
                        }
                    }
                    SwipeToDismissBoxValue.Settled -> Unit
                }
            }
        }
    ) {
        ArticleCard(
            article = article,
            onOpenFullText = onOpenFullText,
            onRemove = onRemove,
            onSave = onSave,
            onReturnToFeed = onReturnToFeed,
            onOpenAuthorProfile = onOpenAuthorProfile,
            onOpenCitations = onOpenCitations,
            onShare = onShare,
            onFilterByJournal = onFilterByJournal,
            onFilterByCategory = onFilterByCategory,
            onFilterByPublicationType = onFilterByPublicationType,
            activeJournalFilterId = activeJournalFilterId,
            activeCategoryFilterId = activeCategoryFilterId,
            activePublicationTypeFilter = activePublicationTypeFilter,
            matchedWatchlistKeywords = matchedWatchlistKeywords,
            onToggleWatchlistFilter = onToggleWatchlistFilter,
            highlightSearchQuery = highlightSearchQuery,
            savedNote = savedNote,
            onEditNote = onEditNote,
            aiPick = aiPick,
            showAiPickBadge = showAiPickBadge,
            onAiPickClick = onAiPickClick,
            fontScale = fontScale
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArticleCard(
    article: Article,
    onOpenFullText: (Article) -> Unit,
    onRemove: (Article) -> Unit,
    onSave: ((Article) -> Unit)? = null,
    onReturnToFeed: ((Article) -> Unit)? = null,
    onOpenAuthorProfile: ((Article) -> Unit)? = null,
    onOpenCitations: ((Article) -> Unit)? = null,
    onShare: ((Article) -> Unit)? = null,
    onFilterByJournal: ((String) -> Unit)? = null,
    onFilterByCategory: ((String) -> Unit)? = null,
    onFilterByPublicationType: ((String) -> Unit)? = null,
    activeJournalFilterId: String? = null,
    activeCategoryFilterId: String? = null,
    activePublicationTypeFilter: String? = null,
    matchedWatchlistKeywords: List<String> = emptyList(),
    onToggleWatchlistFilter: (() -> Unit)? = null,
    highlightSearchQuery: String = "",
    savedNote: String? = null,
    onEditNote: ((Article) -> Unit)? = null,
    aiPick: AiPickEntry? = null,
    showAiPickBadge: Boolean = true,
    onAiPickClick: (Article, AiPickEntry) -> Unit = { _, _ -> },
    fontScale: Float = FeedConfig.DEFAULT_FONT_SCALE,
    modifier: Modifier = Modifier
) {
    val journal = ContagiousCatalog.journalById(article.journalId)
    val isDark = ContagiousColors.IsDark
    var expanded by rememberSaveable(article.id) { mutableStateOf(false) }
    val isJournalFiltered = activeJournalFilterId != null && activeJournalFilterId == article.journalId

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ContagiousColors.Surface),
        border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header row: Interactive Journal emblem + Journal name + High-signal study badge + IF / OA / compact date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .then(
                            if (onFilterByJournal != null) {
                                Modifier
                                    .semantics {
                                        contentDescription = "Filter feed by ${article.journalName}"
                                    }
                                    .clickable(role = Role.Button) {
                                        onFilterByJournal(article.journalId)
                                    }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    JournalLogoBadge(
                        journal = journal,
                        fallbackTitle = article.journalName,
                        size = 46.dp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = article.journalName,
                            color = if (isJournalFiltered) ContagiousColors.Emerald else ContagiousColors.TextPrimary,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (onFilterByJournal != null) {
                                        Modifier.clickable(role = Role.Button) {
                                            onFilterByJournal(article.journalId)
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                        val pubType = article.publicationType?.trim()
                        if (FeedEngine.isHighSignalPublicationType(pubType) && pubType != null) {
                            val (badgeBg, badgeFg) = evidenceBadgeColors(pubType, isDark)
                            val isPubTypeFiltered = activePublicationTypeFilter != null &&
                                activePublicationTypeFilter.equals(pubType, ignoreCase = true)
                            Surface(
                                color = if (isPubTypeFiltered) badgeFg else badgeBg,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(
                                    width = if (isPubTypeFiltered) 1.5.dp else 1.dp,
                                    color = if (isPubTypeFiltered) badgeFg else badgeFg.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(
                                        if (onFilterByPublicationType != null) {
                                            Modifier
                                                .semantics {
                                                    contentDescription = "Filter feed by study type $pubType"
                                                }
                                                .clickable(role = Role.Button) {
                                                    onFilterByPublicationType(pubType)
                                                }
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                Text(
                                    text = pubType,
                                    color = if (isPubTypeFiltered) {
                                        if (isDark) Color(0xFF0A0F14) else Color.White
                                    } else {
                                        badgeFg
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Impact Factor pill
                        Surface(
                            color = ContagiousColors.TeaGoldSurface,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, ContagiousColors.TeaGold.copy(alpha = 0.45f)),
                            modifier = Modifier.align(Alignment.CenterVertically)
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
                                color = ContagiousColors.EmeraldContainer,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.align(Alignment.CenterVertically)
                            ) {
                                Text(
                                    text = "OA",
                                    color = ContagiousColors.Emerald,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = ContagiousColors.TextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = FeedEngine.formatCompactDate(article.publishedDateIso),
                                color = ContagiousColors.TextMuted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Editorial serif Article Title (tapping also toggles abstract expansion)
            val cleanTitle = remember(article.title) {
                article.title
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace(Regex("</?(?:i|b|em|strong|sup|sub|u|span)\\b[^>]*>", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("\\s+"), " ")
                    .trim()
            }
            val searchTerms = remember(highlightSearchQuery) {
                val trimmed = highlightSearchQuery.trim()
                if (trimmed.length >= 2) listOf(trimmed) else emptyList()
            }
            val searchHighlightBg = ContagiousColors.EmeraldContainer
            val searchHighlightFg = ContagiousColors.Emerald
            val watchlistHighlightBg = ContagiousColors.TeaGoldSurface
            val watchlistHighlightFg = ContagiousColors.TeaGold

            val formattedTitle = remember(
                cleanTitle,
                searchTerms,
                matchedWatchlistKeywords,
                searchHighlightBg,
                searchHighlightFg,
                watchlistHighlightBg,
                watchlistHighlightFg
            ) {
                buildHighlightedText(
                    text = cleanTitle,
                    searchTerms = searchTerms,
                    watchlistTerms = matchedWatchlistKeywords,
                    searchBg = searchHighlightBg,
                    searchFg = searchHighlightFg,
                    watchlistBg = watchlistHighlightBg,
                    watchlistFg = watchlistHighlightFg
                )
            }
            Text(
                text = formattedTitle,
                color = ContagiousColors.TextPrimary,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = (17.5f * fontScale).sp,
                    lineHeight = (23.5f * fontScale).sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
            )

            Spacer(modifier = Modifier.height(9.dp))

            // First Author chip (opens in-app AuthorBottomSheet) + tappable Citations badge
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AuthorBadgeGroup(
                    authorName = article.firstAuthor,
                    countryCode = article.firstAuthorCountryCode,
                    fontScale = fontScale,
                    onClick = onOpenAuthorProfile?.let { cb -> { cb(article) } }
                )

                if (article.citedByCount > 0) {
                    Surface(
                        color = ContagiousColors.TeaGoldSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ContagiousColors.TeaGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                enabled = onOpenCitations != null,
                                role = Role.Button
                            ) {
                                onOpenCitations?.invoke(article)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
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
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (showAiPickBadge && aiPick != null) {
                    val pillBg = if (aiPick.isBreakthrough) {
                        ContagiousColors.EmeraldContainer
                    } else {
                        ContagiousColors.SkyContainer
                    }
                    val pillFg = if (aiPick.isBreakthrough) {
                        ContagiousColors.Emerald
                    } else {
                        ContagiousColors.Sky
                    }
                    val pillLabel = "${aiPick.tierLabel} · ${aiPick.score}"
                    Surface(
                        color = pillBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, pillFg.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .semantics {
                                contentDescription = "AI Pick: ${aiPick.tierLabel}, score ${aiPick.score} out of 100. Tap for details."
                            }
                            .clickable(role = Role.Button) {
                                onAiPickClick(article, aiPick)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = pillFg,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = pillLabel,
                                color = pillFg,
                                fontSize = (11.5f * fontScale).sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Optional 1-line Semantic Scholar TL;DR callout
            val tldrText = article.tldr?.trim()?.takeIf { it.isNotEmpty() }
            val hasRealAbstract = article.description.isNotBlank() && !article.description.trimStart().startsWith("Recently published in ")
            val isTldrDuplicatedInDescription = hasRealAbstract && article.description.trimStart().startsWith("Summary:")
            if (tldrText != null && !isTldrDuplicatedInDescription) {
                Spacer(modifier = Modifier.height(10.dp))
                val highlightedTldr = remember(
                    tldrText,
                    searchTerms,
                    matchedWatchlistKeywords,
                    searchHighlightBg,
                    searchHighlightFg,
                    watchlistHighlightBg,
                    watchlistHighlightFg
                ) {
                    buildHighlightedText(
                        text = tldrText,
                        searchTerms = searchTerms,
                        watchlistTerms = matchedWatchlistKeywords,
                        searchBg = searchHighlightBg,
                        searchFg = searchHighlightFg,
                        watchlistBg = watchlistHighlightBg,
                        watchlistFg = watchlistHighlightFg
                    )
                }
                Surface(
                    color = ContagiousColors.TldrSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ContagiousColors.Emerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = buildAnnotatedString {
                            pushStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = ContagiousColors.Emerald))
                            append("TL;DR: ")
                            pop()
                            append(highlightedTldr)
                        },
                        color = ContagiousColors.TextPrimary,
                        fontSize = (12.8f * fontScale).sp,
                        lineHeight = (18.5f * fontScale).sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            // Description / Abstract with bold section titles + search/watchlist highlights
            val displayDescription = when {
                hasRealAbstract -> article.description
                article.keywords.isNotEmpty() -> "Keywords: ${article.keywords.joinToString(" · ")}"
                else -> ""
            }
            if (displayDescription.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                val headingColor = ContagiousColors.TextPrimary
                val formattedDescription: AnnotatedString = remember(
                    displayDescription,
                    headingColor,
                    searchTerms,
                    matchedWatchlistKeywords,
                    searchHighlightBg,
                    searchHighlightFg,
                    watchlistHighlightBg,
                    watchlistHighlightFg
                ) {
                    buildFormattedAbstract(
                        text = displayDescription,
                        headingColor = headingColor,
                        searchTerms = searchTerms,
                        watchlistTerms = matchedWatchlistKeywords,
                        searchBg = searchHighlightBg,
                        searchFg = searchHighlightFg,
                        watchlistBg = watchlistHighlightBg,
                        watchlistFg = watchlistHighlightFg
                    )
                }
                Text(
                    text = formattedDescription,
                    color = ContagiousColors.TextSecondary,
                    fontSize = (13.5f * fontScale).sp,
                    lineHeight = (20.5f * fontScale).sp,
                    maxLines = if (expanded) Int.MAX_VALUE else 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded }
                )
                if (displayDescription.length > 210) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { expanded = !expanded }
                            .padding(vertical = 6.dp, horizontal = 2.dp)
                    ) {
                        Text(
                            text = if (expanded) "Show less" else "Read full summary",
                            color = ContagiousColors.Emerald,
                            fontSize = (12.5f * fontScale).sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Watchlist match highlights + Interactive Category chips
            if (matchedWatchlistKeywords.isNotEmpty() || article.categoryIds.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    matchedWatchlistKeywords.take(3).forEach { keyword ->
                        Surface(
                            color = ContagiousColors.TeaGoldSurface,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, ContagiousColors.TeaGold.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .then(
                                    if (onToggleWatchlistFilter != null) {
                                        Modifier.clickable(role = Role.Button, onClick = onToggleWatchlistFilter)
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = ContagiousColors.TeaGold,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = keyword,
                                    color = ContagiousColors.TeaGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    article.categoryIds.take(4).forEach { catId ->
                        val catName = ContagiousCatalog.categoryById(catId)?.shortName ?: catId
                        val isCatActive = activeCategoryFilterId != null && activeCategoryFilterId == catId
                        Surface(
                            color = if (isCatActive) ContagiousColors.EmeraldContainer else ContagiousColors.SurfaceElevated,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isCatActive) ContagiousColors.Emerald else ContagiousColors.SurfaceBorder
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .then(
                                    if (onFilterByCategory != null) {
                                        Modifier
                                            .semantics {
                                                contentDescription = if (isCatActive) {
                                                    "Clear $catName filter"
                                                } else {
                                                    "Filter feed by $catName"
                                                }
                                            }
                                            .clickable(role = Role.Button) {
                                                onFilterByCategory(catId)
                                            }
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Text(
                                text = catName,
                                color = if (isCatActive) ContagiousColors.Emerald else ContagiousColors.TextMuted,
                                fontSize = 11.sp,
                                fontWeight = if (isCatActive) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Saved tab personal 1-line note strip (tap to add or edit)
            if (onEditNote != null) {
                val cleanNote = savedNote?.trim()?.takeIf { it.isNotEmpty() }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = if (cleanNote != null) ContagiousColors.SkyContainer else ContagiousColors.SurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (cleanNote != null) ContagiousColors.Sky.copy(alpha = 0.45f) else ContagiousColors.SurfaceBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button) { onEditNote(article) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = if (cleanNote != null) "Edit note" else "Add note",
                            tint = if (cleanNote != null) ContagiousColors.Sky else ContagiousColors.TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        if (cleanNote != null) {
                            Text(
                                text = buildAnnotatedString {
                                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = ContagiousColors.Sky))
                                    append("Note: ")
                                    pop()
                                    append(cleanNote)
                                },
                                color = ContagiousColors.TextPrimary,
                                fontSize = (12.2f * fontScale).sp,
                                lineHeight = (17f * fontScale).sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Text(
                                text = "Add a quick note…",
                                color = ContagiousColors.TextMuted,
                                fontSize = (12f * fontScale).sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Streamlined Action row: Full Text + Save/To Feed + Share + Remove (no redundant per-card Back-to-Top)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onOpenFullText(article) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ContagiousColors.Emerald,
                        contentColor = ContagiousColors.OnEmerald
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Full Text",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (onSave != null) {
                    OutlinedButton(
                        onClick = { onSave(article) },
                        modifier = Modifier.heightIn(min = 42.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ContagiousColors.Sky.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ContagiousColors.SkyContainer,
                            contentColor = ContagiousColors.Sky
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Save",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (onReturnToFeed != null) {
                    OutlinedButton(
                        onClick = { onReturnToFeed(article) },
                        modifier = Modifier.heightIn(min = 42.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ContagiousColors.Sky.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ContagiousColors.SkyContainer,
                            contentColor = ContagiousColors.Sky
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "To Feed",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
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
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share article",
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                OutlinedIconButton(
                    onClick = { onRemove(article) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ContagiousColors.Crimson.copy(alpha = 0.5f)),
                    colors = IconButtonDefaults.outlinedIconButtonColors(
                        containerColor = ContagiousColors.CrimsonSoft.copy(alpha = if (isDark) 0.5f else 0.75f),
                        contentColor = ContagiousColors.OnCrimsonSoft
                    ),
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove article",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthorBadgeGroup(
    authorName: String,
    countryCode: String?,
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
            .then(
                if (onClick != null) {
                    Modifier
                        .semantics {
                            contentDescription = "View profile for first author $authorName"
                        }
                        .clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            FlagPersonIcon(
                countryCode = countryCode,
                size = 18.dp
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = authorName,
                color = if (onClick != null) ContagiousColors.Sky else ContagiousColors.TextSecondary,
                fontSize = (12f * fontScale).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (onClick != null) {
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = ContagiousColors.Sky,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

fun buildHighlightedText(
    text: String,
    searchTerms: List<String> = emptyList(),
    watchlistTerms: List<String> = emptyList(),
    searchBg: Color = DarkContagiousPalette.emeraldContainer,
    searchFg: Color = DarkContagiousPalette.emerald,
    watchlistBg: Color = DarkContagiousPalette.teaGoldSurface,
    watchlistFg: Color = DarkContagiousPalette.teaGold
): AnnotatedString {
    val watchlistRanges = FeedEngine.findHighlightRanges(text, watchlistTerms)
    val searchRanges = FeedEngine.findHighlightRanges(text, searchTerms)
    if (watchlistRanges.isEmpty() && searchRanges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        watchlistRanges.forEach { range ->
            addStyle(
                style = SpanStyle(
                    background = watchlistBg,
                    color = watchlistFg,
                    fontWeight = FontWeight.Bold
                ),
                start = range.first,
                end = range.last + 1
            )
        }
        searchRanges.forEach { range ->
            addStyle(
                style = SpanStyle(
                    background = searchBg,
                    color = searchFg,
                    fontWeight = FontWeight.Bold
                ),
                start = range.first,
                end = range.last + 1
            )
        }
    }
}

fun buildFormattedAbstract(
    text: String,
    headingColor: Color = DarkContagiousPalette.textPrimary,
    searchTerms: List<String> = emptyList(),
    watchlistTerms: List<String> = emptyList(),
    searchBg: Color = DarkContagiousPalette.emeraldContainer,
    searchFg: Color = DarkContagiousPalette.emerald,
    watchlistBg: Color = DarkContagiousPalette.teaGoldSurface,
    watchlistFg: Color = DarkContagiousPalette.teaGold
): AnnotatedString {
    val headingRanges = FeedEngine.findAbstractSectionRanges(text)
    val watchlistRanges = FeedEngine.findHighlightRanges(text, watchlistTerms)
    val searchRanges = FeedEngine.findHighlightRanges(text, searchTerms)
    if (headingRanges.isEmpty() && watchlistRanges.isEmpty() && searchRanges.isEmpty()) {
        return AnnotatedString(text)
    }
    return buildAnnotatedString {
        append(text)
        headingRanges.forEach { range ->
            addStyle(
                style = SpanStyle(
                    fontWeight = FontWeight.Bold,
                    color = headingColor
                ),
                start = range.first,
                end = range.last + 1
            )
        }
        watchlistRanges.forEach { range ->
            addStyle(
                style = SpanStyle(
                    background = watchlistBg,
                    color = watchlistFg,
                    fontWeight = FontWeight.Bold
                ),
                start = range.first,
                end = range.last + 1
            )
        }
        searchRanges.forEach { range ->
            addStyle(
                style = SpanStyle(
                    background = searchBg,
                    color = searchFg,
                    fontWeight = FontWeight.Bold
                ),
                start = range.first,
                end = range.last + 1
            )
        }
    }
}

internal fun evidenceBadgeColors(pubType: String, isDark: Boolean): Pair<Color, Color> = if (isDark) {
    when (pubType) {
        "META", "SYS REV" -> Color(0xFF2B1D4A) to Color(0xFFC4B5FD)
        "RCT" -> Color(0xFF0A3A2B) to Color(0xFF34D399)
        "GUIDE" -> Color(0xFF2B2110) to Color(0xFFF59E0B)
        "TRIAL" -> Color(0xFF0C2A3E) to Color(0xFF38BDF8)
        "OBS STUDY", "COMP STUDY", "EVAL" -> Color(0xFF13333D) to Color(0xFF5EEAD4)
        "REVIEW" -> Color(0xFF1E294B) to Color(0xFF93C5FD)
        "CASE" -> Color(0xFF2D2516) to Color(0xFFFCD34D)
        "ERRATUM", "RETRACTION" -> Color(0xFF3B1320).copy(alpha = 0.75f) to Color(0xFFFDA4AF)
        "EDITORIAL", "LETTER", "NEWS", "BRIEF" -> Color(0xFF242938) to Color(0xFFCBD5E1)
        else -> Color(0xFF15293B) to Color(0xFF94A3B8)
    }
} else {
    when (pubType) {
        "META", "SYS REV" -> Color(0xFFEDE9FE) to Color(0xFF6D28D9)
        "RCT" -> Color(0xFFD1FAE5) to Color(0xFF047857)
        "GUIDE" -> Color(0xFFFEF3C7) to Color(0xFFB45309)
        "TRIAL" -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
        "OBS STUDY", "COMP STUDY", "EVAL" -> Color(0xFFCCFBF1) to Color(0xFF0F766E)
        "REVIEW" -> Color(0xFFDBEAFE) to Color(0xFF1D4ED8)
        "CASE" -> Color(0xFFFEF3C7) to Color(0xFF92400E)
        "ERRATUM", "RETRACTION" -> Color(0xFFFFE4E6) to Color(0xFFBE123C)
        "EDITORIAL", "LETTER", "NEWS", "BRIEF" -> Color(0xFFE2E8F0) to Color(0xFF334155)
        else -> Color(0xFFF1F5F9) to Color(0xFF475569)
    }
}

private fun formatCompactCount(count: Int): String = when {
    count >= 1000 -> String.format(Locale.US, "%.1fk", count / 1000.0)
    else -> count.toString()
}
