package com.contagious.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.FeedConfig
import com.contagious.app.ui.ContagiousUiState
import com.contagious.app.ui.components.JournalLogoBadge
import com.contagious.app.ui.theme.ContagiousColors
import java.util.Locale
import kotlin.math.roundToInt

private val DAY_PRESETS = listOf(7, 14, 30, 60, 90, 180, 365)
private val FONT_PRESETS = listOf(
    0.85f to "Small (85%)",
    1.00f to "Normal (100%)",
    1.15f to "Large (115%)",
    1.30f to "XL (130%)"
)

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
    onSetMaxDays: (Int) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetOnlyWithAbstract: (Boolean) -> Unit,
    onRestoreRemoved: () -> Unit,
    onApplyAndBack: () -> Unit,
    onBuyMeATea: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = uiState.config

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ContagiousColors.Canvas)
    ) {
        // Header Bar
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
                        text = "Choose categories, journals & retention window",
                        color = ContagiousColors.TextMuted,
                        fontSize = 12.sp
                    )
                }
                Button(
                    onClick = onApplyAndBack,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ContagiousColors.Emerald,
                        contentColor = Color(0xFF04261B)
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Apply", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Maximum Days to Keep Entry in Feed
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
                        value = config.maxDaysToKeep.toFloat(),
                        onValueChange = { onSetMaxDays(it.roundToInt()) },
                        valueRange = FeedConfig.MIN_DAYS.toFloat()..FeedConfig.MAX_DAYS.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = ContagiousColors.Emerald,
                            activeTrackColor = ContagiousColors.Emerald,
                            inactiveTrackColor = ContagiousColors.SurfaceBorder
                        )
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DAY_PRESETS.forEach { preset ->
                            val selected = config.maxDaysToKeep == preset
                            Surface(
                                color = if (selected) ContagiousColors.Emerald else ContagiousColors.SurfaceElevated,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) ContagiousColors.Emerald else ContagiousColors.SurfaceBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onSetMaxDays(preset) }
                            ) {
                                Text(
                                    text = "${preset}d",
                                    color = if (selected) Color(0xFF04261B) else ContagiousColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 1a. Abstract & Summary Filter
            item(key = "only_with_abstract") {
                SectionCard(
                    title = "Abstract Filter",
                    subtitle = "Hide letters, commentaries & advance notices with no published abstract or excerpt"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSetOnlyWithAbstract(!config.onlyWithAbstract) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Only show articles with abstract or summary",
                            color = ContagiousColors.TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = config.onlyWithAbstract,
                            onCheckedChange = onSetOnlyWithAbstract,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF04261B),
                                checkedTrackColor = ContagiousColors.Emerald,
                                uncheckedThumbColor = ContagiousColors.TextMuted,
                                uncheckedTrackColor = ContagiousColors.SurfaceElevated,
                                uncheckedBorderColor = ContagiousColors.SurfaceBorder
                            )
                        )
                    }
                }
            }

            // 1b. Reading Font Size
            item(key = "font_size") {
                val pct = (config.fontScale * 100f).roundToInt()
                SectionCard(
                    title = "Reading Font Size",
                    subtitle = "Scale article titles, authors & abstracts in Feed and Saved tabs"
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

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FONT_PRESETS.forEach { (scale, label) ->
                            val selected = kotlin.math.abs(config.fontScale - scale) < 0.03f
                            Surface(
                                color = if (selected) ContagiousColors.Emerald else ContagiousColors.SurfaceElevated,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) ContagiousColors.Emerald else ContagiousColors.SurfaceBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onSetFontScale(scale) }
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color(0xFF04261B) else ContagiousColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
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
                                fontSize = (16.5f * config.fontScale).sp,
                                lineHeight = (22f * config.fontScale).sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = com.contagious.app.ui.components.buildFormattedAbstract(
                                    "Background: Sample abstract preview at $pct% scale."
                                ),
                                color = ContagiousColors.TextSecondary,
                                fontSize = (13.5f * config.fontScale).sp,
                                lineHeight = (20f * config.fontScale).sp
                            )
                        }
                    }
                }
            }

            // 2. Infectious Diseases Categories (Multi-Select)
            item(key = "categories") {
                SectionCard(
                    title = "Infectious Diseases Categories (${config.selectedCategoryIds.size}/${ContagiousCatalog.categories.size})",
                    subtitle = "Select one or more specialties (leave empty to include all)",
                    headerActions = {
                        Row {
                            TextButton(onClick = onSelectAllCategories) {
                                Text("All", color = ContagiousColors.Emerald, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = onClearCategories) {
                                Text("Clear", color = ContagiousColors.TextMuted)
                            }
                        }
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContagiousCatalog.categories.forEach { category ->
                            val checked = category.id in config.selectedCategoryIds
                            Surface(
                                color = if (checked) Color(0xFF0E2F26) else ContagiousColors.SurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (checked) ContagiousColors.Emerald.copy(alpha = 0.7f) else ContagiousColors.SurfaceBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onToggleCategory(category.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { onToggleCategory(category.id) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = ContagiousColors.Emerald,
                                            checkmarkColor = Color(0xFF04261B),
                                            uncheckedColor = ContagiousColors.TextMuted
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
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

            // 3. Specific Journals (Multi-Select with Journal Logos & Impact Factors)
            item(key = "journals") {
                SectionCard(
                    title = "Leading Journals (${config.selectedJournalIds.size}/${ContagiousCatalog.journals.size})",
                    subtitle = "Select specific infectious diseases & high-impact medical journals",
                    headerActions = {
                        Row {
                            TextButton(onClick = onSelectAllJournals) {
                                Text("All", color = ContagiousColors.Emerald, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = onSelectHighImpactJournals) {
                                Text("IF ≥ 15", color = ContagiousColors.TeaGold, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = onClearJournals) {
                                Text("Clear", color = ContagiousColors.TextMuted)
                            }
                        }
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContagiousCatalog.journals.forEach { journal ->
                            val checked = journal.id in config.selectedJournalIds
                            Surface(
                                color = if (checked) Color(0xFF102A3A) else ContagiousColors.SurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (checked) ContagiousColors.Sky.copy(alpha = 0.7f) else ContagiousColors.SurfaceBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onToggleJournal(journal.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { onToggleJournal(journal.id) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = ContagiousColors.Sky,
                                            checkmarkColor = Color(0xFF06253A),
                                            uncheckedColor = ContagiousColors.TextMuted
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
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
                                        Text(
                                            text = buildString {
                                                append(journal.publisher)
                                                if (journal.isOpenAccess) append(" · Open Access")
                                                if (journal.isGeneralMedicine) append(" · ID-scoped")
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

            // 4. Removed Articles Recovery
            item(key = "removed") {
                SectionCard(
                    title = "Removed Entries",
                    subtitle = "Articles dismissed using the Remove button stay hidden across refreshes"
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

            // 5. Buy Me a Tea Support Card
            item(key = "buy_me_a_tea") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ContagiousColors.TeaGoldSurface),
                    border = BorderStroke(1.dp, ContagiousColors.TeaGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocalCafe,
                                contentDescription = null,
                                tint = ContagiousColors.TeaGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Buy Me a Tea",
                                color = ContagiousColors.TeaGold,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = "CONTAGIOUS is 100% free with zero ads and zero locked features. If it helps you keep up with infectious diseases science, you can optionally support development via PayPal.Me.",
                            color = Color(0xFFFDE68A),
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                        Button(
                            onClick = onBuyMeATea,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ContagiousColors.TeaGold,
                                contentColor = Color(0xFF2A1800)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalCafe,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Buy Me a Tea (paypal.me/IdanDrinksTea)",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp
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
    headerActions: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ContagiousColors.Surface),
        border = BorderStroke(1.dp, ContagiousColors.SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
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
                }
            }
            if (headerActions != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    headerActions()
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }
            content()
        }
    }
}
