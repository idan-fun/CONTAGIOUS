package com.contagious.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.contagious.app.model.Article
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.SortOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.contagiousDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "contagious_prefs"
)

class PreferencesRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val SELECTED_CATEGORIES = stringSetPreferencesKey("selected_categories")
        val SELECTED_JOURNALS = stringSetPreferencesKey("selected_journals")
        val MAX_DAYS_TO_KEEP = intPreferencesKey("max_days_to_keep")
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val REMOVED_ARTICLE_IDS = stringSetPreferencesKey("removed_article_ids")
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

        val removedIds = prefs[Keys.REMOVED_ARTICLE_IDS] ?: emptySet()

        FeedConfig(
            selectedCategoryIds = categories,
            selectedJournalIds = journals,
            maxDaysToKeep = maxDays,
            sortOption = sortOption,
            removedArticleIds = removedIds
        )
    }

    suspend fun loadCachedArticles(): List<Article> {
        val raw = context.contagiousDataStore.data.first()[Keys.CACHED_ARTICLES_JSON] ?: return emptyList()
        return runCatching { json.decodeFromString<List<Article>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun saveCachedArticles(articles: List<Article>) {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.CACHED_ARTICLES_JSON] = json.encodeToString(articles.take(150))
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

    suspend fun updateSortOption(option: SortOption) {
        context.contagiousDataStore.edit { prefs ->
            prefs[Keys.SORT_OPTION] = option.name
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
}
