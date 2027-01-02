package com.contagious.app.specialty

import androidx.annotation.DrawableRes
import com.contagious.app.model.Article
import com.contagious.app.model.DiseaseCategory
import com.contagious.app.model.ScientificJournal
import com.contagious.app.ui.theme.ContagiousColorPalette
import com.contagious.app.ui.theme.DarkContagiousPalette
import com.contagious.app.ui.theme.LightContagiousPalette
import java.time.LocalDate

/**
 * Isolates all medical-discipline-specific data, queries, feeds, branding, and visual assets
 * from the generic literature-feed engine.
 *
 * To create a new discipline app (e.g. Internal Medicine, Pediatrics, Cardiology):
 * 1. Implement [SpecialtyConfig] (following [InfectiousDiseasesConfig] as a template).
 * 2. Point [ActiveSpecialty.current] to your implementation (or provide it per Gradle flavor/repo).
 * 3. Swap `applicationId`, `app_name`, launcher icons, and your default banner drawable.
 */
interface SpecialtyConfig {
    // Identity & Branding
    val id: String
    val appName: String
    val disciplineName: String
    val topicsSectionTitle: String
    val shareSavedSubject: String
    val shareSavedHeaderPrefix: String
    val supportMessage: String
    val supportButtonLabel: String
    val supportUrl: String
    val preferencesStoreName: String
    val userAgent: String
    val politePoolMailto: String

    // Specialty UI Labels & Notification Channel (sensible defaults for new discipline apps)
    val specialtyFilterChipLabel: String
        get() = "$disciplineName Specialty"
    val generalMedicineScopeBadgeLabel: String
        get() = "$disciplineName-scoped"
    val notificationChannelId: String
        get() = "${id}_watchlist_digest"
    val notificationChannelName: String
        get() = "$appName Watchlist Digest"

    // Visual Assets & Remote Country Banners
    @get:DrawableRes
    val defaultBannerResId: Int
    val bannerContentDescription: String
    val countryBannerBaseUrls: List<String>

    /**
     * Optional URL to a rolling AI Picks JSON feed matching [com.contagious.app.model.AiPicksEnvelope].
     * Return null if the specialty does not publish an AI Picks feed.
     */
    val aiPicksUrl: String?
        get() = null

    // Optional Theme Palettes (override to customize brand accents per specialty)
    val darkPalette: ContagiousColorPalette
        get() = DarkContagiousPalette
    val lightPalette: ContagiousColorPalette
        get() = LightContagiousPalette

    // Scientific Catalog & Query Rules
    val categories: List<DiseaseCategory>
    val journals: List<ScientificJournal>
    val fallbackCategoryId: String

    /**
     * Europe PMC Boolean clause applied when querying general-medicine or multidisciplinary
     * journals (where [ScientificJournal.isGeneralMedicine] is true), including when intersected
     * with a selected subset of categories. Return null if general-medicine journals should not
     * be topic-filtered (for example, in an Internal Medicine app).
     */
    val generalMedicineScopeQuery: String?

    /**
     * Client-side relevance guard applied to articles parsed from [ScientificJournal.isGeneralMedicine]
     * journals to drop non-specialty false positives (such as lab viral vectors or cloning antibiotic
     * selection markers). Defaults to true for specialties without custom exclusions.
     */
    fun isScopedJournalArticleRelevant(
        title: String,
        abstractText: String,
        keywords: List<String> = emptyList()
    ): Boolean = true

    /**
     * Map of [ScientificJournal.id] to official journal RSS/Atom feed URLs used during
     * Wave 1 abstract/excerpt recovery.
     */
    val journalRssFeeds: Map<String, List<String>>

    /**
     * Offline fallback articles displayed when Europe PMC cannot be reached on first launch.
     */
    fun buildOfflineSampleArticles(today: LocalDate = LocalDate.now()): List<Article>
}

/**
 * Holds the active medical specialty configuration for the running app.
 * Tests or product flavors can swap [current] without touching core feed logic.
 */
object ActiveSpecialty {
    @Volatile
    var current: SpecialtyConfig = InfectiousDiseasesConfig
}
