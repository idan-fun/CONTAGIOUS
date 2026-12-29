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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
    onOpenAuthorProfile: (Article) -> Unit,
    onOpenLastAuthorProfile: (Article) -> Unit = {},
    onOpenCitations: (Article) -> Unit = {},
    onReturnToFeed: (Article) -> Unit,
    onRemoveSaved: (Article) -> Unit,
    onShareSavedArticles: (List<Article>) -> Unit,
    onClearAllSaved: () -> Unit,
    onGoToFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val savedArticles = uiState.savedArticles
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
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
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${savedArticles.size} saved for later reading",
                            color = ContagiousColors.Sky,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (savedArticles.isNotEmpty()) {
                    TextButton(
                        onClick = { onShareSavedArticles(savedArticles) },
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
                        onClick = onClearAllSaved,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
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
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = if (selected) Color(0xFF04261B) else ContagiousColors.TextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = when (option) {
                                    SortOption.PUBLISH_DATE_DESC -> "Date"
                                    SortOption.IMPACT_FACTOR_DESC -> "Impact"
                                    SortOption.H_INDEX_DESC -> "h-index"
                                    SortOption.CITATIONS_DESC -> "Cites"
                                },
                                color = if (selected) Color(0xFF04261B) else ContagiousColors.TextSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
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
                        onOpenAuthorProfile = onOpenAuthorProfile,
                        onOpenLastAuthorProfile = onOpenLastAuthorProfile,
                        onOpenCitations = onOpenCitations,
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
}
