package com.contagious.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.contagious.app.model.AiPickFilter
import com.contagious.app.model.Article
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.SortOption
import com.contagious.app.model.ThemeMode
import com.contagious.app.specialty.ActiveSpecialty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

private val Context.contagiousDataStore: DataStore<Preferences> by preferencesDataStore(
    name = ActiveSpecialty.current.preferencesStoreName
)

class PreferencesRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val fileStore = ArticleFileStore(File(context.filesDir, "article_store"))

    private val _savedArticles = MutableStateFlow<List<Article>>(emptyList())
    val savedArticlesFlow: Flow<List<Article>> = _savedArticles.asStateFlow()

    private val _savedNotes = MutableStateFlow<Map<String, String>>(emptyMap())
    val savedNotesFlow: Flow<Map<String, String>> = _savedNotes.asStateFlow()

    private object Keys {
        val SELECTED_CATEGORIES = stringSetPreferencesKey("selected_categories")
        val SELECTED_JOURNALS = stringSetPreferencesKey("selected_journals")
        val MAX_DAYS_TO_KEEP = intPreferencesKey("max_days_to_keep")
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val SAVED_SORT_OPTION = stringPreferencesKey("saved_sort_option")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REMOVED_ARTICLE_IDS = stringSetPreferencesKey("removed_article_ids")
        val SAVED_ARTICLE_IDS = stringSetPreferencesKey("saved_article_ids")
        val SEEN_ARTICLE_IDS = stringSetPreferencesKey("seen_article_ids")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val ONLY_WITH_ABSTRACT = booleanPreferencesKey("only_with_abstract")
        val HIDE_LETTERS_AND_EDITORIALS = booleanPreferencesKey("hide_letters_and_editorials")
        val WATCHLIST_KEYWORDS_JSON = stringPreferencesKey("watchlist_keywords_json")
        val WATCHLIST_NOTIFICATIONS_ENABLED = booleanPreferencesKey("watchlist_notifications_enabled")
        val NOTIFIED_WATCHLIST_ARTICLE_IDS = stringSetPreferencesKey("notified_watchlist_article_ids")
        val AI_PICKS_ENABLED = booleanPreferencesKey("ai_picks_enabled")
        val SHOW_AI_PICK_BADGES = booleanPreferencesKey("show_ai_pick_badges")
        val AI_PICK_FILTER = stringPreferencesKey("ai_pick_filter")
        val HAS_CUSTOMIZED_CATEGORIES = stringPreferencesKey("has_customized_categories")
        val HAS_CUSTOMIZED_JOURNALS = stringPreferencesKey("has_customized_journals")

        // Legacy DataStore keys migrated automatically to ArticleFileStore on first load
        val LEGACY_SAVED_ARTICLES_JSON = stringPreferencesKey("saved_articles_json")
        val LEGACY_CACHED_ARTICLES_JSON = stringPreferencesKey("cached_articles_json")
    }

    val configFlow: Flow<FeedConfig> = context.contagiousDataStore.data.map { prefs ->
        val categories = if (prefs[Keys.HAS_CUSTOMIZED_CATEGORIES] == "1") {
            prefs[Keys.SELECTED_CATEGORIES] ?: emptySet()
        } else {
            prefs[Keys.SELECTED_CATEGORIES] ?: ContagiousCatalog.defaultCategoryIds
        }

        val journals = if (prefs[Keys.HAS_CUSTOMIZED_JOURNALS] == "1") {
            prefs[Keys.SELECTED_JOURNALS] ?: emptySet()
        } else {
            prefs[Keys.SELECTED_JOURNALS] ?: ContagiousCatalog.defaultJournalIds
        }

        val maxDays = (prefs[Keys.MAX_DAYS_TO_KEEP] ?: FeedConfig.DEFAULT_MAX_DAYS)
            .coerceIn(FeedConfig.MIN_DAYS, FeedConfig.MAX_DAYS)

        val sortOption = runCatching {
            SortOption.valueOf(prefs[Keys.SORT_OPTION] ?: SortOption.PUBLISH_DATE_DESC.name)
        }.getOrDefault(SortOption.PUBLISH_DATE_DESC)

        val savedSortOption = runCatching {
            SortOption.valueOf(prefs[Keys.SAVED_SORT_OPTION] ?: SortOption.PUBLISH_DATE_DESC.name)
        }.getOrDefault(SortOption.PUBLISH_DATE_DESC)

        val themeMode = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
        }.getOrDefault(ThemeMode.DARK)

        val removedIds = prefs[Keys.REMOVED_ARTICLE_IDS] ?: emptySet()
        val savedIds = prefs[Keys.SAVED_ARTICLE_IDS] ?: emptySet()
        val fontScale = (prefs[Keys.FONT_SCALE] ?: FeedConfig.DEFAULT_FONT_SCALE)
            .coerceIn(FeedConfig.MIN_FONT_SCALE, FeedConfig.MAX_FONT_SCALE)
        val onlyWithAbstract = prefs[Keys.ONLY_WITH_ABSTRACT] ?: false
        val hideLettersAndEditorials = prefs[Keys.HIDE_LETTERS_AND_EDITORIALS] ?: false
        val watchlistKeywords = prefs[Keys.WATCHLIST_KEYWORDS_JSON]
            ?.let { raw -> runCatching { json.decodeFromString<List<String>>(raw) }.getOrNull() }
            .orEmpty()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
        val watchlistNotificationsEnabled = prefs[Keys.WATCHLIST_NOTIFICATIONS_ENABLED] ?: false
        val aiPicksEnabled = prefs[Keys.AI_PICKS_ENABLED] ?: true
        val showAiPickBadges = prefs[Keys.SHOW_AI_PICK_BADGES] ?: true
        val aiPickFilter = runCatching {
            AiPickFilter.valueOf(prefs[Keys.AI_PICK_FILTER] ?: AiPickFilter.ALL.name)
        }.getOrDefault(AiPickFilter.ALL)

        FeedConfig(
            selectedCategoryIds = categories,
            selectedJournalIds = journals,
            maxDaysToKeep = maxDays,
            sortOption = sortOption,
            savedSortOption = savedSortOption,
            removedArticleIds = removedIds,
            savedArticleIds = savedIds,
            fontScale = fontScale,
            onlyWithAbstract = onlyWithAbstract,
            hideLettersAndEditorials = hideLettersAndEditorials,
            themeMode = themeMode,
            watchlistKeywords = watchlistKeywords,
            watchlistNotificationsEnabled = watchlistNotificationsEnabled,
            aiPicksEnabled = aiPicksEnabled,
            showAiPickBadges = showAiPickBadges,
            aiPickFilter = aiPickFilter
        )
    }

    /**
     * Loads cached feed articles from [ArticleFileStore], migrating once from legacy DataStore if needed.
     */
    suspend fun loadCachedArticles(): List<Article> {
        if (fileStore.hasCachedArticlesFile()) {
            return fileStore.readCachedArticles()
        }
        val legacyRaw = context.contagiousDataStore.data.first()[Keys.LEGACY_CACHED_ARTICLES_JSON]
        if (legacyRaw.isNullOrBlank()) return emptyList()
        val migrated = runCatching { json.decodeFromString<List<Article>>(legacyRaw) }.getOrDefault(emptyList())
        if (migrated.isNotEmpty()) {
            fileStore.writeCachedArticles(migrated)
        }
        context.contagiousDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_CACHED_ARTICLES_JSON)
        }
        return migrated
    }

    suspend fun saveCachedArticles(articles: List<Article>) {
        fileStore.writeCachedArticles(articles, maxRetained = 500)
    }

    /**
     * Loads saved articles from [ArticleFileStore] (migrating once from legacy DataStore if needed)
     * and publishes them to [savedArticlesFlow].
     */
    suspend fun loadSavedArticles(): List<Article> {
        val loaded = if (fileStore.hasSavedArticlesFile()) {
            fileStore.readSavedArticles()
        } else {
            val legacyRaw = context.contagiousDataStore.data.first()[Keys.LEGACY_SAVED_ARTICLES_JSON]
            val migrated = if (!legacyRaw.isNullOrBlank()) {
                runCatching { json.decodeFromString<List<Article>>(legacyRaw) }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            if (migrated.isNotEmpty()) {
                fileStore.writeSavedArticles(migrated)
            }
            if (legacyRaw != null) {
                context.contagiousDataStore.edit { prefs ->
                    prefs.remove(Keys.LEGACY_SAVED_ARTICLES_JSON)
                }
            }
            migrated
        }
        _savedArticles.value = loaded
        return loaded
    }

    suspend fun loadSavedNotes(): Map<String, String> {
        val notes = fileStore.readSavedNotes()
        _savedNotes.value = notes
        return notes
    }

    suspend fun updateSavedArticleNote(articleId: String, rawNote: String) {
        val cleaned = rawNote.trim().take(FeedConfig.MAX_SAVED_NOTE_LENGTH)
        val updated = fileStore.updateSavedNotes { current ->
            if (cleaned.isEmpty()) {
                current - articleId
            } else {
                current + (articleId to cleaned)
            }
        }
        _savedNotes.value = updated
    }

    suspend fun loadSeenArticleIds(): Set<String> {
        return context.contagiousDataStore.data.first()[Keys.SEEN_ARTICLE_IDS] ?: emptySet()
    }

    suspend fun markArticlesSeen(articleIds: Set<String>, maxRetained: Int = 500) {
        if (articleIds.isEmpty()) return
        context.contagiousDataStore.edit { prefs ->
            val existing = prefs[Keys.SEEN_ARTICLE_IDS] ?: emptySet()
            val merged = buildSet {
                addAll(articleIds)
                for (id in existing) {
                    if (size >= maxRetained) break
                    add(id)
                }
            }
            prefs[Keys.SEEN_ARTICLE_IDS] = merged
        }
    }

    suspend fun addWatchlistKeyword(rawKeyword: String) {
        val cleaned = rawKeyword.trim()
        if (cleaned.length < 2) return
        context.contagiousDataStore.edit { prefs ->
            val existing = prefs[Keys.WATCHLIST_KEYWORDS_JSON]
                ?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrNull() }
                .orEmpty()
            if (existing.any { it.equals(cleaned, ignoreCase = true) }) return@edit
            val updated = (existing + cleaned).take(FeedConfig.MAX_WATCHLIST_KEYWORDS)
            prefs[Keys.WATCHLIST_KEYWORDS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun removeWatchlistKeyword(keyword: String) {
        context.contagiousDataStore.edit { prefs ->
            val existing = prefs[Keys.WATCHLIST_KEYWORDS_JSON]
                ?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrNull() }
                .orEmpty()
            val updated = existing.filterNot { it.equals(keyword, ignoreCase = true) }
            prefs[Keys.WATCHLIST_KEYWORDS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun clearWatchlistKeywords() {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.WATCHLIST_KEYWORDS_JSON] = "[]"
        }
    }

    suspend fun updateWatchlistNotificationsEnabled(enabled: Boolean) {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.WATCHLIST_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun loadNotifiedWatchlistArticleIds(): Set<String> {
        return context.contagiousDataStore.data.first()[Keys.NOTIFIED_WATCHLIST_ARTICLE_IDS] ?: emptySet()
    }

    suspend fun markWatchlistArticlesNotified(articleIds: Set<String>) {
        if (articleIds.isEmpty()) return
        context.contagiousDataStore.edit { prefs ->
            val current = prefs[Keys.NOTIFIED_WATCHLIST_ARTICLE_IDS] ?: emptySet()
            val merged = (articleIds + current).take(1000).toSet()
            prefs[Keys.NOTIFIED_WATCHLIST_ARTICLE_IDS] = merged
        }
    }

    suspend fun updateSelectedCategories(categoryIds: Set<String>) {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.HAS_CUSTOMIZED_CATEGORIES] = "1"
            prefs[Keys.SELECTED_CATEGORIES] = categoryIds
        }
    }

    suspend fun updateSelectedJournals(journalIds: Set<String>) {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.HAS_CUSTOMIZED_JOURNALS] = "1"
            prefs[Keys.SELECTED_JOURNALS] = journalIds
        }
    }

    suspend fun updateMaxDaysToKeep(days: Int) {
        val clamped = days.coerceIn(FeedConfig.MIN_DAYS, FeedConfig.MAX_DAYS)
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.MAX_DAYS_TO_KEEP] = clamped
        }
    }

    suspend fun updateFontScale(scale: Float) {
        val clamped = scale.coerceIn(FeedConfig.MIN_FONT_SCALE, FeedConfig.MAX_FONT_SCALE)
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.FONT_SCALE] = clamped
        }
    }

    suspend fun updateOnlyWithAbstract(onlyWithAbstract: Boolean) {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.ONLY_WITH_ABSTRACT] = onlyWithAbstract
        }
    }

    suspend fun updateHideLettersAndEditorials(hide: Boolean) {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.HIDE_LETTERS_AND_EDITORIALS] = hide
        }
    }

    suspend fun updateSortOption(option: SortOption) {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.SORT_OPTION] = option.name
        }
    }

    suspend fun updateSavedSortOption(option: SortOption) {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.SAVED_SORT_OPTION] = option.name
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun updateAiPicksEnabled(enabled: Boolean) {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.AI_PICKS_ENABLED] = enabled
        }
    }

    suspend fun updateShowAiPickBadges(show: Boolean) {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.SHOW_AI_PICK_BADGES] = show
        }
    }

    suspend fun updateAiPickFilter(filter: AiPickFilter) {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.AI_PICK_FILTER] = filter.name
        }
    }

    suspend fun removeArticle(articleId: String) {
        context.contagiousDataStore.edit { prefs ->
            val current = prefs[Keys.REMOVED_ARTICLE_IDS] ?: emptySet()
            prefs[Keys.REMOVED_ARTICLE_IDS] = current + articleId
        }
    }

    suspend fun restoreArticle(articleId: String) {
        context.contagiousDataStore.edit { prefs ->
            val current = prefs[Keys.REMOVED_ARTICLE_IDS] ?: emptySet()
            prefs[Keys.REMOVED_ARTICLE_IDS] = current - articleId
        }
    }

    suspend fun restoreAllRemovedArticles() {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.REMOVED_ARTICLE_IDS] = emptySet()
        }
    }

    suspend fun saveArticle(article: Article) {
        val updatedList = fileStore.updateSavedArticles { current ->
            listOf(article) + current.filterNot { it.id == article.id }
        }
        _savedArticles.value = updatedList
        context.contagiousDataStore.edit { prefs ->
            val currentIds = prefs[Keys.SAVED_ARTICLE_IDS] ?: emptySet()
            prefs[Keys.SAVED_ARTICLE_IDS] = currentIds + article.id

            val currentRemoved = prefs[Keys.REMOVED_ARTICLE_IDS] ?: emptySet()
            if (article.id in currentRemoved) {
                prefs[Keys.REMOVED_ARTICLE_IDS] = currentRemoved - article.id
            }
        }
    }

    suspend fun unsaveArticle(articleId: String) {
        val updatedList = fileStore.updateSavedArticles { current ->
            current.filterNot { it.id == articleId }
        }
        _savedArticles.value = updatedList
        context.contagiousDataStore.edit { prefs ->
            val currentIds = prefs[Keys.SAVED_ARTICLE_IDS] ?: emptySet()
            prefs[Keys.SAVED_ARTICLE_IDS] = currentIds - articleId

            val currentRemoved = prefs[Keys.REMOVED_ARTICLE_IDS] ?: emptySet()
            if (articleId in currentRemoved) {
                prefs[Keys.REMOVED_ARTICLE_IDS] = currentRemoved - articleId
            }
        }
    }

    suspend fun removeSavedArticlePermanently(articleId: String) {
        val updatedList = fileStore.updateSavedArticles { current ->
            current.filterNot { it.id == articleId }
        }
        _savedArticles.value = updatedList
        context.contagiousDataStore.edit { prefs ->
            val currentSavedIds = prefs[Keys.SAVED_ARTICLE_IDS] ?: emptySet()
            prefs[Keys.SAVED_ARTICLE_IDS] = currentSavedIds - articleId

            val currentRemovedIds = prefs[Keys.REMOVED_ARTICLE_IDS] ?: emptySet()
            prefs[Keys.REMOVED_ARTICLE_IDS] = currentRemovedIds + articleId
        }
    }

    suspend fun clearAllSavedArticles() {
        fileStore.writeSavedArticles(emptyList())
        _savedArticles.value = emptyList()
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.SAVED_ARTICLE_IDS] = emptySet()
        }
    }

    suspend fun restoreSavedArticles(articles: List<Article>) {
        if (articles.isEmpty()) return
        val updatedList = fileStore.updateSavedArticles { current ->
            (articles + current).distinctBy { it.id }
        }
        _savedArticles.value = updatedList
        context.contagiousDataStore.edit { prefs ->
            val restoredIds = articles.map { it.id }.toSet()
            val currentIds = prefs[Keys.SAVED_ARTICLE_IDS] ?: emptySet()
            prefs[Keys.SAVED_ARTICLE_IDS] = currentIds + restoredIds
        }
    }
}
