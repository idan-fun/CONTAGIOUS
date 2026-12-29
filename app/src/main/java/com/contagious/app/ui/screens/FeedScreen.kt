package com.contagious.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.contagious.app.ui.components.ArticleCardSkeleton
import com.contagious.app.ui.components.FloatingBackToTopButton
import com.contagious.app.ui.components.SortBar
import com.contagious.app.ui.components.SwipeableArticleCard
import com.contagious.app.ui.theme.ContagiousColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FeedScreen(
    uiState: ContagiousUiState,
    onRefresh: () -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenConfig: () -> Unit,
    onOpenFullText: (Article) -> Unit,
    onOpenAuthorProfile: (Article) -> Unit,
    onOpenCitations: (Article) -> Unit = {},
    onShareArticle: (Article) -> Unit = {},
    onSaveArticle: (Article) -> Unit,
    onRemoveArticle: (Article) -> Unit,
    onToggleQuickJournal: (String) -> Unit = {},
    onToggleQuickCategory: (String) -> Unit = {},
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
    val density = LocalDensity.current

    val maxBannerHeightDp = 92.dp
    val maxBannerHeightPx = with(density) { maxBannerHeightDp.toPx() }
    var bannerOffsetPx by remember { mutableFloatStateOf(0f) }

    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
    val searchVisible = isSearchExpanded || uiState.searchQuery.isNotBlank()
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            bannerOffsetPx = 0f
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val nestedScrollConnection = remember(maxBannerHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                val newOffset = (bannerOffsetPx + delta).coerceIn(-maxBannerHeightPx, 0f)
                val consumed = newOffset - bannerOffsetPx
                bannerOffsetPx = newOffset
                // Consume vertical delta only while actively collapsing/expanding banner
                return if (consumed != 0f) Offset(0f, consumed) else Offset.Zero
            }
        }
    }

    val headerItemCount = 1 // "feed_controls" item at top of LazyColumn
    val isAtTop by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
    }
    val isScrolledFromTop = !isAtTop
    val showBackToTopFab by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex >= 2 }
    }

    fun scrollToTop() {
        coroutineScope.launch {
            bannerOffsetPx = 0f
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
        uiState.searchQuery,
        listState
    ) {
        derivedStateOf {
            if (config.sortOption != SortOption.PUBLISH_DATE_DESC ||
                uiState.searchQuery.isNotBlank() ||
                uiState.newArticleIds.isEmpty()
            ) {
                0
            } else {
                val rawArticleIndex = (listState.firstVisibleItemIndex - headerItemCount).coerceAtLeast(0)
                val dividerIdx = uiState.previouslyShownDividerIndex
                val topArticleIndex = when {
                    dividerIdx == null -> rawArticleIndex
                    rawArticleIndex < dividerIdx -> rawArticleIndex
                    else -> (rawArticleIndex - 1).coerceAtLeast(0)
                }.coerceAtMost(uiState.visibleArticles.size)
                uiState.visibleArticles
                    .take(topArticleIndex)
                    .count { it.id in uiState.newArticleIds }
            }
        }
    }

    var previousSort by remember { mutableStateOf(config.sortOption) }
    LaunchedEffect(config.sortOption) {
        if (previousSort != config.sortOption) {
            previousSort = config.sortOption
            if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                bannerOffsetPx = 0f
                listState.animateScrollToItem(0)
            }
        }
    }

    val context = LocalContext.current
    val viewedArticleCountry by remember(uiState.visibleArticles, uiState.previouslyShownDividerIndex, listState) {
        derivedStateOf {
            val rawArticleIndex = (listState.firstVisibleItemIndex - headerItemCount).coerceAtLeast(0)
            val dividerIdx = uiState.previouslyShownDividerIndex
            val articleIndex = when {
                dividerIdx == null -> rawArticleIndex
                rawArticleIndex < dividerIdx -> rawArticleIndex
                else -> (rawArticleIndex - 1).coerceAtLeast(0)
            }
            uiState.visibleArticles.getOrNull(articleIndex)?.firstAuthorCountryCode
        }
    }
    var hasUserScrolled by remember { mutableStateOf(false) }
    var lastScrollInteractionId by remember { mutableIntStateOf(0) }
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
    val currentBannerHeightDp = with(density) { (maxBannerHeightPx + bannerOffsetPx).coerceAtLeast(0f).toDp() }
    val hasQuickFilters = uiState.quickJournalFilterId != null || uiState.quickCategoryFilterId != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ContagiousColors.Canvas)
            .nestedScroll(nestedScrollConnection)
    ) {
        // Collapsible Branded Top Banner
        Surface(
            color = ContagiousColors.Surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                if (currentBannerHeightDp > 1.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(currentBannerHeightDp)
                            .clip(RoundedCornerShape(0.dp))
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

                        // Accessible 48dp touch-target overlay actions (Search toggle + Refresh)
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 2.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .semantics {
                                        contentDescription = if (searchVisible) "Close search" else "Search articles"
                                    }
                                    .clickable(role = Role.Button) {
                                        if (searchVisible) {
                                            isSearchExpanded = false
                                            if (uiState.searchQuery.isNotEmpty()) {
                                                onSearchChange("")
                                            }
                                        } else {
                                            isSearchExpanded = true
                                        }
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (searchVisible) ContagiousColors.Emerald else Color(0xB30B1320)
                                        )
                                ) {
                                    Icon(
                                        imageVector = if (searchVisible) Icons.Default.Close else Icons.Default.Search,
                                        contentDescription = null,
                                        tint = if (searchVisible) ContagiousColors.OnEmerald else Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .semantics { contentDescription = "Refresh articles" }
                                    .clickable(
                                        enabled = !uiState.isLoading,
                                        role = Role.Button,
                                        onClick = onRefresh
                                    )
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xB30B1320))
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
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Expandable Search Bar (pinned only while actively searching)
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
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ContagiousColors.Canvas,
                            unfocusedContainerColor = ContagiousColors.Canvas,
                            focusedBorderColor = ContagiousColors.Emerald,
                            unfocusedBorderColor = ContagiousColors.SurfaceBorder,
                            focusedTextColor = ContagiousColors.TextPrimary,
                            unfocusedTextColor = ContagiousColors.TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .focusRequester(searchFocusRequester)
                    )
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
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 84.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Scrolling controls header (Sort + Config Summary + Quick Filters + Status)
                            item(key = "feed_controls") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SortBar(
                                        selectedOption = config.sortOption,
                                        onSelectSort = onSelectSort
                                    )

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
                                                .clickable(role = Role.Button, onClick = onOpenConfig)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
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
                                                        if (config.onlyWithAbstract) append(" · Abstract")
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

                                    // Active quick-filter chips (from tapping journal badge or category chip on a card)
                                    if (hasQuickFilters) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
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
                                            if (uiState.quickJournalFilterId != null && uiState.quickCategoryFilterId != null) {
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
                                            val headline = when {
                                                uiState.searchQuery.isNotBlank() -> "No articles matching \"${uiState.searchQuery.trim()}\""
                                                hasQuickFilters -> "No matching articles for the active quick filter"
                                                else -> "No matching articles in the last ${config.maxDaysToKeep} days"
                                            }
                                            val subtitle = when {
                                                uiState.searchQuery.isNotBlank() -> "Try a broader keyword or clear the search filter."
                                                hasQuickFilters -> "Clear the active journal or topic filter to see the full feed."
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
                                                if (uiState.searchQuery.isBlank() && !hasQuickFilters) {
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
                                        activeJournalFilterId = uiState.quickJournalFilterId,
                                        activeCategoryFilterId = uiState.quickCategoryFilterId,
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
                                            activeJournalFilterId = uiState.quickJournalFilterId,
                                            activeCategoryFilterId = uiState.quickCategoryFilterId,
                                            fontScale = config.fontScale,
                                            modifier = Modifier.animateItem()
                                        )
                                    }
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
                                    .clickable(role = Role.Button) {
                                        scrollToTop()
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
                                scrollToTop()
                                onClearNewArticleIndicators()
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 16.dp, bottom = 16.dp)
                        )
                    }
                }
            }
        }
    }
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
