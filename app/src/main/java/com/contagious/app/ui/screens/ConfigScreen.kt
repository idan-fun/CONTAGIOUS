package com.contagious.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contagious.app.R
import com.contagious.app.model.AiPickFilter
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.ThemeMode
import com.contagious.app.ui.ContagiousUiState
import com.contagious.app.ui.components.AiPickFilterBar
import com.contagious.app.ui.components.JournalLogoBadge
import com.contagious.app.ui.components.buildFormattedAbstract
import com.contagious.app.ui.theme.ContagiousColors
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt

private val DAY_PRESETS = listOf(7, 14, 30, 60, 90, 180, 365)
private val FONT_PRESETS = listOf(
    0.85f to "Small (85%)",
    1.00f to "Normal (100%)",
    1.15f to "Large (115%)",
    1.30f to "XL (130%)"
)

private enum class JournalViewFilter {
    ALL,
    OPEN_ACCESS,
    SPECIALTY;

    fun displayLabel(specialtyLabel: String): String = when (this) {
        ALL -> "All"
        OPEN_ACCESS -> "Open Access"
        SPECIALTY -> specialtyLabel
    }
}

// Quadratic slider mapping gives fine control over short retention windows (1–30d) while spanning 1..365d
private fun daysToSliderPosition(days: Int): Float {
    val clamped = days.coerceIn(FeedConfig.MIN_DAYS, FeedConfig.MAX_DAYS)
    val span = (FeedConfig.MAX_DAYS - FeedConfig.MIN_DAYS).toFloat()
    return sqrt(((clamped - FeedConfig.MIN_DAYS) / span).coerceIn(0f, 1f))
}

