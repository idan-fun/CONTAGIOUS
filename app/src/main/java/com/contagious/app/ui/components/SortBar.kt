package com.contagious.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contagious.app.model.AiPickFilter
import com.contagious.app.model.SortOption
import com.contagious.app.ui.theme.ContagiousColors

/**
 * Shared descending sort bar used identically by FeedScreen and SavedScreen.
 */
@Composable
fun SortBar(
    selectedOption: SortOption,
    onSelectSort: (SortOption) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SortOption.entries.forEach { option ->
            val isSelected = selectedOption == option
            val label = when (option) {
                SortOption.PUBLISH_DATE_DESC -> "Date"
                SortOption.IMPACT_FACTOR_DESC -> "Impact"
                SortOption.H_INDEX_DESC -> "h-index"
                SortOption.CITATIONS_DESC -> "Cites"
            }
            Surface(
                color = if (isSelected) ContagiousColors.Emerald else ContagiousColors.Surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (isSelected) ContagiousColors.Emerald else ContagiousColors.SurfaceBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .semantics {
                        selected = isSelected
                        contentDescription = "Sort by ${option.label}"
                    }
                    .clickable(role = Role.Tab) { onSelectSort(option) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = null,
                        tint = if (isSelected) ContagiousColors.OnEmerald else ContagiousColors.TextMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = label,
                        color = if (isSelected) ContagiousColors.OnEmerald else ContagiousColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Compact segmented filter bar for AI Picks (All · AI Picks · Breakthrough),
 * shared by FeedScreen and SavedScreen when AI Picks are enabled.
 */
@Composable
fun AiPickFilterBar(
    selectedFilter: AiPickFilter,
    onSelectFilter: (AiPickFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AiPickFilter.entries.forEach { filter ->
            val isSelected = selectedFilter == filter
            val selectedBg = when (filter) {
                AiPickFilter.ALL -> ContagiousColors.SurfaceElevated
                AiPickFilter.AI_PICKS -> ContagiousColors.SkyContainer
                AiPickFilter.BREAKTHROUGH_ONLY -> ContagiousColors.EmeraldContainer
            }
            val selectedFg = when (filter) {
                AiPickFilter.ALL -> ContagiousColors.TextPrimary
                AiPickFilter.AI_PICKS -> ContagiousColors.Sky
                AiPickFilter.BREAKTHROUGH_ONLY -> ContagiousColors.Emerald
            }
            val selectedBorder = when (filter) {
                AiPickFilter.ALL -> ContagiousColors.TextMuted.copy(alpha = 0.6f)
                AiPickFilter.AI_PICKS -> ContagiousColors.Sky.copy(alpha = 0.7f)
                AiPickFilter.BREAKTHROUGH_ONLY -> ContagiousColors.Emerald.copy(alpha = 0.75f)
            }
            Surface(
                color = if (isSelected) selectedBg else ContagiousColors.Surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    width = if (isSelected) 1.25.dp else 1.dp,
                    color = if (isSelected) selectedBorder else ContagiousColors.SurfaceBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .semantics {
                        selected = isSelected
                        contentDescription = "Filter by ${filter.label}"
                    }
                    .clickable(role = Role.Tab) { onSelectFilter(filter) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (filter != AiPickFilter.ALL) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (isSelected) selectedFg else ContagiousColors.TextMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = filter.label,
                        color = if (isSelected) selectedFg else ContagiousColors.TextSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Single floating "Back to Top" button replacing repeated per-card Back-to-Top icon buttons.
 */
@Composable
fun FloatingBackToTopButton(
    visible: Boolean,
    hasNewArticlesAbove: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.85f),
        exit = fadeOut() + scaleOut(targetScale = 0.85f),
        modifier = modifier
    ) {
        Box {
            Surface(
                color = if (hasNewArticlesAbove) ContagiousColors.Emerald else ContagiousColors.SurfaceElevated,
                shape = CircleShape,
                shadowElevation = 6.dp,
                border = BorderStroke(
                    1.dp,
                    if (hasNewArticlesAbove) ContagiousColors.Emerald else ContagiousColors.SurfaceBorder
                ),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .semantics {
                        contentDescription = if (hasNewArticlesAbove) {
                            "New articles above — return to top"
                        } else {
                            "Return to top"
                        }
                    }
                    .clickable(role = Role.Button, onClick = onClick)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.VerticalAlignTop,
                        contentDescription = null,
                        tint = if (hasNewArticlesAbove) ContagiousColors.OnEmerald else ContagiousColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (hasNewArticlesAbove) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-1).dp, y = 1.dp)
                        .size(10.dp)
                        .background(ContagiousColors.Sky, CircleShape)
                )
            }
        }
    }
}
