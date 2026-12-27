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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contagious.app.model.Article
import com.contagious.app.model.SortOption
import com.contagious.app.ui.ContagiousUiState
import com.contagious.app.ui.components.ArticleCard
import com.contagious.app.ui.theme.ContagiousColors
import kotlinx.coroutines.launch

@Composable
fun SavedScreen(
    uiState: ContagiousUiState,
    onSelectSort: (SortOption) -> Unit,
    onOpenFullText: (Article) -> Unit,
    onReturnToFeed: (Article) -> Unit,
    onRemoveSaved: (Article) -> Unit,
    onExportToGeminiNotebookUrls: (List<Article>) -> Unit,
    onExportToGeminiNotebookPrompt: (List<Article>) -> Unit,
    onShareToGeminiNotebook: (List<Article>) -> Unit,
    onClearAllSaved: () -> Unit,
    onGoToFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val savedArticles = uiState.savedArticles
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var showExportDialog by remember { mutableStateOf(false) }
    val isScrolledFromTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }

    fun scrollToTop() {
        coroutineScope.launch {
            if (listState.firstVisibleItemIndex > 12) {
                listState.scrollToItem(8)
            }
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(config.sortOption) {
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.animateScrollToItem(0)
        }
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
                        color = Color(0xFF0C2A3E),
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
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "${savedArticles.size} saved for later reading",
                            color = ContagiousColors.Sky,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (savedArticles.isNotEmpty()) {
                    TextButton(onClick = onClearAllSaved) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = null,
                            tint = Color(0xFFFDA4AF),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Clear",
                            color = Color(0xFFFDA4AF),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        if (savedArticles.isNotEmpty()) {
            // Export to Gemini Notebook banner button
            Surface(
                color = Color(0xFF0A2A36),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ContagiousColors.Emerald.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showExportDialog = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = ContagiousColors.Emerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Export to Gemini Notebook",
                            color = ContagiousColors.TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Create a new notebook & fetch full text for ${savedArticles.size} saved ${if (savedArticles.size == 1) "article" else "articles"}",
                            color = ContagiousColors.TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = if (selected) Color(0xFF04261B) else ContagiousColors.TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = option.label.removeSuffix(" ↓"),
                                color = if (selected) Color(0xFF04261B) else ContagiousColors.TextSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (savedArticles.isEmpty()) {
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
                        text = "Tap the Saved button on any article in your Feed to move it here for later reading.",
                        color = ContagiousColors.TextMuted,
                        fontSize = 13.5.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onGoToFeed,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ContagiousColors.Emerald,
                            contentColor = Color(0xFF04261B)
                        )
                    ) {
                        Text("Browse Feed", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(
                    items = savedArticles,
                    key = { _, article -> article.id }
                ) { index, article ->
                    ArticleCard(
                        article = article,
                        onOpenFullText = onOpenFullText,
                        onRemove = onRemoveSaved,
                        onScrollToTop = ::scrollToTop,
                        onSave = null,
                        onReturnToFeed = onReturnToFeed,
                        fontScale = config.fontScale,
                        canScrollToTop = index > 0 || isScrolledFromTop,
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    if (showExportDialog && savedArticles.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = ContagiousColors.Surface,
            titleContentColor = ContagiousColors.TextPrimary,
            textContentColor = ContagiousColors.TextSecondary,
            icon = {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = ContagiousColors.Emerald
                )
            },
            title = {
                Text(
                    text = "Export to Gemini Notebook",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Prepare ${savedArticles.size} saved ${if (savedArticles.size == 1) "article" else "articles"} for a new Gemini Notebook. Choose how you want to import full text:",
                        fontSize = 13.5.sp
                    )
                    Button(
                        onClick = {
                            showExportDialog = false
                            onExportToGeminiNotebookUrls(savedArticles)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ContagiousColors.Emerald,
                            contentColor = Color(0xFF04261B)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Copy Full-Text URLs & Open",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Text(
                        text = "Best for Gemini Notebook: tap Create New → Add sources → Website → Paste to fetch all full texts at once.",
                        color = ContagiousColors.TextMuted,
                        fontSize = 11.5.sp
                    )
                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            onExportToGeminiNotebookPrompt(savedArticles)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ContagiousColors.Sky.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = ContagiousColors.Sky
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Copy Fetch Prompt & Open",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            onShareToGeminiNotebook(savedArticles)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = ContagiousColors.TextPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Share Prompt to App…",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Cancel", color = ContagiousColors.TextMuted)
                }
            }
        )
    }
}
