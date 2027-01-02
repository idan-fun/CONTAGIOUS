package com.contagious.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.contagious.app.data.WatchlistDigestScheduler
import com.contagious.app.model.BUY_ME_A_TEA_URL
import com.contagious.app.model.FeedEngine
import com.contagious.app.ui.ContagiousViewModel
import com.contagious.app.ui.screens.ConfigScreen
import com.contagious.app.ui.screens.FeedScreen
import com.contagious.app.ui.screens.SavedScreen
import com.contagious.app.ui.theme.ContagiousColors
import com.contagious.app.ui.theme.ContagiousTheme
import com.contagious.app.ui.theme.resolveIsDarkTheme
import kotlinx.coroutines.launch

private enum class AppTab(val label: String) {
    FEED("Feed"),
    SAVED("Saved"),
    CONFIG("Configure")
}

class MainActivity : ComponentActivity() {
    private var openWatchlistRequestToken by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleLaunchIntent(intent)
        enableEdgeToEdge()
        setContent {
            ContagiousRoot(
                activity = this,
                openWatchlistRequestToken = openWatchlistRequestToken
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(WatchlistDigestScheduler.EXTRA_OPEN_WATCHLIST, false) == true) {
            openWatchlistRequestToken++
            intent.removeExtra(WatchlistDigestScheduler.EXTRA_OPEN_WATCHLIST)
        }
    }
}

@Composable
private fun ContagiousRoot(
    activity: ComponentActivity,
    openWatchlistRequestToken: Int,
    viewModel: ContagiousViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDark = resolveIsDarkTheme(uiState.config.themeMode)

    DisposableEffect(isDark) {
        activity.enableEdgeToEdge(
            statusBarStyle = if (isDark) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            },
            navigationBarStyle = if (isDark) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            }
        )
        onDispose {}
    }

    ContagiousTheme(themeMode = uiState.config.themeMode) {
        ContagiousApp(
            viewModel = viewModel,
            isDark = isDark,
            openWatchlistRequestToken = openWatchlistRequestToken
        )
    }
}

