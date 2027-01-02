package com.contagious.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contagious.app.model.AiPickEntry
import com.contagious.app.model.AiPickFilter
import com.contagious.app.model.AiPicksMatcher
import com.contagious.app.model.Article
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.FeedEngine
import com.contagious.app.model.SortOption
import com.contagious.app.ui.ContagiousUiState
import com.contagious.app.ui.components.AiPickFilterBar
import com.contagious.app.ui.components.FloatingBackToTopButton
import com.contagious.app.ui.components.SortBar
import com.contagious.app.ui.components.SwipeableArticleCard
import com.contagious.app.ui.theme.ContagiousColors
import kotlinx.coroutines.launch

@Composable
fun SavedScreen(
    uiState: ContagiousUiState,
    onSelectSort: (SortOption) -> Unit,
    onSelectAiPickFilter: (AiPickFilter) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onOpenFullText: (Article) -> Unit,
    onOpenAuthorProfile: (Article) -> Unit,
    onOpenCitations: (Article) -> Unit = {},
    onOpenAiPick: (Article, AiPickEntry) -> Unit = { _, _ -> },
    onShareArticle: (Article) -> Unit = {},
    onUpdateArticleNote: (articleId: String, note: String) -> Unit = { _, _ -> },
    onReturnToFeed: (Article) -> Unit,
    onRemoveSaved: (Article) -> Unit,
    onShareSavedArticles: (List<Article>) -> Unit,
    onClearAllSaved: () -> Unit,
    onGoToFeed: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val savedArticles = uiState.savedArticles
    val totalSavedCount = uiState.totalSavedCount
    val coroutineScope = rememberCoroutineScope()
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var editingNoteArticle by remember { mutableStateOf<Article?>(null) }

    val isScrolledFromTop by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }
    val showBackToTopFab by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex >= 2 }
    }

    fun scrollToTop() {
        coroutineScope.launch {
            if (listState.firstVisibleItemIndex > 12) {
                listState.scrollToItem(8)
            }
            listState.animateScrollToItem(0)
        }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }

    var previousSort by remember { mutableStateOf(config.savedSortOption) }
    LaunchedEffect(config.savedSortOption) {
        if (previousSort != config.savedSortOption) {
            previousSort = config.savedSortOption
            if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                listState.animateScrollToItem(0)
            }
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            containerColor = ContagiousColors.Surface,
            titleContentColor = ContagiousColors.TextPrimary,
            textContentColor = ContagiousColors.TextSecondary,
            title = {
                Text(
                    text = "Clear all saved articles?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This will remove all $totalSavedCount saved ${if (totalSavedCount == 1) "article" else "articles"} from your reading list. You can tap Undo right after if needed."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearAllSaved()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ContagiousColors.Crimson,
                        contentColor = Color.White
                    )
                ) {
                    Text("Clear All", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel", color = ContagiousColors.TextSecondary)
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ContagiousColors.Canvas)
    ) {
        Surface(
            color = ContagiousColors.Surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = isScrolledFromTop) { scrollToTop() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = ContagiousColors.SkyContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ContagiousColors.Sky.copy(alpha = 0.5f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = null,
                                tint = ContagiousColors.Sky,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Saved Articles",
                            color = ContagiousColors.TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (uiState.savedSearchQuery.isNotBlank()) {
                                "${savedArticles.size} of $totalSavedCount matching"
                            } else {
                                "$totalSavedCount saved for later reading"
                            },
                            color = ContagiousColors.Sky,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (totalSavedCount > 0) {
                    TextButton(
                        onClick = { onShareSavedArticles(savedArticles) },
                        enabled = savedArticles.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share saved articles",
                            tint = ContagiousColors.Emerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Share",
                            color = ContagiousColors.Emerald,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                    TextButton(
                        onClick = { showClearConfirmDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = null,
                            tint = ContagiousColors.OnCrimsonSoft,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Clear",
                            color = ContagiousColors.OnCrimsonSoft,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        if (totalSavedCount == 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = null,
                        tint = ContagiousColors.Sky.copy(alpha = 0.7f),
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "No saved articles yet",
                        color = ContagiousColors.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Tap Save (or swipe right) on any article in your Feed to move it here for later reading.",
                        color = ContagiousColors.TextMuted,
                        fontSize = 13.5.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onGoToFeed,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ContagiousColors.Emerald,
                            contentColor = ContagiousColors.OnEmerald
                        )
                    ) {
                        Text("Browse Feed", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "saved_controls") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SortBar(
                                selectedOption = config.savedSortOption,
                                onSelectSort = onSelectSort
                            )

                            if (config.aiPicksEnabled) {
                                AiPickFilterBar(
                                    selectedFilter = config.aiPickFilter,
                                    onSelectFilter = onSelectAiPickFilter
                                )
                            }

                            if (totalSavedCount >= 3 || uiState.savedSearchQuery.isNotBlank()) {
                                OutlinedTextField(
                                    value = uiState.savedSearchQuery,
                                    onValueChange = onSearchChange,
                                    placeholder = {
                                        Text(
                                            text = "Search saved articles…",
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
                                        if (uiState.savedSearchQuery.isNotEmpty()) {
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
                                        focusedBorderColor = ContagiousColors.Sky,
                                        unfocusedBorderColor = ContagiousColors.SurfaceBorder,
                                        focusedTextColor = ContagiousColors.TextPrimary,
                                        unfocusedTextColor = ContagiousColors.TextPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    if (savedArticles.isEmpty()) {
                        item(key = "saved_search_empty") {
                            val hasSearch = uiState.savedSearchQuery.isNotBlank()
                            val hasAiPickFilter = config.aiPicksEnabled && config.aiPickFilter != AiPickFilter.ALL
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 44.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = when {
                                            hasSearch -> "No saved articles matching \"${uiState.savedSearchQuery.trim()}\""
                                            hasAiPickFilter -> "No saved ${config.aiPickFilter.label} articles"
                                            else -> "No matching saved articles"
                                        },
                                        color = ContagiousColors.TextPrimary,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (hasSearch) {
                                            Button(
                                                onClick = { onSearchChange("") },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = ContagiousColors.Sky,
                                                    contentColor = ContagiousColors.OnSky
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
                                                Text("Show All", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = savedArticles,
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
                                onRemove = onRemoveSaved,
                                onOpenAuthorProfile = onOpenAuthorProfile,
                                onOpenCitations = onOpenCitations,
                                onShare = onShareArticle,
                                onSave = null,
                                onReturnToFeed = onReturnToFeed,
                                matchedWatchlistKeywords = matchedWatchlist,
                                highlightSearchQuery = uiState.savedSearchQuery,
                                savedNote = uiState.savedArticleNotes[article.id],
                                onEditNote = { editingNoteArticle = it },
                                aiPick = aiPick,
                                showAiPickBadge = config.aiPicksEnabled && config.showAiPickBadges,
                                onAiPickClick = onOpenAiPick,
                                fontScale = config.fontScale,
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }

                FloatingBackToTopButton(
                    visible = showBackToTopFab,
                    onClick = ::scrollToTop,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 16.dp)
                )
            }
        }
    }

    editingNoteArticle?.let { target ->
        val existingNote = uiState.savedArticleNotes[target.id].orEmpty()
        var draftNote by remember(target.id) { mutableStateOf(existingNote) }
        AlertDialog(
            onDismissRequest = { editingNoteArticle = null },
            containerColor = ContagiousColors.Surface,
            titleContentColor = ContagiousColors.TextPrimary,
            textContentColor = ContagiousColors.TextSecondary,
            title = {
                Text(
                    text = if (existingNote.isBlank()) "Add personal note" else "Edit note",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = target.title,
                        color = ContagiousColors.TextMuted,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    OutlinedTextField(
                        value = draftNote,
                        onValueChange = { next ->
                            if (next.length <= FeedConfig.MAX_SAVED_NOTE_LENGTH) {
                                draftNote = next
                            }
                        },
                        placeholder = {
                            Text(
                                text = "e.g. For Thursday journal club…",
                                color = ContagiousColors.TextMuted,
                                fontSize = 13.sp
                            )
                        },
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ContagiousColors.SurfaceElevated,
                            unfocusedContainerColor = ContagiousColors.SurfaceElevated,
                            focusedBorderColor = ContagiousColors.Sky,
                            unfocusedBorderColor = ContagiousColors.SurfaceBorder,
                            focusedTextColor = ContagiousColors.TextPrimary,
                            unfocusedTextColor = ContagiousColors.TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (existingNote.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    onUpdateArticleNote(target.id, "")
                                    editingNoteArticle = null
                                },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Delete note",
                                    color = ContagiousColors.Crimson,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                        Text(
                            text = "${draftNote.length}/${FeedConfig.MAX_SAVED_NOTE_LENGTH}",
                            color = ContagiousColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateArticleNote(target.id, draftNote)
                        editingNoteArticle = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ContagiousColors.Sky,
                        contentColor = ContagiousColors.OnSky
                    )
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteArticle = null }) {
                    Text("Cancel", color = ContagiousColors.TextMuted)
                }
            }
        )
    }
}
