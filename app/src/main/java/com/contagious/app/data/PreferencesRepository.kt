package com.contagious.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.contagious.app.model.Article
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.SortOption
import com.contagious.app.model.ThemeMode
import com.contagious.app.specialty.ActiveSpecialty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.contagiousDataStore: DataStore<Preferences> by preferencesDataStore(
    name = ActiveSpecialty.current.preferencesStoreName
)

class PreferencesRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val SELECTED_CATEGORIES = stringSetPreferencesKey("selected_categories")
        val SELECTED_JOURNALS = stringSetPreferencesKey("selected_journals")
        val MAX_DAYS_TO_KEEP = intPreferencesKey("max_days_to_keep")
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val SAVED_SORT_OPTION = stringPreferencesKey("saved_sort_option")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REMOVED_ARTICLE_IDS = stringSetPreferencesKey("removed_article_ids")
        val SAVED_ARTICLE_IDS = stringSetPreferencesKey("saved_article_ids")
        val SAVED_ARTICLES_JSON = stringPreferencesKey("saved_articles_json")
        val SEEN_ARTICLE_IDS = stringSetPreferencesKey("seen_article_ids")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val ONLY_WITH_ABSTRACT = androidx.datastore.preferences.core.booleanPreferencesKey("only_with_abstract")
        val CACHED_ARTICLES_JSON = stringPreferencesKey("cached_articles_json")
        val HAS_CUSTOMIZED_CATEGORIES = stringPreferencesKey("has_customized_categories")
        val HAS_CUSTOMIZED_JOURNALS = stringPreferencesKey("has_customized_journals")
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
            themeMode = themeMode
        )
    }

    val savedArticlesFlow: Flow<List<Article>> = context.contagiousDataStore.data.map { prefs ->
        val raw = prefs[Keys.SAVED_ARTICLES_JSON] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<Article>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun loadCachedArticles(): List<Article> {
        val raw = context.contagiousDataStore.data.first()[Keys.CACHED_ARTICLES_JSON] ?: return emptyList()
        return runCatching { json.decodeFromString<List<Article>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun saveCachedArticles(articles: List<Article>) {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.CACHED_ARTICLES_JSON] = json.encodeToString(articles.take(500))
        }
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
        context.contagiousDataStore.edit { prefs ->
            val currentIds = prefs[Keys.SAVED_ARTICLE_IDS] ?: emptySet()
            prefs[Keys.SAVED_ARTICLE_IDS] = currentIds + article.id

            val currentRemoved = prefs[Keys.REMOVED_ARTICLE_IDS] ?: emptySet()
            if (article.id in currentRemoved) {
                prefs[Keys.REMOVED_ARTICLE_IDS] = currentRemoved - article.id
            }

            val currentList = prefs[Keys.SAVED_ARTICLES_JSON]
                ?.let { runCatching { json.decodeFromString<List<Article>>(it) }.getOrNull() }
                .orEmpty()
            val updatedList = listOf(article) + currentList.filterNot { it.id == article.id }
            prefs[Keys.SAVED_ARTICLES_JSON] = json.encodeToString(updatedList)
        }
    }

    suspend fun unsaveArticle(articleId: String) {
        context.contagiousDataStore.edit { prefs ->
            val currentIds = prefs[Keys.SAVED_ARTICLE_IDS] ?: emptySet()
            prefs[Keys.SAVED_ARTICLE_IDS] = currentIds - articleId

            val currentRemoved = prefs[Keys.REMOVED_ARTICLE_IDS] ?: emptySet()
            if (articleId in currentRemoved) {
                prefs[Keys.REMOVED_ARTICLE_IDS] = currentRemoved - articleId
            }

            val currentList = prefs[Keys.SAVED_ARTICLES_JSON]
                ?.let { runCatching { json.decodeFromString<List<Article>>(it) }.getOrNull() }
                .orEmpty()
            val updatedList = currentList.filterNot { it.id == articleId }
            prefs[Keys.SAVED_ARTICLES_JSON] = json.encodeToString(updatedList)
        }
    }

    suspend fun removeSavedArticlePermanently(articleId: String) {
        context.contagiousDataStore.edit { prefs ->
            val currentSavedIds = prefs[Keys.SAVED_ARTICLE_IDS] ?: emptySet()
            prefs[Keys.SAVED_ARTICLE_IDS] = currentSavedIds - articleId

            val currentRemovedIds = prefs[Keys.REMOVED_ARTICLE_IDS] ?: emptySet()
            prefs[Keys.REMOVED_ARTICLE_IDS] = currentRemovedIds + articleId

            val currentList = prefs[Keys.SAVED_ARTICLES_JSON]
                ?.let { runCatching { json.decodeFromString<List<Article>>(it) }.getOrNull() }
                .orEmpty()
            val updatedList = currentList.filterNot { it.id == articleId }
            prefs[Keys.SAVED_ARTICLES_JSON] = json.encodeToString(updatedList)
        }
    }

    suspend fun clearAllSavedArticles() {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.SAVED_ARTICLE_IDS] = emptySet()
            prefs[Keys.SAVED_ARTICLES_JSON] = "[]"
        }
    }

    suspend fun restoreSavedArticles(articles: List<Article>) {
        if (articles.isEmpty()) return
        context.contagiousDataStore.edit { prefs ->
            val restoredIds = articles.map { it.id }.toSet()
            val currentIds = prefs[Keys.SAVED_ARTICLE_IDS] ?: emptySet()
            prefs[Keys.SAVED_ARTICLE_IDS] = currentIds + restoredIds

            val currentList = prefs[Keys.SAVED_ARTICLES_JSON]
                ?.let { runCatching { json.decodeFromString<List<Article>>(it) }.getOrNull() }
                .orEmpty()
            val merged = (articles + currentList).distinctBy { it.id }
            prefs[Keys.SAVED_ARTICLES_JSON] = json.encodeToString(merged)
        }
    }
}