@Composable
private fun ContagiousApp(
    viewModel: ContagiousViewModel,
    isDark: Boolean,
    openWatchlistRequestToken: Int
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.FEED) }

    LaunchedEffect(openWatchlistRequestToken) {
        if (openWatchlistRequestToken > 0) {
            currentTab = AppTab.FEED
            viewModel.activateWatchlistFilter()
        }
    }

    // Hoisted list states preserve scroll positions across tab switches
    val feedListState = rememberLazyListState()
    val savedListState = rememberLazyListState()

    val toolbarColorArgb = ContagiousColors.Surface.toArgb()

    fun scrollListToTop(listState: LazyListState) {
        scope.launch {
            if (listState.firstVisibleItemIndex > 12) {
                listState.scrollToItem(8)
            }
            listState.animateScrollToItem(0)
        }
    }

    fun showActionSnackbar(
        message: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null
    ) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                onAction?.invoke()
            }
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun openExternalLink(url: String, fallbackLabel: String) {
        val uri = runCatching { Uri.parse(url) }.getOrNull()
        val openedCustomTab = if (uri != null && (uri.scheme == "http" || uri.scheme == "https")) {
            runCatching {
                val colorSchemeParams = CustomTabColorSchemeParams.Builder()
                    .setToolbarColor(toolbarColorArgb)
                    .build()
                val customTabsIntent = CustomTabsIntent.Builder()
                    .setDefaultColorSchemeParams(colorSchemeParams)
                    .setColorScheme(
                        if (isDark) CustomTabsIntent.COLOR_SCHEME_DARK else CustomTabsIntent.COLOR_SCHEME_LIGHT
                    )
                    .setShowTitle(true)
                    .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                    .build()
                customTabsIntent.launchUrl(context, uri)
            }.isSuccess
        } else {
            false
        }

        if (openedCustomTab) return

        val openedBrowser = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess

        if (!openedBrowser) {
            copyToClipboard(fallbackLabel, url)
            showActionSnackbar("No browser found — copied link: $url")
        }
    }

    fun sharePlainText(
        subject: String,
        text: String,
        chooserTitle: String = "Share article",
        fallbackMessage: String = "Copied article link to clipboard"
    ) {
        val shared = runCatching {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.isSuccess

        if (!shared) {
            copyToClipboard(subject, text)
            showActionSnackbar(fallbackMessage)
        }
    }

    fun shareArticle(article: com.contagious.app.model.Article) {
        sharePlainText(
            subject = article.title,
            text = FeedEngine.buildArticleShareText(article),
            chooserTitle = "Share article",
            fallbackMessage = "Copied article link to clipboard"
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setWatchlistNotificationsEnabled(true)
            showActionSnackbar("Daily Watchlist alerts enabled")
        } else {
            viewModel.setWatchlistNotificationsEnabled(false)
            showActionSnackbar("Allow notifications in system settings to enable Watchlist alerts")
        }
    }

    fun handleWatchlistNotificationsToggle(enabled: Boolean) {
        if (!enabled) {
            viewModel.setWatchlistNotificationsEnabled(false)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !WatchlistDigestScheduler.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setWatchlistNotificationsEnabled(true)
            showActionSnackbar("Daily Watchlist alerts enabled")
        }
    }

    // System Back clears active search/quick-filters or returns to the Feed tab instead of exiting abruptly.
    // While the soft keyboard is open, disable BackHandler so Android dismisses the keyboard without clearing search.
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val hasActiveFeedFilter = currentTab == AppTab.FEED && (
        uiState.searchQuery.isNotBlank() ||
            uiState.quickJournalFilterId != null ||
            uiState.quickCategoryFilterId != null ||
            uiState.quickPublicationTypeFilter != null ||
            uiState.isWatchlistFilterActive
        )
    val hasActiveSavedSearch = currentTab == AppTab.SAVED && uiState.savedSearchQuery.isNotBlank()
    BackHandler(enabled = !isImeVisible && (currentTab != AppTab.FEED || hasActiveFeedFilter)) {
        when {
            hasActiveSavedSearch -> viewModel.updateSavedSearchQuery("")
            currentTab == AppTab.CONFIG -> {
                viewModel.onLeaveConfigScreen()
                currentTab = AppTab.FEED
            }
            currentTab == AppTab.SAVED -> currentTab = AppTab.FEED
            uiState.searchQuery.isNotBlank() -> viewModel.updateSearchQuery("")
            uiState.quickJournalFilterId != null ||
                uiState.quickCategoryFilterId != null ||
                uiState.quickPublicationTypeFilter != null ||
                uiState.isWatchlistFilterActive -> viewModel.clearQuickFilters()
        }
    }

    val navColors = NavigationBarItemDefaults.colors(
        selectedIconColor = ContagiousColors.OnEmerald,
        selectedTextColor = ContagiousColors.Emerald,
        indicatorColor = ContagiousColors.Emerald,
        unselectedIconColor = ContagiousColors.TextMuted,
        unselectedTextColor = ContagiousColors.TextMuted
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ContagiousColors.Canvas,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = ContagiousColors.Surface,
                contentColor = ContagiousColors.TextPrimary
            ) {
                NavigationBarItem(
                    selected = currentTab == AppTab.FEED,
                    onClick = {
                        if (currentTab == AppTab.FEED) {
                            scrollListToTop(feedListState)
                            viewModel.clearNewArticleIndicators()
                        } else {
                            if (currentTab == AppTab.CONFIG) {
                                viewModel.onLeaveConfigScreen()
                            }
                            currentTab = AppTab.FEED
                        }
                    },
                    icon = { Icon(Icons.Default.Newspaper, contentDescription = "Feed") },
                    label = { Text(AppTab.FEED.label) },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = currentTab == AppTab.SAVED,
                    onClick = {
                        if (currentTab == AppTab.SAVED) {
                            scrollListToTop(savedListState)
                        } else {
                            if (currentTab == AppTab.CONFIG) {
                                viewModel.onLeaveConfigScreen()
                            }
                            currentTab = AppTab.SAVED
                        }
                    },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (uiState.totalSavedCount > 0) {
                                    Badge(
                                        containerColor = ContagiousColors.Sky,
                                        contentColor = ContagiousColors.OnSky
                                    ) {
                                        Text("${uiState.totalSavedCount}")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Bookmark, contentDescription = "Saved")
                        }
                    },
                    label = { Text(AppTab.SAVED.label) },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = currentTab == AppTab.CONFIG,
                    onClick = { currentTab = AppTab.CONFIG },
                    icon = { Icon(Icons.Default.Tune, contentDescription = "Configure") },
                    label = { Text(AppTab.CONFIG.label) },
                    colors = navColors
                )
            }
        }
    ) { innerPadding ->
        when (currentTab) {
            AppTab.FEED -> FeedScreen(
                uiState = uiState,
                onRefresh = { viewModel.refreshFeed(force = true) },
                onSelectSort = { viewModel.setSortOption(it) },
                onSelectAiPickFilter = { viewModel.setAiPickFilter(it) },
                onSearchChange = { viewModel.updateSearchQuery(it) },
                onOpenConfig = { currentTab = AppTab.CONFIG },
                onOpenFullText = { article ->
                    openExternalLink(article.fullTextUrl, article.title)
                },
                onOpenAuthorProfile = { article ->
                    viewModel.openAuthorSheet(article)
                },
                onOpenCitations = { article ->
                    viewModel.openCitationsSheet(article)
                },
                onOpenAiPick = { article, entry ->
                    viewModel.openAiPickSheet(article, entry)
                },
                onShareArticle = ::shareArticle,
                onSaveArticle = { article ->
                    viewModel.saveArticle(article)
                    showActionSnackbar(
                        message = "Moved to Saved tab",
                        actionLabel = "Undo",
                        onAction = { viewModel.unsaveArticle(article.id) }
                    )
                },
                onRemoveArticle = { article ->
                    viewModel.removeArticle(article.id)
                    showActionSnackbar(
                        message = "Article removed from feed",
                        actionLabel = "Undo",
                        onAction = { viewModel.restoreArticle(article.id) }
                    )
                },
                onToggleQuickJournal = { viewModel.toggleQuickJournalFilter(it) },
                onToggleQuickCategory = { viewModel.toggleQuickCategoryFilter(it) },
                onToggleQuickPublicationType = { viewModel.toggleQuickPublicationTypeFilter(it) },
                onToggleWatchlistFilter = { viewModel.toggleWatchlistFilter() },
                onClearQuickFilters = { viewModel.clearQuickFilters() },
                onRestoreRemoved = { viewModel.restoreAllRemovedArticles() },
                onAppResumed = viewModel::onAppResumed,
                onPeriodicCheckTick = viewModel::onPeriodicCheckTick,
                onClearNewArticleIndicators = viewModel::clearNewArticleIndicators,
                listState = feedListState,
                modifier = Modifier.padding(innerPadding)
            )

            AppTab.SAVED -> SavedScreen(
                uiState = uiState,
                onSelectSort = { viewModel.setSavedSortOption(it) },
                onSelectAiPickFilter = { viewModel.setAiPickFilter(it) },
                onSearchChange = { viewModel.updateSavedSearchQuery(it) },
                onOpenFullText = { article ->
                    openExternalLink(article.fullTextUrl, article.title)
                },
                onOpenAuthorProfile = { article ->
                    viewModel.openAuthorSheet(article)
                },
                onOpenCitations = { article ->
                    viewModel.openCitationsSheet(article)
                },
                onOpenAiPick = { article, entry ->
                    viewModel.openAiPickSheet(article, entry)
                },
                onShareArticle = ::shareArticle,
                onUpdateArticleNote = { articleId, note ->
                    viewModel.updateSavedArticleNote(articleId, note)
                },
                onReturnToFeed = { article ->
                    viewModel.returnSavedArticleToFeed(article)
                    showActionSnackbar(
                        message = "Returned to Feed (shown if it matches current filters)",
                        actionLabel = "Undo",
                        onAction = { viewModel.saveArticle(article) }
                    )
                },
                onRemoveSaved = { article ->
                    viewModel.removeSavedArticlePermanently(article.id)
                    showActionSnackbar(
                        message = "Article removed completely",
                        actionLabel = "Undo",
                        onAction = { viewModel.saveArticle(article) }
                    )
                },
                onShareSavedArticles = { articles ->
                    val shareText = FeedEngine.buildSavedArticlesShareText(
                        articles = articles,
                        notesByArticleId = uiState.savedArticleNotes
                    )
                    sharePlainText(
                        subject = com.contagious.app.specialty.ActiveSpecialty.current.shareSavedSubject,
                        text = shareText,
                        chooserTitle = "Share saved articles",
                        fallbackMessage = "Copied saved articles to clipboard"
                    )
                },
                onClearAllSaved = {
                    val snapshot = viewModel.clearAllSavedArticles()
                    showActionSnackbar(
                        message = "Cleared ${snapshot.size} saved article(s)",
                        actionLabel = "Undo",
                        onAction = { viewModel.restoreSavedArticles(snapshot) }
                    )
                },
                onGoToFeed = { currentTab = AppTab.FEED },
                listState = savedListState,
                modifier = Modifier.padding(innerPadding)
            )

            AppTab.CONFIG -> ConfigScreen(
                uiState = uiState,
                onToggleCategory = { viewModel.toggleCategory(it) },
                onSelectAllCategories = { viewModel.selectAllCategories() },
                onClearCategories = { viewModel.clearAllCategories() },
                onToggleJournal = { viewModel.toggleJournal(it) },
                onSelectAllJournals = { viewModel.selectAllJournals() },
                onSelectHighImpactJournals = { viewModel.selectHighImpactJournals() },
                onClearJournals = { viewModel.clearAllJournals() },
                onAddWatchlistKeyword = { viewModel.addWatchlistKeyword(it) },
                onRemoveWatchlistKeyword = { viewModel.removeWatchlistKeyword(it) },
                onClearWatchlistKeywords = { viewModel.clearWatchlistKeywords() },
                onSetWatchlistNotificationsEnabled = ::handleWatchlistNotificationsToggle,
                onSetMaxDays = { viewModel.setMaxDaysToKeep(it) },
                onSetFontScale = { viewModel.setFontScale(it) },
                onSetOnlyWithAbstract = { viewModel.setOnlyWithAbstract(it) },
                onSetHideLettersAndEditorials = { viewModel.setHideLettersAndEditorials(it) },
                onSetAiPicksEnabled = { viewModel.setAiPicksEnabled(it) },
                onSetShowAiPickBadges = { viewModel.setShowAiPickBadges(it) },
                onSetAiPickFilter = { viewModel.setAiPickFilter(it) },
                onRefreshAiPicks = { viewModel.refreshAiPicks(force = true) },
                onSetThemeMode = { viewModel.setThemeMode(it) },
                onRestoreRemoved = {
                    viewModel.restoreAllRemovedArticles()
                    showActionSnackbar("Restored all removed articles")
                },
                onApplyAndBack = {
                    viewModel.refreshFeed(force = false)
                    currentTab = AppTab.FEED
                },
                onBuyMeATea = { openExternalLink(com.contagious.app.specialty.ActiveSpecialty.current.supportUrl, "Buy Me a Tea") },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    val aiPickArticle = uiState.aiPickSheetArticle
    val aiPickEntry = uiState.aiPickSheetEntry
    if (aiPickArticle != null && aiPickEntry != null) {
        com.contagious.app.ui.components.AiPickBottomSheet(
            article = aiPickArticle,
            aiPick = aiPickEntry,
            fontScale = uiState.config.fontScale,
            onDismiss = { viewModel.dismissAiPickSheet() }
        )
    }

    uiState.citationsSheetArticle?.let { citedArticle ->
        com.contagious.app.ui.components.CitationsBottomSheet(
            article = citedArticle,
            citations = uiState.citationsSheetItems,
            totalCount = uiState.citationsSheetTotalCount,
            isLoading = uiState.isLoadingCitations,
            errorMessage = uiState.citationsErrorMessage,
            fontScale = uiState.config.fontScale,
            onOpenCitingArticle = { citing ->
                openExternalLink(citing.url, citing.title)
            },
            onRetry = { viewModel.retryCitationsSheet() },
            onDismiss = { viewModel.dismissCitationsSheet() }
        )
    }

    uiState.authorSheetProfile?.let { authorProfile ->
        com.contagious.app.ui.components.AuthorBottomSheet(
            profile = authorProfile,
            isLoading = uiState.isLoadingAuthorProfile,
            errorMessage = uiState.authorProfileErrorMessage,
            fontScale = uiState.config.fontScale,
            onOpenUrl = { url, label ->
                openExternalLink(url, label)
            },
            onOpenPaper = { paper ->
                openExternalLink(paper.url, paper.title)
            },
            onRetry = { viewModel.retryAuthorSheet() },
            onDismiss = { viewModel.dismissAuthorSheet() }
        )
    }
}
