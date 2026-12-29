package com.contagious.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contagious.app.model.Article
import com.contagious.app.model.CitingArticle
import com.contagious.app.model.FeedConfig
import com.contagious.app.ui.theme.ContagiousColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitationsBottomSheet(
    article: Article,
    citations: List<CitingArticle>,
    totalCount: Int,
    isLoading: Boolean,
    errorMessage: String?,
    onOpenCitingArticle: (CitingArticle) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    fontScale: Float = FeedConfig.DEFAULT_FONT_SCALE
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val displayTotal = maxOf(totalCount, article.citedByCount, citations.size)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ContagiousColors.Surface,
        contentColor = ContagiousColors.TextPrimary
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "citations_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = ContagiousColors.TeaGoldSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ContagiousColors.TeaGold.copy(alpha = 0.45f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.FormatQuote,
                                    contentDescription = null,
                                    tint = ContagiousColors.TeaGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cited by ($displayTotal)",
                                color = ContagiousColors.TextPrimary,
                                fontSize = (17f * fontScale).sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = article.title,
                                color = ContagiousColors.TextMuted,
                                fontSize = (12f * fontScale).sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = ContagiousColors.TextMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = ContagiousColors.SurfaceBorder)
                    if (!isLoading && errorMessage.isNullOrBlank() && displayTotal > citations.size && citations.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Showing ${citations.size} most recent of $displayTotal citing articles",
                            color = ContagiousColors.TextMuted,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            when {
                isLoading -> {
                    item(key = "citations_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(
                                    color = ContagiousColors.TeaGold,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Loading citing articles from Europe PMC…",
                                    color = ContagiousColors.TextMuted,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                !errorMessage.isNullOrBlank() -> {
                    item(key = "citations_error") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                color = ContagiousColors.TextSecondary,
                                fontSize = 13.sp
                            )
                            OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(10.dp)) {
                                Text("Retry", color = ContagiousColors.Emerald, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                citations.isEmpty() -> {
                    item(key = "citations_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Individual citing records are not indexed yet in Europe PMC.",
                                color = ContagiousColors.TextMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                else -> {
                    items(items = citations, key = { it.id }) { citing ->
                        Surface(
                            color = ContagiousColors.SurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) { onOpenCitingArticle(citing) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = citing.title,
                                        color = ContagiousColors.TextPrimary,
                                        fontSize = (13.5f * fontScale).sp,
                                        lineHeight = (19f * fontScale).sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Open citing article",
                                        tint = ContagiousColors.Sky,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = buildString {
                                        append(citing.journal)
                                        if (citing.pubYear.isNotBlank()) append(" · ${citing.pubYear}")
                                        if (citing.citedByCount > 0) append(" · ${citing.citedByCount} cites")
                                    },
                                    color = ContagiousColors.TeaGold,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = citing.authors,
                                    color = ContagiousColors.TextMuted,
                                    fontSize = (11.5f * fontScale).sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
