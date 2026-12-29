package com.contagious.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.contagious.app.model.BUY_ME_A_TEA_URL
import com.contagious.app.model.FeedEngine
import com.contagious.app.ui.ContagiousViewModel
import com.contagious.app.ui.screens.ConfigScreen
import com.contagious.app.ui.screens.FeedScreen
import com.contagious.app.ui.screens.SavedScreen
import com.contagious.app.ui.theme.ContagiousColors
import com.contagious.app.ui.theme.ContagiousTheme
import kotlinx.coroutines.launch

private enum class AppTab(val label: String) {
    FEED("Feed"),
    SAVED("Saved"),
    CONFIG("Configure")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ContagiousTheme {
                ContagiousApp()
            }
        }
    }
}

@Composable
private fun ContagiousApp(
    viewModel: ContagiousViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.FEED) }

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun openExternalLink(url: String, fallbackLabel: String) {
        val opened = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess

        if (!opened) {
            copyToClipboard(fallbackLabel, url)
            scope.launch {
                snackbarHostState.showSnackbar("No browser found — copied link: $url")
            }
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
            scope.launch {
                snackbarHostState.showSnackbar(fallbackMessage)
            }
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

    val navColors = NavigationBarItemDefaults.colors(
        selectedIconColor = Color(0xFF04261B),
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
                        if (currentTab == AppTab.CONFIG) {
                            viewModel.onLeaveConfigScreen()
                        }
                        currentTab = AppTab.FEED
                    },
                    icon = { Icon(Icons.Default.Newspaper, contentDescription = "Feed") },
                    label = { Text(AppTab.FEED.label) },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = currentTab == AppTab.SAVED,
                    onClick = {
                        if (currentTab == AppTab.CONFIG) {
                            viewModel.onLeaveConfigScreen()
                        }
                        currentTab = AppTab.SAVED
                    },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (uiState.savedArticles.isNotEmpty()) {
                                    Badge(
                                        containerColor = ContagiousColors.Sky,
                                        contentColor = Color(0xFF06253A)
                                    ) {
                                        Text("${uiState.savedArticles.size}")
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
                onShareArticle = ::shareArticle,
                onSaveArticle = { article ->
                    viewModel.saveArticle(article)
                    scope.launch {
                        val result = snackbarHostState.showSnackbar(
                            message = "Moved to Saved tab",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.unsaveArticle(article.id)
                        }
                    }
                },
                onRemoveArticle = { article ->
                    viewModel.removeArticle(article.id)
                    scope.launch {
                        val result = snackbarHostState.showSnackbar(
                            message = "Article removed from feed",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.restoreArticle(article.id)
                        }
                    }
                },
                onBuyMeATea = { openExternalLink(BUY_ME_A_TEA_URL, "Buy Me a Tea") },
                onRestoreRemoved = { viewModel.restoreAllRemovedArticles() },
                onAppResumed = viewModel::onAppResumed,
                onPeriodicCheckTick = viewModel::onPeriodicCheckTick,
                onClearNewArticleIndicators = viewModel::clearNewArticleIndicators,
                modifier = Modifier.padding(innerPadding)
            )

            AppTab.SAVED -> SavedScreen(
                uiState = uiState,
                onSelectSort = { viewModel.setSortOption(it) },
                onOpenFullText = { article ->
                    openExternalLink(article.fullTextUrl, article.title)
                },
                onOpenAuthorProfile = { article ->
                    viewModel.openAuthorSheet(article)
                },
                onOpenCitations = { article ->
                    viewModel.openCitationsSheet(article)
                },
                onShareArticle = ::shareArticle,
                onReturnToFeed = { article ->
                    viewModel.returnSavedArticleToFeed(article)
                    scope.launch {
                        val result = snackbarHostState.showSnackbar(
                            message = "Returned to Feed (shown if it matches current filters)",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.saveArticle(article)
                        }
                    }
                },
                onRemoveSaved = { article ->
                    viewModel.removeSavedArticlePermanently(article.id)
                    scope.launch {
                        val result = snackbarHostState.showSnackbar(
                            message = "Article removed completely",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.saveArticle(article)
                        }
                    }
                },
                onShareSavedArticles = { articles ->
                    val shareText = FeedEngine.buildSavedArticlesShareText(articles)
                    sharePlainText(
                        subject = "CONTAGIOUS — Saved Articles",
                        text = shareText,
                        chooserTitle = "Share saved articles",
                        fallbackMessage = "Copied saved articles to clipboard"
                    )
                },
                onClearAllSaved = {
                    viewModel.clearAllSavedArticles()
                    scope.launch {
                        snackbarHostState.showSnackbar("Cleared all saved articles")
                    }
                },
                onGoToFeed = { currentTab = AppTab.FEED },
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
                onSetMaxDays = { viewModel.setMaxDaysToKeep(it) },
                onSetFontScale = { viewModel.setFontScale(it) },
                onSetOnlyWithAbstract = { viewModel.setOnlyWithAbstract(it) },
                onRestoreRemoved = {
                    viewModel.restoreAllRemovedArticles()
                    scope.launch {
                        snackbarHostState.showSnackbar("Restored all removed articles")
                    }
                },
                onApplyAndBack = {
                    viewModel.refreshFeed(force = true)
                    currentTab = AppTab.FEED
                },
                onBuyMeATea = { openExternalLink(BUY_ME_A_TEA_URL, "Buy Me a Tea") },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    uiState.citationsSheetArticle?.let { citedArticle ->
        com.contagious.app.ui.components.CitationsBottomSheet(
            article = citedArticle,
            citations = uiState.citationsSheetItems,
            totalCount = uiState.citationsSheetTotalCount,
            isLoading = uiState.isLoadingCitations,
            errorMessage = uiState.citationsErrorMessage,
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
