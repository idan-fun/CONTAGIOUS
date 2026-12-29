package com.contagious.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.contagious.app.R
import com.contagious.app.data.CountryBannerLoader
import com.contagious.app.model.Article
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.SortOption
import com.contagious.app.ui.ContagiousUiState
import com.contagious.app.ui.components.ArticleCard
import com.contagious.app.ui.theme.ContagiousColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FeedScreen(
    uiState: ContagiousUiState,
    onRefresh: () -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenConfig: () -> Unit,
    onOpenFullText: (Article) -> Unit,
    onOpenAuthorProfile: (Article) -> Unit,
    onOpenLastAuthorProfile: (Article) -> Unit = {},
    onOpenCitations: (Article) -> Unit = {},
    onSaveArticle: (Article) -> Unit,
    onRemoveArticle: (Article) -> Unit,
    onBuyMeATea: () -> Unit,
    onRestoreRemoved: () -> Unit,
    onAppResumed: (Boolean) -> Unit = {},
    onPeriodicCheckTick: (Boolean) -> Unit = {},
    onClearNewArticleIndicators: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val isAtTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
    }
    val isScrolledFromTop = !isAtTop

    fun scrollToTop() {
        coroutineScope.launch {
            // Best practice for long LazyColumns: jump near top before animating to prevent jank
            if (listState.firstVisibleItemIndex > 12) {
                listState.scrollToItem(8)
            }
            listState.animateScrollToItem(0)
        }
    }

    val currentIsAtTop by rememberUpdatedState(isAtTop)
    val currentOnAppResumed by rememberUpdatedState(onAppResumed)
    val currentOnPeriodicCheckTick by rememberUpdatedState(onPeriodicCheckTick)
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentOnAppResumed(currentIsAtTop)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(60L * 60L * 1000L)
            currentOnPeriodicCheckTick(currentIsAtTop)
        }
    }

    LaunchedEffect(uiState.pendingScrollToTopToken) {
        if (uiState.pendingScrollToTopToken > 0) {
            scrollToTop()
        }
    }

    LaunchedEffect(isAtTop, uiState.newArticleIds) {
        if (isAtTop && uiState.newArticleIds.isNotEmpty()) {
            onClearNewArticleIndicators()
        }
    }

    val newAboveCount by remember(
        uiState.visibleArticles,
        uiState.newArticleIds,
        uiState.previouslyShownDividerIndex,
        config.sortOption,
        uiState.searchQuery
    ) {
        derivedStateOf {
            if (config.sortOption != SortOption.PUBLISH_DATE_DESC ||
                uiState.searchQuery.isNotBlank() ||
                uiState.newArticleIds.isEmpty()
            ) {
                0
            } else {
                val rawIndex = listState.firstVisibleItemIndex
                val dividerIdx = uiState.previouslyShownDividerIndex
                val topArticleIndex = when {
                    dividerIdx == null -> rawIndex
                    rawIndex < dividerIdx -> rawIndex
                    else -> (rawIndex - 1).coerceAtLeast(0)
                }.coerceAtMost(uiState.visibleArticles.size)
                uiState.visibleArticles
                    .take(topArticleIndex)
                    .count { it.id in uiState.newArticleIds }
            }
        }
    }

    LaunchedEffect(config.sortOption) {
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val context = LocalContext.current
    val viewedArticleCountry by remember(uiState.visibleArticles, uiState.previouslyShownDividerIndex) {
        derivedStateOf {
            val rawIndex = listState.firstVisibleItemIndex
            val dividerIdx = uiState.previouslyShownDividerIndex
            val articleIndex = when {
                dividerIdx == null -> rawIndex
                rawIndex < dividerIdx -> rawIndex
                else -> (rawIndex - 1).coerceAtLeast(0)
            }
            uiState.visibleArticles.getOrNull(articleIndex)?.firstAuthorCountryCode
        }
    }
    var hasUserScrolled by remember { mutableStateOf(false) }
    var lastScrollInteractionId by remember { mutableStateOf(0) }
    var activeBannerCountry by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            hasUserScrolled = true
            lastScrollInteractionId++
        }
    }
    LaunchedEffect(viewedArticleCountry, hasUserScrolled, lastScrollInteractionId) {
        if (!hasUserScrolled) {
            activeBannerCountry = null
            return@LaunchedEffect
        }
        delay(180L)
        activeBannerCountry = viewedArticleCountry
    }
    LaunchedEffect(listState.isScrollInProgress, lastScrollInteractionId, activeBannerCountry) {
        if (!listState.isScrollInProgress && activeBannerCountry != null) {
            delay(60_000L)
            activeBannerCountry = null
        }
    }
    val countryBannerBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = activeBannerCountry
    ) {
        value = CountryBannerLoader.loadBannerForCountry(context, activeBannerCountry)
    }

    val activeJournalCount = if (config.selectedJournalIds.isEmpty()) {
        ContagiousCatalog.journals.size
    } else {
        config.selectedJournalIds.size
    }
    val activeCategoryCount = if (config.selectedCategoryIds.isEmpty()) {
        ContagiousCatalog.categories.size
    } else {
        config.selectedCategoryIds.size
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ContagiousColors.Canvas)
    ) {
        // Branded Top Banner (Haifa research cartoon with embedded title)
        Surface(
            color = ContagiousColors.Surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clickable(enabled = isScrolledFromTop) { scrollToTop() }
                ) {
                    Crossfade(
                        targetState = countryBannerBitmap,
                        animationSpec = tween(durationMillis = 350),
                        label = "TopBannerCrossfade"
                    ) { remoteBitmap ->
                        if (remoteBitmap != null) {
                            Image(
                                bitmap = remoteBitmap,
                                contentDescription = "CONTAGIOUS — Infectious Diseases Research",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.contagious_top_banner),
                                contentDescription = "CONTAGIOUS — Infectious Diseases Research",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 8.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xB30B1320))
                            .clickable(enabled = !uiState.isLoading, onClick = onRefresh)
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = ContagiousColors.Emerald
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh articles",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (uiState.isLoading || uiState.isLoadingMore || uiState.isSearchingRemote) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = ContagiousColors.Emerald,
                        trackColor = ContagiousColors.SurfaceElevated
                    )
                }
            }
        }

        // Controls Strip: Sort Descending + Filter Summary + Search
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Descending sort pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SortOption.entries.forEach { option ->
                    val selected = config.sortOption == option
                    Surface(
                        color = if (selected) ContagiousColors.Emerald else ContagiousColors.Surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) ContagiousColors.Emerald else ContagiousColors.SurfaceBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectSort(option) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = if (selected) Color(0xFF04261B) else ContagiousColors.TextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = when (option) {
                                    SortOption.PUBLISH_DATE_DESC -> "Date"
                                    SortOption.IMPACT_FACTOR_DESC -> "Impact"
                                    SortOption.H_INDEX_DESC -> "h-index"
                                    SortOption.CITATIONS_DESC -> "Cites"
                                },
                                color = if (selected) Color(0xFF04261B) else ContagiousColors.TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Active Config Summary + Article Count
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = ContagiousColors.SurfaceElevated,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenConfig)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Configure feed",
                            tint = ContagiousColors.Sky,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = buildString {
                                append("$activeJournalCount journals · $activeCategoryCount topics · ≤${config.maxDaysToKeep}d")
                                if (config.onlyWithAbstract) append(" · Abstract only")
                            },
                            color = ContagiousColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "${uiState.visibleArticles.size} articles",
                    color = ContagiousColors.TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Search bar
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        text = "Search title, first author, journal…",
                        color = ContagiousColors.TextMuted,
                        fontSize = 13.5.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = ContagiousColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear search",
                                tint = ContagiousColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ContagiousColors.Surface,
                    unfocusedContainerColor = ContagiousColors.Surface,
                    focusedBorderColor = ContagiousColors.Emerald,
                    unfocusedBorderColor = ContagiousColors.SurfaceBorder,
                    focusedTextColor = ContagiousColors.TextPrimary,
                    unfocusedTextColor = ContagiousColors.TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Optional status / offline banner
        if (!uiState.errorMessage.isNullOrBlank()) {
            Surface(
                color = ContagiousColors.TeaGoldSurface,
                border = BorderStroke(1.dp, ContagiousColors.TeaGold.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.errorMessage,
                        color = Color(0xFFFDE68A),
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Retry",
                        color = ContagiousColors.TeaGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onRefresh)
                    )
                }
            }
        }

        // Subtle progressive loading / remote search status line
        if (uiState.isLoadingMore || uiState.isSearchingRemote) {
            val statusLabel = when {
                uiState.isSearchingRemote -> "Searching Europe PMC…"
                uiState.totalHits > 0 -> "${uiState.totalFetchedCount} of ${uiState.totalHits} loaded · Loading more…"
                else -> "${uiState.totalFetchedCount} loaded · Loading more…"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.6.dp,
                    color = ContagiousColors.Emerald
                )
                Text(
                    text = statusLabel,
                    color = ContagiousColors.TextMuted,
                    fontSize = 11.5.sp
                )
            }
        }

        // Main Article Feed
        when {
            uiState.isLoading && uiState.visibleArticles.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = ContagiousColors.Emerald)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Fetching recent infectious diseases studies…",
                            color = ContagiousColors.TextSecondary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            uiState.visibleArticles.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "No matching articles in the last ${config.maxDaysToKeep} days",
                            color = ContagiousColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Try increasing the maximum days to keep, selecting additional journals or categories, or restoring removed entries.",
                            color = ContagiousColors.TextMuted,
                            fontSize = 13.5.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenConfig,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ContagiousColors.Emerald,
                                    contentColor = Color(0xFF04261B)
                                )
                            ) {
                                Text("Open Config", fontWeight = FontWeight.Bold)
                            }
                            if (config.removedArticleIds.isNotEmpty()) {
                                OutlinedButton(onClick = onRestoreRemoved) {
                                    Text("Restore Removed (${config.removedArticleIds.size})")
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val dividerIndex = uiState.previouslyShownDividerIndex
                val newArticles = if (dividerIndex != null) {
                    uiState.visibleArticles.take(dividerIndex)
                } else {
                    uiState.visibleArticles
                }
                val previouslyShownArticles = if (dividerIndex != null) {
                    uiState.visibleArticles.drop(dividerIndex)
                } else {
                    emptyList()
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(
                            items = newArticles,
                            key = { _, article -> article.id }
                        ) { index, article ->
                            ArticleCard(
                                article = article,
                                onOpenFullText = onOpenFullText,
                                onRemove = onRemoveArticle,
                                onOpenAuthorProfile = onOpenAuthorProfile,
                                onOpenLastAuthorProfile = onOpenLastAuthorProfile,
                                onOpenCitations = onOpenCitations,
                                onScrollToTop = ::scrollToTop,
                                onSave = onSaveArticle,
                                fontScale = config.fontScale,
                                canScrollToTop = index > 0 || isScrolledFromTop,
                                hasNewArticlesAbove = newAboveCount > 0,
                                modifier = Modifier.animateItem()
                            )
                        }

                        if (dividerIndex != null) {
                            item(key = "previously_shown_divider") {
                                PreviouslyShownDivider(modifier = Modifier.animateItem())
                            }

                            items(
                                items = previouslyShownArticles,
                                key = { article -> article.id }
                            ) { article ->
                                ArticleCard(
                                    article = article,
                                    onOpenFullText = onOpenFullText,
                                    onRemove = onRemoveArticle,
                                    onOpenAuthorProfile = onOpenAuthorProfile,
                                    onOpenLastAuthorProfile = onOpenLastAuthorProfile,
                                    onOpenCitations = onOpenCitations,
                                    onScrollToTop = ::scrollToTop,
                                    onSave = onSaveArticle,
                                    fontScale = config.fontScale,
                                    canScrollToTop = true,
                                    hasNewArticlesAbove = newAboveCount > 0,
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }

                    if (newAboveCount > 0) {
                        val pillText = if (newAboveCount == 1) {
                            "↑ 1 new article"
                        } else {
                            "↑ $newAboveCount new articles"
                        }
                        Surface(
                            color = ContagiousColors.Emerald,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp)
                                .clip(CircleShape)
                                .clickable {
                                    scrollToTop()
                                    onClearNewArticleIndicators()
                                }
                        ) {
                            Text(
                                text = pillText,
                                color = Color(0xFF04261B),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviouslyShownDivider(
    label: String = "PREVIOUSLY SHOWN",
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            ContagiousColors.SurfaceBorder,
                            ContagiousColors.Emerald.copy(alpha = 0.45f)
                        )
                    )
                )
        )

        Surface(
            shape = CircleShape,
            color = ContagiousColors.Surface,
            border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder),
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(ContagiousColors.Emerald.copy(alpha = 0.75f))
                )
                Text(
                    text = label,
                    color = ContagiousColors.TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ContagiousColors.Emerald.copy(alpha = 0.45f),
                            ContagiousColors.SurfaceBorder,
                            Color.Transparent
                        )
                    )
                )
        )
    }
}