private fun sliderPositionToDays(pos: Float): Int {
    val t = pos.coerceIn(0f, 1f)
    val span = (FeedConfig.MAX_DAYS - FeedConfig.MIN_DAYS).toFloat()
    return (FeedConfig.MIN_DAYS + (t * t * span)).roundToInt()
        .coerceIn(FeedConfig.MIN_DAYS, FeedConfig.MAX_DAYS)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfigScreen(
    uiState: ContagiousUiState,
    onToggleCategory: (String) -> Unit,
    onSelectAllCategories: () -> Unit,
    onClearCategories: () -> Unit,
    onToggleJournal: (String) -> Unit,
    onSelectAllJournals: () -> Unit,
    onSelectHighImpactJournals: () -> Unit,
    onClearJournals: () -> Unit,
    onAddWatchlistKeyword: (String) -> Unit = {},
    onRemoveWatchlistKeyword: (String) -> Unit = {},
    onClearWatchlistKeywords: () -> Unit = {},
    onSetWatchlistNotificationsEnabled: (Boolean) -> Unit = {},
    onSetMaxDays: (Int) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetOnlyWithAbstract: (Boolean) -> Unit,
    onSetHideLettersAndEditorials: (Boolean) -> Unit = {},
    onSetAiPicksEnabled: (Boolean) -> Unit = {},
    onSetShowAiPickBadges: (Boolean) -> Unit = {},
    onSetAiPickFilter: (AiPickFilter) -> Unit = {},
    onRefreshAiPicks: () -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit,
    onRestoreRemoved: () -> Unit,
    onApplyAndBack: () -> Unit,
    onBuyMeATea: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    var watchlistExpanded by rememberSaveable { mutableStateOf(false) }
    var watchlistDraft by rememberSaveable { mutableStateOf("") }
    var categoriesExpanded by rememberSaveable { mutableStateOf(false) }
    var journalsExpanded by rememberSaveable { mutableStateOf(false) }
    var extraJournalSearchQuery by rememberSaveable { mutableStateOf("") }
    var journalSearchQuery by rememberSaveable { mutableStateOf("") }
    var journalViewFilter by rememberSaveable { mutableStateOf(JournalViewFilter.ALL) }

    val totalCategories = ContagiousCatalog.categories.size
    val defaultJournalCount = ContagiousCatalog.defaultJournals.size
    val optionalJournalCount = ContagiousCatalog.optionalJournals.size
    val addedOptionalJournals = remember(config.selectedJournalIds) {
        ContagiousCatalog.optionalJournals.filter { it.id in config.selectedJournalIds }
    }

    val watchlistSummary = when (config.watchlistKeywords.size) {
        0 -> "None"
        1 -> "1 pinned"
        else -> "${config.watchlistKeywords.size} pinned"
    }
    val categorySummary = when (config.selectedCategoryIds.size) {
        0 -> "All (unfiltered)"
        totalCategories -> "All $totalCategories"
        else -> "${config.selectedCategoryIds.size} of $totalCategories"
    }
    val journalSummary = when {
        config.selectedJournalIds.isEmpty() -> "Default ($defaultJournalCount)"
        addedOptionalJournals.isNotEmpty() ->
            "${config.selectedJournalIds.size} (+${addedOptionalJournals.size} extra)"
        config.selectedJournalIds.size == defaultJournalCount -> "Default ($defaultJournalCount)"
        else -> "${config.selectedJournalIds.size} of $defaultJournalCount"
    }

    val optionalJournalMatches = remember(extraJournalSearchQuery) {
        ContagiousCatalog.searchOptionalJournals(extraJournalSearchQuery, limit = 8)
    }

    val filteredJournals = remember(journalSearchQuery, journalViewFilter, addedOptionalJournals) {
        val q = journalSearchQuery.trim().lowercase()
        val baseList = ContagiousCatalog.defaultJournals + addedOptionalJournals
        baseList.filter { j ->
            val matchesFilter = when (journalViewFilter) {
                JournalViewFilter.ALL -> true
                JournalViewFilter.OPEN_ACCESS -> j.isOpenAccess
                JournalViewFilter.SPECIALTY -> !j.isGeneralMedicine
            }
            val matchesQuery = q.isEmpty() ||
                j.name.lowercase().contains(q) ||
                j.publisher.lowercase().contains(q) ||
                j.shortCode.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ContagiousColors.Canvas)
    ) {
        // Header Bar — changes save immediately, button clearly returns to Feed with live count
        Surface(
            color = ContagiousColors.Surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Feed Configuration",
                        color = ContagiousColors.TextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Changes save automatically",
                        color = ContagiousColors.TextMuted,
                        fontSize = 12.sp
                    )
                }
                Button(
                    onClick = onApplyAndBack,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ContagiousColors.Emerald,
                        contentColor = ContagiousColors.OnEmerald
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Done", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Appearance / Theme Mode
            item(key = "theme_mode") {
                SectionCard(
                    title = "Appearance",
                    subtitle = "Choose dark, paper-light, or follow your device theme"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val isSelected = config.themeMode == mode
                            val icon = when (mode) {
                                ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                ThemeMode.DARK -> Icons.Default.DarkMode
                                ThemeMode.LIGHT -> Icons.Default.LightMode
                            }
                            Surface(
                                color = if (isSelected) ContagiousColors.Emerald else ContagiousColors.SurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) ContagiousColors.Emerald else ContagiousColors.SurfaceBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .semantics { selected = isSelected }
                                    .clickable(role = Role.RadioButton) { onSetThemeMode(mode) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) ContagiousColors.OnEmerald else ContagiousColors.TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = mode.label,
                                        color = if (isSelected) ContagiousColors.OnEmerald else ContagiousColors.TextSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Maximum Days to Keep Entry in Feed (non-linear slider)
            item(key = "max_days") {
                SectionCard(
                    title = "Maximum Article Age in Feed",
                    subtitle = "Automatically remove entries older than this many days"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Keep entries up to",
                            color = ContagiousColors.TextSecondary,
                            fontSize = 13.5.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onSetMaxDays(config.maxDaysToKeep - 1) },
                                enabled = config.maxDaysToKeep > FeedConfig.MIN_DAYS
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Decrease days",
                                    tint = ContagiousColors.Emerald
                                )
                            }
                            Surface(
                                color = ContagiousColors.SurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ContagiousColors.Emerald.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "${config.maxDaysToKeep} ${if (config.maxDaysToKeep == 1) "day" else "days"}",
                                    color = ContagiousColors.Emerald,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            IconButton(
                                onClick = { onSetMaxDays(config.maxDaysToKeep + 1) },
                                enabled = config.maxDaysToKeep < FeedConfig.MAX_DAYS
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Increase days",
                                    tint = ContagiousColors.Emerald
                                )
                            }
                        }
                    }

                    Slider(
                        value = daysToSliderPosition(config.maxDaysToKeep),
                        onValueChange = { pos -> onSetMaxDays(sliderPositionToDays(pos)) },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = ContagiousColors.Emerald,
                            activeTrackColor = ContagiousColors.Emerald,
                            inactiveTrackColor = ContagiousColors.SurfaceBorder
                        )
                    )

                    SingleLineOrWrapRow(
                        horizontalGap = 4.dp,
                        verticalGap = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DAY_PRESETS.forEach { preset ->
                            val isSelected = config.maxDaysToKeep == preset
                            Surface(
                                color = if (isSelected) ContagiousColors.Emerald else ContagiousColors.SurfaceElevated,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) ContagiousColors.Emerald else ContagiousColors.SurfaceBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .semantics { selected = isSelected }
                                    .clickable(role = Role.Button) { onSetMaxDays(preset) }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "${preset}d",
                                        color = if (isSelected) ContagiousColors.OnEmerald else ContagiousColors.TextSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Content Filters (single TalkBack switch target per row)
            item(key = "only_with_abstract") {
                SectionCard(
                    title = "Content Filters",
                    subtitle = "Focus your feed on full original research, trials, reviews & guidelines"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .toggleable(
                                value = config.onlyWithAbstract,
                                role = Role.Switch,
                                onValueChange = onSetOnlyWithAbstract
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Only show articles with abstract or summary",
                                color = ContagiousColors.TextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Hides advance notices & items with no published abstract or excerpt",
                                color = ContagiousColors.TextMuted,
                                fontSize = 11.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = config.onlyWithAbstract,
                            onCheckedChange = null,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ContagiousColors.OnEmerald,
                                checkedTrackColor = ContagiousColors.Emerald,
                                uncheckedThumbColor = ContagiousColors.TextMuted,
                                uncheckedTrackColor = ContagiousColors.SurfaceElevated,
                                uncheckedBorderColor = ContagiousColors.SurfaceBorder
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .toggleable(
                                value = config.hideLettersAndEditorials,
                                role = Role.Switch,
                                onValueChange = onSetHideLettersAndEditorials
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hide letters & editorials",
                                color = ContagiousColors.TextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Excludes letters to the editor, replies, comments & editorial pieces",
                                color = ContagiousColors.TextMuted,
                                fontSize = 11.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = config.hideLettersAndEditorials,
                            onCheckedChange = null,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ContagiousColors.OnEmerald,
                                checkedTrackColor = ContagiousColors.Emerald,
                                uncheckedThumbColor = ContagiousColors.TextMuted,
                                uncheckedTrackColor = ContagiousColors.SurfaceElevated,
                                uncheckedBorderColor = ContagiousColors.SurfaceBorder
                            )
                        )
                    }
                }
            }

            // 3b. AI Picks
            item(key = "ai_picks") {
                SectionCard(
                    title = "AI Picks",
                    subtitle = "Highlight breakthrough and watchlist papers from the rolling 12-month triage index"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .toggleable(
                                value = config.aiPicksEnabled,
                                role = Role.Switch,
                                onValueChange = onSetAiPicksEnabled
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable AI Picks",
                                color = ContagiousColors.TextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Fetches triage scores and shows the AI Picks filter bar",
                                color = ContagiousColors.TextMuted,
                                fontSize = 11.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = config.aiPicksEnabled,
                            onCheckedChange = null,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ContagiousColors.OnEmerald,
                                checkedTrackColor = ContagiousColors.Emerald,
                                uncheckedThumbColor = ContagiousColors.TextMuted,
                                uncheckedTrackColor = ContagiousColors.SurfaceElevated,
                                uncheckedBorderColor = ContagiousColors.SurfaceBorder
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (config.aiPicksEnabled) 1f else 0.45f)
                            .clip(RoundedCornerShape(12.dp))
                            .toggleable(
                                value = config.showAiPickBadges,
                                enabled = config.aiPicksEnabled,
                                role = Role.Switch,
                                onValueChange = onSetShowAiPickBadges
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Show AI Pick badges on cards",
                                color = ContagiousColors.TextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Display tappable Breakthrough & Watchlist score pills",
                                color = ContagiousColors.TextMuted,
                                fontSize = 11.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = config.showAiPickBadges,
                            onCheckedChange = null,
                            enabled = config.aiPicksEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ContagiousColors.OnEmerald,
                                checkedTrackColor = ContagiousColors.Emerald,
                                uncheckedThumbColor = ContagiousColors.TextMuted,
                                uncheckedTrackColor = ContagiousColors.SurfaceElevated,
                                uncheckedBorderColor = ContagiousColors.SurfaceBorder
                            )
                        )
                    }

                    if (config.aiPicksEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Default AI Picks filter",
                            color = ContagiousColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        AiPickFilterBar(
                            selectedFilter = config.aiPickFilter,
                            onSelectFilter = onSetAiPickFilter
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val updatedDate = uiState.aiPicksUpdatedAt
                                ?.substringBefore('T')
                                ?.takeIf { it.isNotBlank() }
                            val statusText = when {
                                uiState.isRefreshingAiPicks && uiState.aiPicksCount == 0 -> "Loading AI Picks…"
                                uiState.aiPicksCount > 0 && updatedDate != null ->
                                    "${uiState.aiPicksCount} picks loaded · Updated $updatedDate"
                                uiState.aiPicksCount > 0 ->
                                    "${uiState.aiPicksCount} picks loaded"
                                else -> "No AI Picks loaded yet"
                            }
                            Text(
                                text = statusText,
                                color = ContagiousColors.TextMuted,
                                fontSize = 11.5.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            OutlinedButton(
                                onClick = onRefreshAiPicks,
                                enabled = !uiState.isRefreshingAiPicks,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                if (uiState.isRefreshingAiPicks) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = ContagiousColors.Emerald
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Refresh AI Picks",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // 4. Reading Font Size
            item(key = "font_size") {
                val pct = (config.fontScale * 100f).roundToInt()
                SectionCard(
                    title = "Reading Font Size",
                    subtitle = "Scale article titles, authors, abstracts & sheets"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Text scale",
                            color = ContagiousColors.TextSecondary,
                            fontSize = 13.5.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onSetFontScale(config.fontScale - 0.05f) },
                                enabled = config.fontScale > FeedConfig.MIN_FONT_SCALE + 0.01f
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Decrease font size",
                                    tint = ContagiousColors.Emerald
                                )
                            }
                            Surface(
                                color = ContagiousColors.SurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ContagiousColors.Emerald.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "$pct%",
                                    color = ContagiousColors.Emerald,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            IconButton(
                                onClick = { onSetFontScale(config.fontScale + 0.05f) },
                                enabled = config.fontScale < FeedConfig.MAX_FONT_SCALE - 0.01f
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Increase font size",
                                    tint = ContagiousColors.Emerald
                                )
                            }
                        }
                    }

                    Slider(
                        value = config.fontScale,
                        onValueChange = { stepped ->
                            val rounded = (stepped * 20f).roundToInt() / 20f
                            onSetFontScale(rounded)
                        },
                        valueRange = FeedConfig.MIN_FONT_SCALE..FeedConfig.MAX_FONT_SCALE,
                        colors = SliderDefaults.colors(
                            thumbColor = ContagiousColors.Emerald,
                            activeTrackColor = ContagiousColors.Emerald,
                            inactiveTrackColor = ContagiousColors.SurfaceBorder
                        )
                    )

                    SingleLineOrWrapRow(
                        horizontalGap = 4.dp,
                        verticalGap = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FONT_PRESETS.forEach { (scale, label) ->
                            val isSelected = kotlin.math.abs(config.fontScale - scale) < 0.03f
                            Surface(
                                color = if (isSelected) ContagiousColors.Emerald else ContagiousColors.SurfaceElevated,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) ContagiousColors.Emerald else ContagiousColors.SurfaceBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .semantics { selected = isSelected }
                                    .clickable(role = Role.Button) { onSetFontScale(scale) }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) ContagiousColors.OnEmerald else ContagiousColors.TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = ContagiousColors.SurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Preview Article Title",
                                color = ContagiousColors.TextPrimary,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = (17.5f * config.fontScale).sp,
                                    lineHeight = (23.5f * config.fontScale).sp
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val headingColor = ContagiousColors.TextPrimary
                            Text(
                                text = buildFormattedAbstract(
                                    "Background: Sample abstract preview at $pct% scale.",
                                    headingColor
                                ),
                                color = ContagiousColors.TextSecondary,
                                fontSize = (13.5f * config.fontScale).sp,
                                lineHeight = (20.5f * config.fontScale).sp
                            )
                        }
                    }
                }
            }

            // 5. Collapsible Keyword Watchlist
            item(key = "watchlist") {
                CollapsibleSectionCard(
                    title = "Keyword Watchlist",
                    subtitle = "Pin pathogens, drugs, or topics to highlight & filter in Feed",
                    badgeText = watchlistSummary,
                    expanded = watchlistExpanded,
                    onToggleExpanded = { watchlistExpanded = !watchlistExpanded }
                ) {
                    val canAdd = watchlistDraft.trim().length >= 2 &&
                        config.watchlistKeywords.size < FeedConfig.MAX_WATCHLIST_KEYWORDS
                    fun submitDraft() {
                        val trimmed = watchlistDraft.trim()
                        if (trimmed.length >= 2 && config.watchlistKeywords.size < FeedConfig.MAX_WATCHLIST_KEYWORDS) {
                            onAddWatchlistKeyword(trimmed)
                            watchlistDraft = ""
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = watchlistDraft,
                            onValueChange = { if (it.length <= 48) watchlistDraft = it },
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = "e.g. H5N1, Candida auris, lenacapavir…",
                                    color = ContagiousColors.TextMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitDraft() }),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ContagiousColors.SurfaceElevated,
                                unfocusedContainerColor = ContagiousColors.SurfaceElevated,
                                focusedBorderColor = ContagiousColors.TeaGold,
                                unfocusedBorderColor = ContagiousColors.SurfaceBorder,
                                focusedTextColor = ContagiousColors.TextPrimary,
                                unfocusedTextColor = ContagiousColors.TextPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { submitDraft() },
                            enabled = canAdd,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ContagiousColors.TeaGold,
                                contentColor = ContagiousColors.OnEmerald
                            )
                        ) {
                            Text("Add", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (config.watchlistKeywords.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            config.watchlistKeywords.forEach { keyword ->
                                Surface(
                                    color = ContagiousColors.TeaGoldSurface,
                                    border = BorderStroke(1.dp, ContagiousColors.TeaGold.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 9.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = ContagiousColors.TeaGold,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = keyword,
                                            color = ContagiousColors.OnTeaGoldSurface,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove $keyword",
                                            tint = ContagiousColors.OnTeaGoldSurface,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(role = Role.Button) {
                                                    onRemoveWatchlistKeyword(keyword)
                                                }
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${config.watchlistKeywords.size} of ${FeedConfig.MAX_WATCHLIST_KEYWORDS} keywords",
                                color = ContagiousColors.TextMuted,
                                fontSize = 11.5.sp
                            )
                            TextButton(onClick = onClearWatchlistKeywords) {
                                Text("Clear all", color = ContagiousColors.TextMuted)
                            }
                        }
                    } else {
                        Text(
                            text = "Pinned terms add a gold ★ badge to matching articles and unlock a 1-tap Watchlist filter on Feed.",
                            color = ContagiousColors.TextMuted,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val hasKeywords = config.watchlistKeywords.isNotEmpty()
                    val notificationsChecked = config.watchlistNotificationsEnabled && hasKeywords
                    Surface(
                        color = ContagiousColors.SurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (notificationsChecked) ContagiousColors.TeaGold.copy(alpha = 0.55f) else ContagiousColors.SurfaceBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .toggleable(
                                    value = notificationsChecked,
                                    enabled = hasKeywords,
                                    role = Role.Switch,
                                    onValueChange = onSetWatchlistNotificationsEnabled
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Daily Watchlist alert",
                                    color = if (hasKeywords) ContagiousColors.TextPrimary else ContagiousColors.TextMuted,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (hasKeywords) {
                                        "Quiet daily check — notifies only when new papers match your pinned keywords"
                                    } else {
                                        "Pin at least one keyword above to enable daily alerts"
                                    },
                                    color = ContagiousColors.TextMuted,
                                    fontSize = 11.5.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = notificationsChecked,
                                onCheckedChange = null,
                                enabled = hasKeywords,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ContagiousColors.OnTeaGold,
                                    checkedTrackColor = ContagiousColors.TeaGold,
                                    uncheckedThumbColor = ContagiousColors.TextMuted,
                                    uncheckedTrackColor = ContagiousColors.Surface,
                                    uncheckedBorderColor = ContagiousColors.SurfaceBorder
                                )
                            )
                        }
                    }
                }
            }

            // 6. Collapsible Specialty Topics
            item(key = "categories") {
                CollapsibleSectionCard(
                    title = com.contagious.app.specialty.ActiveSpecialty.current.topicsSectionTitle,
                    subtitle = "Select specialties to follow (empty includes all)",
                    badgeText = categorySummary,
                    expanded = categoriesExpanded,
                    onToggleExpanded = { categoriesExpanded = !categoriesExpanded }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onSelectAllCategories) {
                            Text("All", color = ContagiousColors.Emerald, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = onClearCategories) {
                            Text("Clear", color = ContagiousColors.TextMuted)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContagiousCatalog.categories.forEach { category ->
                            val checked = category.id in config.selectedCategoryIds
                            Surface(
                                color = if (checked) ContagiousColors.SelectedCategorySurface else ContagiousColors.SurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (checked) ContagiousColors.Emerald.copy(alpha = 0.7f) else ContagiousColors.SurfaceBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .toggleable(
                                        value = checked,
                                        role = Role.Checkbox,
                                        onValueChange = { onToggleCategory(category.id) }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = null,
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = ContagiousColors.Emerald,
                                            checkmarkColor = ContagiousColors.OnEmerald,
                                            uncheckedColor = ContagiousColors.TextMuted
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = category.name,
                                            color = ContagiousColors.TextPrimary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = category.description,
                                            color = ContagiousColors.TextMuted,
                                            fontSize = 11.5.sp,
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

            // 6. Collapsible & Searchable Leading Journals
            item(key = "journals") {
                CollapsibleSectionCard(
                    title = "Leading Journals",
                    subtitle = "Select default ${com.contagious.app.specialty.ActiveSpecialty.current.disciplineName.lowercase()} journals or add more medical & life science titles",
                    badgeText = journalSummary,
                    expanded = journalsExpanded,
                    onToggleExpanded = { journalsExpanded = !journalsExpanded }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Type-ahead finder for optional medical & life science journals
                        if (optionalJournalCount > 0) {
                            Surface(
                                color = ContagiousColors.SurfaceElevated,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ContagiousColors.Emerald.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Add medical & life science journals",
                                            color = ContagiousColors.TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            color = ContagiousColors.EmeraldContainer,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = "$optionalJournalCount more",
                                                color = ContagiousColors.Emerald,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = extraJournalSearchQuery,
                                        onValueChange = { extraJournalSearchQuery = it },
                                        placeholder = {
                                            Text(
                                                text = "Type a journal (e.g., Nature, Cell, BMJ, Pediatrics)…",
                                                color = ContagiousColors.TextMuted,
                                                fontSize = 12.5.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                tint = ContagiousColors.Emerald,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        trailingIcon = {
                                            if (extraJournalSearchQuery.isNotEmpty()) {
                                                IconButton(onClick = { extraJournalSearchQuery = "" }) {
                                                    Icon(
                                                        imageVector = Icons.Default.Clear,
                                                        contentDescription = "Clear journal finder",
                                                        tint = ContagiousColors.TextMuted,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                            }
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = ContagiousColors.Canvas,
                                            unfocusedContainerColor = ContagiousColors.Canvas,
                                            focusedBorderColor = ContagiousColors.Emerald,
                                            unfocusedBorderColor = ContagiousColors.SurfaceBorder,
                                            focusedTextColor = ContagiousColors.TextPrimary,
                                            unfocusedTextColor = ContagiousColors.TextPrimary
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    if (extraJournalSearchQuery.isNotBlank()) {
                                        if (optionalJournalMatches.isEmpty()) {
                                            val qLower = extraJournalSearchQuery.trim().lowercase()
                                            val matchingDefaults = ContagiousCatalog.defaultJournals.filter { j ->
                                                j.name.lowercase().contains(qLower) ||
                                                    j.shortCode.lowercase().contains(qLower)
                                            }.take(2)
                                            val emptyText = if (matchingDefaults.isNotEmpty()) {
                                                val names = matchingDefaults.joinToString(", ") { it.name }
                                                "Already in your default journals list below ($names)"
                                            } else {
                                                "No additional journals matching \"${extraJournalSearchQuery.trim()}\""
                                            }
                                            Text(
                                                text = emptyText,
                                                color = ContagiousColors.TextMuted,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        } else {
                                            val scopeBadgeLabel = com.contagious.app.specialty.ActiveSpecialty.current.generalMedicineScopeBadgeLabel
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                optionalJournalMatches.forEach { journal ->
                                                    val isAdded = journal.id in config.selectedJournalIds
                                                    Surface(
                                                        color = if (isAdded) ContagiousColors.SelectedJournalSurface else ContagiousColors.Canvas,
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(
                                                            1.dp,
                                                            if (isAdded) ContagiousColors.Emerald.copy(alpha = 0.65f) else ContagiousColors.SurfaceBorder
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable {
                                                                onToggleJournal(journal.id)
                                                                if (!isAdded) {
                                                                    extraJournalSearchQuery = ""
                                                                }
                                                            }
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            JournalLogoBadge(
                                                                journal = journal,
                                                                fallbackTitle = journal.name,
                                                                size = 34.dp
                                                            )
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = journal.name,
                                                                    color = ContagiousColors.TextPrimary,
                                                                    fontSize = 13.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    text = buildString {
                                                                        append(journal.publisher)
                                                                        append(" · IF %.1f".format(journal.impactFactor))
                                                                        if (journal.isGeneralMedicine) append(" · $scopeBadgeLabel")
                                                                    },
                                                                    color = ContagiousColors.TextMuted,
                                                                    fontSize = 11.sp,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Surface(
                                                                color = if (isAdded) ContagiousColors.EmeraldContainer else ContagiousColors.SkyContainer,
                                                                shape = RoundedCornerShape(999.dp)
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Icon(
                                                                        imageVector = if (isAdded) Icons.Default.Check else Icons.Default.Add,
                                                                        contentDescription = null,
                                                                        tint = if (isAdded) ContagiousColors.Emerald else ContagiousColors.Sky,
                                                                        modifier = Modifier.size(13.dp)
                                                                    )
                                                                    Spacer(modifier = Modifier.width(3.dp))
                                                                    Text(
                                                                        text = if (isAdded) "Added" else "Add",
                                                                        color = if (isAdded) ContagiousColors.Emerald else ContagiousColors.Sky,
                                                                        fontSize = 11.5.sp,
                                                                        fontWeight = FontWeight.Bold
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (addedOptionalJournals.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            addedOptionalJournals.forEach { extra ->
                                                Surface(
                                                    color = ContagiousColors.EmeraldContainer,
                                                    shape = RoundedCornerShape(999.dp),
                                                    border = BorderStroke(1.dp, ContagiousColors.Emerald.copy(alpha = 0.55f)),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable { onToggleJournal(extra.id) }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(start = 10.dp, end = 7.dp, top = 5.dp, bottom = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = extra.name,
                                                            color = ContagiousColors.Emerald,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Remove ${extra.name}",
                                                            tint = ContagiousColors.Emerald,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Search within active & default journals
                        OutlinedTextField(
                            value = journalSearchQuery,
                            onValueChange = { journalSearchQuery = it },
                            placeholder = {
                                Text(
                                    text = "Filter active journals by name or publisher…",
                                    color = ContagiousColors.TextMuted,
                                    fontSize = 13.sp
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = ContagiousColors.TextMuted,
                                    modifier = Modifier.size(17.dp)
                                )
                            },
                            trailingIcon = {
                                if (journalSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { journalSearchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear journal filter",
                                            tint = ContagiousColors.TextMuted,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ContagiousColors.Canvas,
                                unfocusedContainerColor = ContagiousColors.Canvas,
                                focusedBorderColor = ContagiousColors.Sky,
                                unfocusedBorderColor = ContagiousColors.SurfaceBorder,
                                focusedTextColor = ContagiousColors.TextPrimary,
                                unfocusedTextColor = ContagiousColors.TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Quick view filter chips + bulk selection shortcuts
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            JournalViewFilter.entries.forEach { vf ->
                                val isSelected = journalViewFilter == vf
                                Surface(
                                    color = if (isSelected) ContagiousColors.SkyContainer else ContagiousColors.SurfaceElevated,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) ContagiousColors.Sky else ContagiousColors.SurfaceBorder
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(role = Role.Tab) { journalViewFilter = vf }
                                ) {
                                    val specialtyChipLabel = com.contagious.app.specialty.ActiveSpecialty.current.specialtyFilterChipLabel
                                    Text(
                                        text = vf.displayLabel(specialtyChipLabel),
                                        color = if (isSelected) ContagiousColors.Sky else ContagiousColors.TextSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = onSelectAllJournals) {
                                Text("Default", color = ContagiousColors.Emerald, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = onSelectHighImpactJournals) {
                                Text("IF ≥ 15", color = ContagiousColors.TeaGold, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = onClearJournals) {
                                Text("Clear", color = ContagiousColors.TextMuted)
                            }
                        }

                        if (filteredJournals.isEmpty()) {
                            Text(
                                text = "No journals matching \"$journalSearchQuery\"",
                                color = ContagiousColors.TextMuted,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            filteredJournals.forEach { journal ->
                                val checked = journal.id in config.selectedJournalIds
                                Surface(
                                    color = if (checked) ContagiousColors.SelectedJournalSurface else ContagiousColors.SurfaceElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (checked) ContagiousColors.Sky.copy(alpha = 0.7f) else ContagiousColors.SurfaceBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .toggleable(
                                            value = checked,
                                            role = Role.Checkbox,
                                            onValueChange = { onToggleJournal(journal.id) }
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = null,
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = ContagiousColors.Sky,
                                                checkmarkColor = ContagiousColors.OnSky,
                                                uncheckedColor = ContagiousColors.TextMuted
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        JournalLogoBadge(
                                            journal = journal,
                                            fallbackTitle = journal.name,
                                            size = 40.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = journal.name,
                                                color = ContagiousColors.TextPrimary,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val scopeBadgeLabel = com.contagious.app.specialty.ActiveSpecialty.current.generalMedicineScopeBadgeLabel
                                            Text(
                                                text = buildString {
                                                    append(journal.publisher)
                                                    if (journal.isOpenAccess) append(" · Open Access")
                                                    if (journal.isGeneralMedicine) append(" · $scopeBadgeLabel")
                                                },
                                                color = ContagiousColors.TextMuted,
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = ContagiousColors.TeaGoldSurface,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, ContagiousColors.TeaGold.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = String.format(Locale.US, "IF %.1f", journal.impactFactor),
                                                color = ContagiousColors.TeaGold,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Removed Articles Recovery
            item(key = "removed") {
                SectionCard(
                    title = "Removed Entries",
                    subtitle = "Articles dismissed stay hidden across refreshes"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${config.removedArticleIds.size} removed article(s)",
                            color = ContagiousColors.TextSecondary,
                            fontSize = 13.5.sp
                        )
                        OutlinedButton(
                            onClick = onRestoreRemoved,
                            enabled = config.removedArticleIds.isNotEmpty(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore All")
                        }
                    }
                }
            }

            // 8. Buy Me a Tea Support Card
            item(key = "buy_me_a_tea") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ContagiousColors.TeaGoldSurface),
                    border = BorderStroke(1.dp, ContagiousColors.TeaGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
    modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(21f / 9f)
) {
    Image(
        painter = painterResource(id = R.drawable.buy_me_a_tea_bg),
        contentDescription = "Buy me a tea",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
    )
    Button(
        onClick = onBuyMeATea,
        shape = RoundedCornerShape(999.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ContagiousColors.TeaGold,
            contentColor = ContagiousColors.OnTeaGold
        ),
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(12.dp)
            .heightIn(min = 34.dp)
    ) {
        Icon(
            imageVector = Icons.Default.LocalCafe,
            contentDescription = null,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Buy Me a Tea",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp
        )
    }

                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ContagiousColors.Surface),
        border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = ContagiousColors.TextPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = ContagiousColors.TextMuted,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun CollapsibleSectionCard(
    title: String,
    subtitle: String,
    badgeText: String,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ContagiousColors.Surface),
        border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onToggleExpanded)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            color = ContagiousColors.TextPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = ContagiousColors.SurfaceElevated,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder)
                        ) {
                            Text(
                                text = badgeText,
                                color = ContagiousColors.Sky,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = ContagiousColors.TextMuted,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = ContagiousColors.TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    content()
                }
            }
        }
    }
}

/**
 * Computes exact per-item widths to fit all items on a single full-width row, distributing spare
 * space evenly across items so horizontal padding stays uniform. Returns `null` when natural
 * widths plus gaps exceed [maxWidth], signaling multi-line wrap fallback.
 */
internal fun computeSingleLinePresetWidths(
    naturalWidths: List<Int>,
    maxWidth: Int,
    gapPx: Int
): List<Int>? {
    if (naturalWidths.isEmpty()) return emptyList()
    if (maxWidth <= 0 || naturalWidths.any { it < 0 }) return null
    val safeGap = gapPx.coerceAtLeast(0).toLong()
    val totalGaps = safeGap * (naturalWidths.size - 1)
    val totalMinWidth = naturalWidths.fold(0L) { acc, w -> acc + w } + totalGaps
    if (totalMinWidth > maxWidth.toLong()) return null

    val extraTotal = (maxWidth.toLong() - totalMinWidth).toInt()
    val baseExtra = extraTotal / naturalWidths.size
    val remainder = extraTotal % naturalWidths.size
    return naturalWidths.mapIndexed { index, width ->
        width + baseExtra + if (index < remainder) 1 else 0
    }
}

/**
 * Places compact preset pills on a single full-width row whenever their natural widths fit,
 * expanding each pill uniformly to align cleanly with surrounding controls. Falls back to
 * multi-line wrapping on ultra-narrow viewports or large accessibility font scales.
 */
@Composable
private fun SingleLineOrWrapRow(
    horizontalGap: Dp,
    verticalGap: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        if (measurables.isEmpty()) {
            return@Layout layout(constraints.minWidth, constraints.minHeight) {}
        }

        val hGapPx = horizontalGap.roundToPx()
        val vGapPx = verticalGap.roundToPx()
        val maxWidth = constraints.maxWidth
        val naturalWidths = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val singleLineWidths = if (constraints.hasBoundedWidth) {
            computeSingleLinePresetWidths(
                naturalWidths = naturalWidths,
                maxWidth = maxWidth,
                gapPx = hGapPx
            )
        } else {
            null
        }

        if (singleLineWidths != null) {
            val placeables = measurables.mapIndexed { index, measurable ->
                val targetWidth = singleLineWidths[index].coerceAtLeast(0)
                measurable.measure(
                    constraints.copy(
                        minWidth = targetWidth,
                        maxWidth = targetWidth,
                        minHeight = 0
                    )
                )
            }
            val rowHeight = placeables.maxOf { it.height }
            layout(
                maxWidth.coerceIn(constraints.minWidth, constraints.maxWidth),
                rowHeight.coerceIn(constraints.minHeight, constraints.maxHeight)
            ) {
                var x = 0
                placeables.forEach { placeable ->
                    placeable.placeRelative(x, (rowHeight - placeable.height) / 2)
                    x += placeable.width + hGapPx
                }
            }
        } else {
            val wrapExtraPx = 8.dp.roundToPx()
            val placeables = measurables.mapIndexed { index, measurable ->
                val preferred = (naturalWidths[index] + wrapExtraPx).coerceAtLeast(0)
                val targetWidth = if (constraints.hasBoundedWidth) {
                    preferred.coerceAtMost(maxWidth)
                } else {
                    preferred
                }
                measurable.measure(
                    constraints.copy(
                        minWidth = targetWidth,
                        maxWidth = targetWidth,
                        minHeight = 0
                    )
                )
            }

            val rows = mutableListOf<MutableList<Placeable>>()
            var currentRow = mutableListOf<Placeable>()
            var currentRowWidth = 0
            placeables.forEach { placeable ->
                val needed = if (currentRow.isEmpty()) placeable.width else hGapPx + placeable.width
                if (currentRow.isNotEmpty() && constraints.hasBoundedWidth && currentRowWidth + needed > maxWidth) {
                    rows.add(currentRow)
                    currentRow = mutableListOf(placeable)
                    currentRowWidth = placeable.width
                } else {
                    currentRow.add(placeable)
                    currentRowWidth += needed
                }
            }
            if (currentRow.isNotEmpty()) rows.add(currentRow)

            val rowHeights = rows.map { row -> row.maxOf { it.height } }
            val totalHeight = rowHeights.sum() + vGapPx * (rows.size - 1).coerceAtLeast(0)
            val layoutWidth = if (constraints.hasBoundedWidth) {
                maxWidth
            } else {
                rows.maxOf { row ->
                    row.sumOf { it.width } + hGapPx * (row.size - 1).coerceAtLeast(0)
                }
            }
            layout(
                layoutWidth.coerceIn(constraints.minWidth, constraints.maxWidth),
                totalHeight.coerceIn(constraints.minHeight, constraints.maxHeight)
            ) {
                var y = 0
                rows.forEachIndexed { rowIndex, row ->
                    val rowHeight = rowHeights[rowIndex]
                    var x = 0
                    row.forEach { placeable ->
                        placeable.placeRelative(x, y + (rowHeight - placeable.height) / 2)
                        x += placeable.width + hGapPx
                    }
                    y += rowHeight + vGapPx
                }
            }
        }
    }
}

