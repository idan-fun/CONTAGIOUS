package com.contagious.app.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contagious.app.model.AiPickEntry
import com.contagious.app.model.Article
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.FeedEngine
import com.contagious.app.ui.theme.ContagiousColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiPickBottomSheet(
    article: Article,
    aiPick: AiPickEntry,
    onDismiss: () -> Unit,
    fontScale: Float = FeedConfig.DEFAULT_FONT_SCALE
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accentBg = if (aiPick.isBreakthrough) ContagiousColors.EmeraldContainer else ContagiousColors.SkyContainer
    val accentFg = if (aiPick.isBreakthrough) ContagiousColors.Emerald else ContagiousColors.Sky

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ContagiousColors.Surface,
        contentColor = ContagiousColors.TextPrimary
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "ai_pick_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = accentBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accentFg.copy(alpha = 0.45f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = accentFg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${aiPick.tierLabel} Pick",
                                color = ContagiousColors.TextPrimary,
                                fontSize = (17f * fontScale).sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${article.journalName} · ${FeedEngine.formatCompactDate(article.publishedDateIso)}",
                                color = ContagiousColors.TextMuted,
                                fontSize = (12f * fontScale).sp,
                                maxLines = 1,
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

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = article.title,
                        color = ContagiousColors.TextPrimary,
                        fontSize = (14.5f * fontScale).sp,
                        lineHeight = (20f * fontScale).sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = ContagiousColors.SurfaceBorder)
                }
            }

            item(key = "ai_pick_score_hero") {
                Surface(
                    color = accentBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accentFg.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "AI Triage Score",
                                color = ContagiousColors.TextSecondary,
                                fontSize = (11.5f * fontScale).sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${aiPick.score}",
                                    color = accentFg,
                                    fontSize = (28f * fontScale).sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = " / 100",
                                    color = ContagiousColors.TextMuted,
                                    fontSize = (13.5f * fontScale).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                        }

                        Surface(
                            color = accentFg,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = aiPick.tierLabel.uppercase(),
                                color = if (aiPick.isBreakthrough) ContagiousColors.OnEmerald else ContagiousColors.OnSky,
                                fontSize = (11f * fontScale).sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            item(key = "ai_pick_chips") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AiPickMetaChip(
                        label = aiPick.primaryDomainLabel,
                        containerColor = ContagiousColors.SurfaceElevated,
                        contentColor = ContagiousColors.TextPrimary,
                        borderColor = ContagiousColors.SurfaceBorder,
                        fontScale = fontScale
                    )
                    AiPickMetaChip(
                        label = aiPick.evidenceBasisLabel,
                        containerColor = ContagiousColors.SurfaceElevated,
                        contentColor = ContagiousColors.TextSecondary,
                        borderColor = ContagiousColors.SurfaceBorder,
                        fontScale = fontScale
                    )
                    AiPickMetaChip(
                        label = "Confidence: ${aiPick.confidenceLabel}",
                        containerColor = ContagiousColors.SurfaceElevated,
                        contentColor = ContagiousColors.TextSecondary,
                        borderColor = ContagiousColors.SurfaceBorder,
                        fontScale = fontScale
                    )
                    if (aiPick.isNegativeOrDeescalation) {
                        AiPickMetaChip(
                            label = "De-escalation / Non-inferiority",
                            containerColor = ContagiousColors.TeaGoldSurface,
                            contentColor = ContagiousColors.TeaGold,
                            borderColor = ContagiousColors.TeaGold.copy(alpha = 0.45f),
                            fontScale = fontScale
                        )
                    }
                }
            }

            aiPick.capAppliedLabel?.let { capLabel ->
                item(key = "ai_pick_cap") {
                    Surface(
                        color = ContagiousColors.SurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = ContagiousColors.TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Score cap applied: $capLabel",
                                color = ContagiousColors.TextSecondary,
                                fontSize = (12.5f * fontScale).sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (aiPick.shortReason.isNotBlank()) {
                item(key = "ai_pick_reason") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Why it was picked",
                            color = ContagiousColors.TextMuted,
                            fontSize = (11.5f * fontScale).sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = aiPick.shortReason,
                            color = ContagiousColors.TextPrimary,
                            fontSize = (13.5f * fontScale).sp,
                            lineHeight = (19.5f * fontScale).sp
                        )
                    }
                }
            }

            if (aiPick.evidenceCaveat.isNotBlank()) {
                item(key = "ai_pick_caveat") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Evidence caveat",
                            color = ContagiousColors.TextMuted,
                            fontSize = (11.5f * fontScale).sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = aiPick.evidenceCaveat,
                            color = ContagiousColors.TextSecondary,
                            fontSize = (13f * fontScale).sp,
                            lineHeight = (18.5f * fontScale).sp
                        )
                    }
                }
            }

            item(key = "ai_pick_footer") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = ContagiousColors.SurfaceBorder)
                    val scoredPart = aiPick.scoredAt.trim().takeIf { it.isNotEmpty() }?.let { "Scored $it · " } ?: ""
                    Text(
                        text = "${scoredPart}Independent automated triage; not clinical advice.",
                        color = ContagiousColors.TextMuted,
                        fontSize = (11.5f * fontScale).sp,
                        lineHeight = (16f * fontScale).sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AiPickMetaChip(
    label: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    fontScale: Float
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = (11.5f * fontScale).sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}
