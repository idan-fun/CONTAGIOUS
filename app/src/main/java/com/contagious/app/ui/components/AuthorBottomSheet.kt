package com.contagious.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contagious.app.model.AuthorPaper
import com.contagious.app.model.AuthorProfile
import com.contagious.app.model.FeedConfig
import com.contagious.app.ui.theme.ContagiousColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AuthorBottomSheet(
    profile: AuthorProfile,
    isLoading: Boolean,
    errorMessage: String?,
    onOpenUrl: (url: String, label: String) -> Unit,
    onOpenPaper: (AuthorPaper) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    fontScale: Float = FeedConfig.DEFAULT_FONT_SCALE
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ContagiousColors.Surface,
        contentColor = ContagiousColors.TextPrimary
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "author_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header: Flag-tinted author avatar + name + close button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = ContagiousColors.SurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ContagiousColors.Sky.copy(alpha = 0.45f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                FlagPersonIcon(
                                    countryCode = profile.countryCode,
                                    size = 26.dp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name,
                                color = ContagiousColors.TextPrimary,
                                fontSize = (17f * fontScale).sp,
                                lineHeight = (22f * fontScale).sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("First author")
                                    profile.countryCode?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                                },
                                color = ContagiousColors.TextMuted,
                                fontSize = 12.sp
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

                    // Institution / Affiliation
                    profile.affiliation?.takeIf { it.isNotBlank() }?.let { affiliation ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalance,
                                contentDescription = null,
                                tint = ContagiousColors.TextMuted,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = affiliation,
                                color = ContagiousColors.TextSecondary,
                                fontSize = (12.5f * fontScale).sp,
                                lineHeight = (18f * fontScale).sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Metrics strip (h-index, Papers, Citations)
                    val hasMetrics = (profile.hIndex ?: 0) > 0 ||
                        (profile.paperCount ?: 0) > 0 ||
                        (profile.citationCount ?: 0) > 0
                    if (hasMetrics) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            profile.hIndex?.takeIf { it > 0 }?.let { h ->
                                AuthorStatTile(
                                    label = "h-index",
                                    value = h.toString(),
                                    accentColor = ContagiousColors.Emerald,
                                    containerColor = ContagiousColors.EmeraldContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            profile.paperCount?.takeIf { it > 0 }?.let { count ->
                                AuthorStatTile(
                                    label = "Papers",
                                    value = formatAuthorCompactCount(count),
                                    accentColor = ContagiousColors.Sky,
                                    containerColor = ContagiousColors.SkyContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            profile.citationCount?.takeIf { it > 0 }?.let { cites ->
                                AuthorStatTile(
                                    label = "Citations",
                                    value = formatAuthorCompactCount(cites),
                                    accentColor = ContagiousColors.TeaGold,
                                    containerColor = ContagiousColors.TeaGoldSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // External researcher profile links
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AuthorProfileLinkChip(
                            label = "Semantic Scholar",
                            accentColor = ContagiousColors.Sky,
                            containerColor = ContagiousColors.SkyContainer,
                            onClick = { onOpenUrl(profile.semanticScholarUrl, "${profile.name} — Semantic Scholar") }
                        )
                        profile.orcidUrl?.let { orcidUrl ->
                            AuthorProfileLinkChip(
                                label = "ORCID",
                                accentColor = ContagiousColors.Emerald,
                                containerColor = ContagiousColors.EmeraldContainer,
                                onClick = { onOpenUrl(orcidUrl, "${profile.name} — ORCID") }
                            )
                        }
                        AuthorProfileLinkChip(
                            label = "PubMed",
                            accentColor = ContagiousColors.TextPrimary,
                            containerColor = ContagiousColors.SurfaceElevated,
                            onClick = { onOpenUrl(profile.pubMedUrl, "${profile.name} — PubMed") }
                        )
                        AuthorProfileLinkChip(
                            label = "Google Scholar",
                            accentColor = ContagiousColors.TextPrimary,
                            containerColor = ContagiousColors.SurfaceElevated,
                            onClick = { onOpenUrl(profile.googleScholarUrl, "${profile.name} — Google Scholar") }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = ContagiousColors.SurfaceBorder)
                    Spacer(modifier = Modifier.height(10.dp))

                    // Publications section heading
                    val sectionTitle = if (profile.isNameSearchFallback) {
                        "Matching papers in Europe PMC"
                    } else {
                        "Other recent publications"
                    }
                    Text(
                        text = sectionTitle,
                        color = ContagiousColors.TextPrimary,
                        fontSize = (13.5f * fontScale).sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (profile.isNameSearchFallback && !isLoading && profile.papers.isNotEmpty()) {
                        Text(
                            text = "Matched by author name (no ORCID or Semantic Scholar ID indexed yet)",
                            color = ContagiousColors.TextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }

            when {
                isLoading -> {
                    item(key = "author_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(
                                    color = ContagiousColors.Sky,
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Loading author metrics & publications…",
                                    color = ContagiousColors.TextMuted,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                }

                !errorMessage.isNullOrBlank() && profile.papers.isEmpty() -> {
                    item(key = "author_error") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                color = ContagiousColors.TextSecondary,
                                fontSize = 12.5.sp
                            )
                            OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(10.dp)) {
                                Text("Retry", color = ContagiousColors.Emerald, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                profile.papers.isEmpty() -> {
                    item(key = "author_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No other publications found yet — use the profile links above to browse.",
                                color = ContagiousColors.TextMuted,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }

                else -> {
                    items(items = profile.papers, key = { it.id }) { paper ->
                        Surface(
                            color = ContagiousColors.SurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) { onOpenPaper(paper) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = paper.title,
                                        color = ContagiousColors.TextPrimary,
                                        fontSize = (13f * fontScale).sp,
                                        lineHeight = (18.5f * fontScale).sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Open publication",
                                        tint = ContagiousColors.Sky,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = buildString {
                                        append(paper.journal)
                                        if (paper.pubYear.isNotBlank()) append(" · ${paper.pubYear}")
                                        if (paper.citedByCount > 0) append(" · ${formatAuthorCompactCount(paper.citedByCount)} cites")
                                    },
                                    color = ContagiousColors.TeaGold,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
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

@Composable
private fun AuthorStatTile(
    label: String,
    value: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = accentColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = label,
                color = ContagiousColors.TextMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AuthorProfileLinkChip(
    label: String,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open $label",
                tint = accentColor,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

private fun formatAuthorCompactCount(count: Int): String = when {
    count >= 1000 -> String.format(Locale.US, "%.1fk", count / 1000.0)
    else -> count.toString()
}
