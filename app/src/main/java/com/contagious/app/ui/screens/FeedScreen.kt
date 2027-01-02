package com.contagious.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.contagious.app.R
import com.contagious.app.data.CountryBannerLoader
import com.contagious.app.model.AiPickEntry
import com.contagious.app.model.AiPickFilter
import com.contagious.app.model.AiPicksMatcher
import com.contagious.app.model.Article
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.FeedEngine
import com.contagious.app.model.SortOption
import com.contagious.app.ui.ContagiousUiState
import com.contagious.app.ui.components.AiPickFilterBar
import com.contagious.app.ui.components.ArticleCardSkeleton
import com.contagious.app.ui.components.FloatingBackToTopButton
import com.contagious.app.ui.components.SortBar
import com.contagious.app.ui.components.SwipeableArticleCard
import com.contagious.app.ui.components.evidenceBadgeColors
import com.contagious.app.ui.theme.ContagiousColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FeedScreen(
    uiState: ContagiousUiState,
    onRefresh: () -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onSelectAiPickFilter: (AiPickFilter) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onOpenConfig: () -> Unit,
    onOpenFullText: (Article) -> Unit,
    onOpenAuthorProfile: (Article) -> Unit,
    onOpenCitations: (Article) -> Unit = {},
    onOpenAiPick: (Article, AiPickEntry) -> Unit = { _, _ -> },
    onShareArticle: (Article) -> Unit = {},
    onSaveArticle: (Article) -> Unit,
    onRemoveArticle: (Article) -> Unit,
    onToggleQuickJournal: (String) -> Unit = {},
    onToggleQuickCategory: (String) -> Unit = {},
    onToggleQuickPublicationType: (String) -> Unit = {},
    onToggleWatchlistFilter: () -> Unit = {},
    onClearQuickFilters: () -> Unit = {},
    onRestoreRemoved: () -> Unit,
    onAppResumed: (Boolean) -> Unit = {},
    onPeriodicCheckTick: (Boolean) -> Unit = {},
    onClearNewArticleIndicators: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val coroutineScope = rememberCoroutineScope()

    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
    val searchVisible = isSearchExpanded || uiState.searchQuery.isNotBlank()
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val headerItemCount = 1 // "feed_controls" item at top of LazyColumn

    fun isCurrentlyAtTop(): Boolean =
        listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0

    fun scrollToTop() {
        coroutineScope.launch {
            if (listState.firstVisibleItemIndex > 12) {
                listState.scrollToItem(8)
            }
            listState.animateScrollToItem(0)
        }
    }

    val currentOnAppResumed by rememberUpdatedState(onAppResumed)
    val currentOnPeriodicCheckTick by rememberUpdatedState(onPeriodicCheckTick)
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentOnAppResumed(isCurrentlyAtTop())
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
            currentOnPeriodicCheckTick(isCurrentlyAtTop())
        }
    }

    LaunchedEffect(uiState.pendingScrollToTopToken) {
        if (uiState.pendingScrollToTopToken > 0) {
            scrollToTop()
        }
    }

    val latestNewArticleIds by rememberUpdatedState(uiState.newArticleIds)
    val latestOnClearNew by rememberUpdatedState(onClearNewArticleIndicators)
    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex == 0 &&
                listState.firstVisibleItemScrollOffset == 0 &&
                latestNewArticleIds.isNotEmpty()
        }
            .distinctUntilChanged()
            .collect { shouldClear ->
                if (shouldClear) latestOnClearNew()
            }
    }

    var previousSort by remember { mutableStateOf(config.sortOption) }
    LaunchedEffect(config.sortOption) {
        if (previousSort != config.sortOption) {
            previousSort = config.sortOption
            if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                listState.animateScrollToItem(0)
            }
        }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val latestSearchVisible by rememberUpdatedState(searchVisible)
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (scrolling && latestSearchVisible) {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                }
            }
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
    val hasQuickFilters = uiState.quickJournalFilterId != null ||
        uiState.quickCategoryFilterId != null ||
        uiState.quickPublicationTypeFilter != null ||
        uiState.isWatchlistFilterActive

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ContagiousColors.Canvas)
    ) {
        // Persistent Framed Top Banner isolated from FeedScreen/LazyColumn recomposition
        FeedTopBanner(
            listState = listState,
            visibleArticles = uiState.visibleArticles,
            dividerIndex = uiState.previouslyShownDividerIndex,
            headerItemCount = headerItemCount,
            isBusy = uiState.isLoading || uiState.isLoadingMore || uiState.isSearchingRemote,
            onScrollToTop = ::scrollToTop
        )

        val pullToRefreshState = rememberPullToRefreshState()
        val isPullRefreshing = uiState.isLoading && uiState.visibleArticles.isNotEmpty()

        PullToRefreshBox(
            isRefreshing = isPullRefreshing,
            onRefresh = onRefresh,
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = isPullRefreshing,
                    containerColor = ContagiousColors.SurfaceElevated,
                    color = ContagiousColors.Emerald,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            },
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                uiState.isLoading && uiState.visibleArticles.isEmpty() -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "skeleton_header") {
                            SortBar(
                                selectedOption = config.sortOption,
                                onSelectSort = onSelectSort
                            )
                        }
                        items(count = 3, key = { "skeleton_$it" }) {
                            ArticleCardSkeleton()
                        }
                    }
                }

                else -> {
                    val dividerIndex = uiState.previouslyShownDividerIndex
                    val newArticles = remember(uiState.visibleArticles, dividerIndex) {
                        if (dividerIndex != null) {
                            uiState.visibleArticles.take(dividerIndex)
                        } else {
                            uiState.visibleArticles
                        }
                    }
                    val previouslyShownArticles = remember(uiState.visibleArticles, dividerIndex) {
                        if (dividerIndex != null) {
                            uiState.visibleArticles.drop(dividerIndex)
                        } else {
                            emptyList()
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 84.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Scrolling controls header: SortBar + [Filter Pill | Search | Refresh] + Expandable Search
                            item(key = "feed_controls") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SortBar(
                                        selectedOption = config.sortOption,
                                        onSelectSort = onSelectSort
                                    )

                                    if (config.aiPicksEnabled) {
                                        AiPickFilterBar(
                                            selectedFilter = config.aiPickFilter,
                                            onSelectFilter = onSelectAiPickFilter
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            color = ContagiousColors.SurfaceElevated,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable(role = Role.Button, onClick = onOpenConfig)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Tune,
                                                    contentDescription = "Configure feed",
                                                    tint = ContagiousColors.Sky,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = buildString {
                                                            append("${uiState.visibleArticles.size} articles · ≤${config.maxDaysToKeep}d")
                                                            if (config.onlyWithAbstract) append(" · Abstract")
                                                        },
                                                        color = ContagiousColors.TextPrimary,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "$activeJournalCount journals · $activeCategoryCount topics",
                                                        color = ContagiousColors.TextMuted,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        // Search toggle button
                                        OutlinedIconButton(
                                            onClick = {
                                                if (searchVisible) {
                                                    isSearchExpanded = false
                                                    if (uiState.searchQuery.isNotEmpty()) {
                                                        onSearchChange("")
                                                    }
                                                } else {
                                                    isSearchExpanded = true
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (searchVisible) ContagiousColors.Emerald else ContagiousColors.SurfaceBorder
                                            ),
                                            colors = IconButtonDefaults.outlinedIconButtonColors(
                                                containerColor = if (searchVisible) {
                                                    ContagiousColors.Emerald
                                                } else {
                                                    ContagiousColors.SurfaceElevated
                                                },
                                                contentColor = if (searchVisible) {
                                                    ContagiousColors.OnEmerald
                                                } else {
                                                    ContagiousColors.TextSecondary
                                                }
                                            ),
                                            modifier = Modifier.size(42.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (searchVisible) Icons.Default.Close else Icons.Default.Search,
                                                contentDescription = if (searchVisible) "Close search" else "Search articles",
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }

                                        // Refresh button
                                        OutlinedIconButton(
                                            onClick = onRefresh,
                                            enabled = !uiState.isLoading,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder),
                                            colors = IconButtonDefaults.outlinedIconButtonColors(
                                                containerColor = ContagiousColors.SurfaceElevated,
                                                contentColor = ContagiousColors.TextSecondary
                                            ),
                                            modifier = Modifier.size(42.dp)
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
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Expandable Search Bar directly beneath the filter/search/refresh row
                                    AnimatedVisibility(
                                        visible = searchVisible,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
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
                                                IconButton(
                                                    onClick = {
                                                        if (uiState.searchQuery.isNotEmpty()) {
                                                            onSearchChange("")
                                                        } else {
                                                            isSearchExpanded = false
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Clear,
                                                        contentDescription = "Clear search",
                                                        tint = ContagiousColors.TextMuted,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            keyboardActions = KeyboardActions(
                                                onSearch = {
                                                    keyboardController?.hide()
                                                    focusManager.clearFocus()
                                                },
                                                onDone = {
                                                    keyboardController?.hide()
                                                    focusManager.clearFocus()
                                                }
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = ContagiousColors.Surface,
                                                unfocusedContainerColor = ContagiousColors.Surface,
                                                focusedBorderColor = ContagiousColors.Emerald,
                                                unfocusedBorderColor = ContagiousColors.SurfaceBorder,
                                                focusedTextColor = ContagiousColors.TextPrimary,
                                                unfocusedTextColor = ContagiousColors.TextPrimary
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(searchFocusRequester)
                                        )
                                    }

                                    // Active quick-filter chips (watchlist toggle + journal/category/study-type quick filters)
                                    val showQuickFilterBar = hasQuickFilters || config.watchlistKeywords.isNotEmpty()
                                    if (showQuickFilterBar) {
                                        val activeFilterCount = listOf(
                                            uiState.quickJournalFilterId != null,
                                            uiState.quickCategoryFilterId != null,
                                            uiState.quickPublicationTypeFilter != null,
                                            uiState.isWatchlistFilterActive
                                        ).count { it }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (config.watchlistKeywords.isNotEmpty()) {
                                                val watchlistActive = uiState.isWatchlistFilterActive
                                                Surface(
                                                    color = if (watchlistActive) {
                                                        ContagiousColors.TeaGoldSurface
                                                    } else {
                                                        ContagiousColors.SurfaceElevated
                                                    },
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (watchlistActive) {
                                                            ContagiousColors.TeaGold.copy(alpha = 0.85f)
                                                        } else {
                                                            ContagiousColors.TeaGold.copy(alpha = 0.45f)
                                                        }
                                                    ),
                                                    shape = CircleShape,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .clickable(role = Role.Button, onClick = onToggleWatchlistFilter)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Star,
                                                            contentDescription = null,
                                                            tint = ContagiousColors.TeaGold,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = "Watchlist (${uiState.watchlistMatchCount})",
                                                            color = if (watchlistActive) {
                                                                ContagiousColors.OnTeaGoldSurface
                                                            } else {
                                                                ContagiousColors.TextPrimary
                                                            },
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        if (watchlistActive) {
                                                            Icon(
                                                                imageVector = Icons.Default.Close,
                                                                contentDescription = "Clear Watchlist filter",
                                                                tint = ContagiousColors.OnTeaGoldSurface,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            uiState.quickJournalFilterId?.let { jId ->
                                                val jName = ContagiousCatalog.journalById(jId)?.name ?: jId
                                                QuickFilterPill(
                                                    label = "Journal: $jName",
                                                    accentColor = ContagiousColors.Sky,
                                                    containerColor = ContagiousColors.SkyContainer,
                                                    onClear = { onToggleQuickJournal(jId) }
                                                )
                                            }
                                            uiState.quickCategoryFilterId?.let { cId ->
                                                val cName = ContagiousCatalog.categoryById(cId)?.shortName ?: cId
                                                QuickFilterPill(
                                                    label = "Topic: $cName",
                                                    accentColor = ContagiousColors.Emerald,
                                                    containerColor = ContagiousColors.EmeraldContainer,
                                                    onClear = { onToggleQuickCategory(cId) }
                                                )
                                            }
                                            uiState.quickPublicationTypeFilter?.let { pubType ->
                                                val (badgeBg, badgeFg) = evidenceBadgeColors(pubType, ContagiousColors.IsDark)
                                                QuickFilterPill(
                                                    label = "Type: $pubType",
                                                    accentColor = badgeFg,
                                                    containerColor = badgeBg,
                                                    onClear = { onToggleQuickPublicationType(pubType) }
                                                )
                                            }
                                            if (activeFilterCount >= 2) {
                                                TextButton(
                                                    onClick = onClearQuickFilters,
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = "Clear all",
                                                        color = ContagiousColors.TextMuted,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Optional offline / status banner with padded Retry button
                                    if (!uiState.errorMessage.isNullOrBlank()) {
                                        Surface(
                                            color = ContagiousColors.TeaGoldSurface,
                                            border = BorderStroke(1.dp, ContagiousColors.TeaGold.copy(alpha = 0.45f)),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = uiState.errorMessage,
                                                    color = ContagiousColors.OnTeaGoldSurface,
                                                    fontSize = 12.sp,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                TextButton(
                                                    onClick = onRefresh,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = "Retry",
                                                        color = ContagiousColors.TeaGold,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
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
                                                .padding(vertical = 2.dp),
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
                                }
                            }

                            if (uiState.visibleArticles.isEmpty()) {
                                item(key = "empty_feed") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            val hasAiPickFilter = config.aiPicksEnabled && config.aiPickFilter != AiPickFilter.ALL
                                            val headline = when {
                                                uiState.searchQuery.isNotBlank() -> "No articles matching \"${uiState.searchQuery.trim()}\""
                                                uiState.isWatchlistFilterActive -> "No watchlist matches in current feed"
                                                hasAiPickFilter -> "No ${config.aiPickFilter.label} in the current feed"
                                                hasQuickFilters -> "No matching articles for the active quick filter"
                                                else -> "No matching articles in the last ${config.maxDaysToKeep} days"
                                            }
                                            val subtitle = when {
                                                uiState.searchQuery.isNotBlank() -> "Try a broader keyword or clear the search filter."
                                                hasAiPickFilter -> "Switch back to All to see every article, or widen the date window in Config."
                                                hasQuickFilters -> "Clear the active journal, topic, study-type, or watchlist filter to see the full feed."
                                                else -> "Try increasing the maximum days to keep, selecting additional journals or categories, or restoring removed entries."
                                            }
                                            Text(
                                                text = headline,
                                                color = ContagiousColors.TextPrimary,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = subtitle,
                                                color = ContagiousColors.TextMuted,
                                                fontSize = 13.5.sp,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (uiState.searchQuery.isNotBlank()) {
                                                    Button(
                                                        onClick = {
                                                            onSearchChange("")
                                                            isSearchExpanded = false
                                                        },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = ContagiousColors.Emerald,
                                                            contentColor = ContagiousColors.OnEmerald
                                                        )
                                                    ) {
                                                        Text("Clear Search", fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                if (hasAiPickFilter) {
                                                    Button(
                                                        onClick = { onSelectAiPickFilter(AiPickFilter.ALL) },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = ContagiousColors.Emerald,
                                                            contentColor = ContagiousColors.OnEmerald
                                                        )
                                                    ) {
                                                        Text("Show All Articles", fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                if (hasQuickFilters) {
                                                    Button(
                                                        onClick = onClearQuickFilters,
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = ContagiousColors.Emerald,
                                                            contentColor = ContagiousColors.OnEmerald
                                                        )
                                                    ) {
                                                        Text("Clear Quick Filter", fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                if (uiState.searchQuery.isBlank() && !hasQuickFilters && !hasAiPickFilter) {
                                                    Button(
                                                        onClick = onOpenConfig,
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = ContagiousColors.Emerald,
                                                            contentColor = ContagiousColors.OnEmerald
                                                        )
                                                    ) {
                                                        Text("Open Config", fontWeight = FontWeight.Bold)
                                                    }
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
                            } else {
                                items(
                                    items = newArticles,
                                    key = { article -> article.id }
                                ) { article ->
                                    val matchedWatchlist = remember(article.id, config.watchlistKeywords) {
                                        FeedEngine.findMatchedWatchlistKeywords(article, config.watchlistKeywords)
                                    }
                                    val aiPick = remember(article.id, article.pmid, article.doi, uiState.aiPicks) {
                                        AiPicksMatcher.resolvePick(article, uiState.aiPicks)
                                    }
                                    SwipeableArticleCard(
                                        article = article,
                                        onOpenFullText = onOpenFullText,
                                        onRemove = onRemoveArticle,
                                        onOpenAuthorProfile = onOpenAuthorProfile,
                                        onOpenCitations = onOpenCitations,
                                        onShare = onShareArticle,
                                        onSave = onSaveArticle,
                                        onFilterByJournal = onToggleQuickJournal,
                                        onFilterByCategory = onToggleQuickCategory,
                                        onFilterByPublicationType = onToggleQuickPublicationType,
                                        activeJournalFilterId = uiState.quickJournalFilterId,
                                        activeCategoryFilterId = uiState.quickCategoryFilterId,
                                        activePublicationTypeFilter = uiState.quickPublicationTypeFilter,
                                        matchedWatchlistKeywords = matchedWatchlist,
                                        onToggleWatchlistFilter = onToggleWatchlistFilter,
                                        highlightSearchQuery = uiState.searchQuery,
                                        aiPick = aiPick,
                                        showAiPickBadge = config.aiPicksEnabled && config.showAiPickBadges,
                                        onAiPickClick = onOpenAiPick,
                                        fontScale = config.fontScale,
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
                                        val matchedWatchlist = remember(article.id, config.watchlistKeywords) {
                                            FeedEngine.findMatchedWatchlistKeywords(article, config.watchlistKeywords)
                                        }
                                        val aiPick = remember(article.id, article.pmid, article.doi, uiState.aiPicks) {
                                            AiPicksMatcher.resolvePick(article, uiState.aiPicks)
                                        }
                                        SwipeableArticleCard(
                                            article = article,
                                            onOpenFullText = onOpenFullText,
                                            onRemove = onRemoveArticle,
                                            onOpenAuthorProfile = onOpenAuthorProfile,
                                            onOpenCitations = onOpenCitations,
                                            onShare = onShareArticle,
                                            onSave = onSaveArticle,
                                            onFilterByJournal = onToggleQuickJournal,
                                            onFilterByCategory = onToggleQuickCategory,
                                            onFilterByPublicationType = onToggleQuickPublicationType,
                                            activeJournalFilterId = uiState.quickJournalFilterId,
                                            activeCategoryFilterId = uiState.quickCategoryFilterId,
                                            activePublicationTypeFilter = uiState.quickPublicationTypeFilter,
                                            matchedWatchlistKeywords = matchedWatchlist,
                                            onToggleWatchlistFilter = onToggleWatchlistFilter,
                                            highlightSearchQuery = uiState.searchQuery,
                                            aiPick = aiPick,
                                            showAiPickBadge = config.aiPicksEnabled && config.showAiPickBadges,
                                            onAiPickClick = onOpenAiPick,
                                            fontScale = config.fontScale,
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                }
                            }
                        }

                        FeedScrollOverlays(
                            listState = listState,
                            visibleArticles = uiState.visibleArticles,
                            newArticleIds = uiState.newArticleIds,
                            dividerIndex = uiState.previouslyShownDividerIndex,
                            sortOption = config.sortOption,
                            searchQuery = uiState.searchQuery,
                            headerItemCount = headerItemCount,
                            onScrollToTop = ::scrollToTop,
                            onClearNewArticleIndicators = onClearNewArticleIndicators
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedTopBanner(
    listState: LazyListState,
    visibleArticles: List<Article>,
    dividerIndex: Int?,
    headerItemCount: Int,
    isBusy: Boolean,
    onScrollToTop: () -> Unit
) {
    val context = LocalContext.current
    val isScrolledFromTop by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }
    val latestArticles by rememberUpdatedState(visibleArticles)
    val latestDividerIndex by rememberUpdatedState(dividerIndex)
    var activeBannerCountry by remember { mutableStateOf<String?>(null) }
    var countryBannerBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(listState) {
        var hasUserScrolled = false
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collectLatest { scrolling ->
                if (scrolling) {
                    hasUserScrolled = true
                    return@collectLatest
                }
                if (!hasUserScrolled) return@collectLatest
                delay(220L)
                val articles = latestArticles
                val layoutInfo = listState.layoutInfo
                val mostVisibleIndex = resolveMostVisibleArticleIndex(
                    visibleItemMetrics = layoutInfo.visibleItemsInfo.map { item ->
                        Triple(item.index, item.offset, item.size)
                    },
                    viewportStart = layoutInfo.viewportStartOffset,
                    viewportEnd = layoutInfo.viewportEndOffset,
                    headerItemCount = headerItemCount,
                    dividerIndex = latestDividerIndex,
                    articleCount = articles.size
                )
                val nextCountry = mostVisibleIndex?.let { articles.getOrNull(it)?.firstAuthorCountryCode }
                activeBannerCountry = nextCountry
                if (nextCountry != null) {
                    delay(60_000L)
                    activeBannerCountry = null
                }
            }
    }

    LaunchedEffect(activeBannerCountry) {
        countryBannerBitmap = CountryBannerLoader.loadBannerForCountry(context, activeBannerCountry)
    }

    // Persistent Framed Top Banner (aligned with article cards so dynamic country art integrates cleanly)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(ContagiousColors.Canvas)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp)
    ) {
        Surface(
            color = ContagiousColors.Surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder),
            shadowElevation = if (isScrolledFromTop) 6.dp else 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = isScrolledFromTop, onClick = onScrollToTop)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Crossfade(
                    targetState = countryBannerBitmap,
                    animationSpec = tween(durationMillis = 350),
                    label = "TopBannerCrossfade"
                ) { remoteBitmap ->
                    val specialty = com.contagious.app.specialty.ActiveSpecialty.current
                    if (remoteBitmap != null) {
                        Image(
                            bitmap = remoteBitmap,
                            contentDescription = specialty.bannerContentDescription,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = specialty.defaultBannerResId),
                            contentDescription = specialty.bannerContentDescription,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (isBusy) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = ContagiousColors.Emerald,
                        trackColor = ContagiousColors.SurfaceElevated.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.FeedScrollOverlays(
    listState: LazyListState,
    visibleArticles: List<Article>,
    newArticleIds: Set<String>,
    dividerIndex: Int?,
    sortOption: SortOption,
    searchQuery: String,
    headerItemCount: Int,
    onScrollToTop: () -> Unit,
    onClearNewArticleIndicators: () -> Unit
) {
    val isScrolledFromTop by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }
    val showBackToTopFab by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex >= 2 }
    }
    val newAboveCount by remember(
        visibleArticles,
        newArticleIds,
        dividerIndex,
        sortOption,
        searchQuery,
        listState
    ) {
        derivedStateOf {
            if (sortOption != SortOption.PUBLISH_DATE_DESC ||
                searchQuery.isNotBlank() ||
                newArticleIds.isEmpty()
            ) {
                0
            } else {
                val rawArticleIndex = (listState.firstVisibleItemIndex - headerItemCount).coerceAtLeast(0)
                val topArticleIndex = when {
                    dividerIndex == null -> rawArticleIndex
                    rawArticleIndex < dividerIndex -> rawArticleIndex
                    else -> (rawArticleIndex - 1).coerceAtLeast(0)
                }.coerceAtMost(visibleArticles.size)
                visibleArticles
                    .take(topArticleIndex)
                    .count { it.id in newArticleIds }
            }
        }
    }

    // Soft top fade scrim while scrolling so cards dissolve cleanly beneath the framed banner
    val topScrimAlpha by animateFloatAsState(
        targetValue = if (isScrolledFromTop) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "TopListFadeScrim"
    )
    if (topScrimAlpha > 0.01f) {
        val canvasColor = ContagiousColors.Canvas
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(26.dp)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to canvasColor.copy(alpha = topScrimAlpha),
                            0.55f to canvasColor.copy(alpha = 0.72f * topScrimAlpha),
                            1.0f to Color.Transparent
                        )
                    )
                )
        )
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
                .clickable(role = Role.Button) {
                    onScrollToTop()
                    onClearNewArticleIndicators()
                }
        ) {
            Text(
                text = pillText,
                color = ContagiousColors.OnEmerald,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }

    FloatingBackToTopButton(
        visible = showBackToTopFab,
        hasNewArticlesAbove = newAboveCount > 0,
        onClick = {
            onScrollToTop()
            onClearNewArticleIndicators()
        },
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 16.dp, bottom = 16.dp)
    )
}

@Composable
private fun QuickFilterPill(
    label: String,
    accentColor: Color,
    containerColor: Color,
    onClear: () -> Unit
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onClear)
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = accentColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Clear $label",
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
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

/**
 * Picks the index in `visibleArticles` corresponding to the article card currently occupying
 * the largest vertical span inside `[viewportStart, viewportEnd]`, ignoring non-article header
 * items and the optional "Previously shown" divider.
 */
internal fun resolveMostVisibleArticleIndex(
    visibleItemMetrics: List<Triple<Int, Int, Int>>,
    viewportStart: Int,
    viewportEnd: Int,
    headerItemCount: Int,
    dividerIndex: Int?,
    articleCount: Int
): Int? {
    if (articleCount <= 0 || visibleItemMetrics.isEmpty()) return null
    var bestArticleIndex: Int? = null
    var bestVisibleHeight = -1

    for ((listIndex, offset, size) in visibleItemMetrics) {
        val rawIndex = listIndex - headerItemCount
        if (rawIndex < 0) continue
        if (dividerIndex != null && rawIndex == dividerIndex) continue
        val articleIndex = if (dividerIndex != null && rawIndex > dividerIndex) {
            rawIndex - 1
        } else {
            rawIndex
        }
        if (articleIndex !in 0 until articleCount) continue

        val visibleTop = maxOf(offset, viewportStart)
        val visibleBottom = minOf(offset + size, viewportEnd)
        val visibleHeight = (visibleBottom - visibleTop).coerceAtLeast(0)
        if (visibleHeight > bestVisibleHeight) {
            bestVisibleHeight = visibleHeight
            bestArticleIndex = articleIndex
        }
    }
    return bestArticleIndex
}
