package com.contagious.app.data

import com.contagious.app.model.Article
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Dedicated atomic JSON file store for large article collections (feed cache, saved articles,
 * and saved-article personal notes), keeping Jetpack Preferences DataStore small and fast.
 */
class ArticleFileStore(private val baseDir: File) {

    private val json = Json { ignoreUnknownKeys = true }
    private val cacheMutex = Mutex()
    private val savedMutex = Mutex()
    private val notesMutex = Mutex()

    private val cachedArticlesFile: File get() = File(baseDir, "cached_articles.json")
    private val savedArticlesFile: File get() = File(baseDir, "saved_articles.json")
    private val savedNotesFile: File get() = File(baseDir, "saved_notes.json")

    fun hasCachedArticlesFile(): Boolean = cachedArticlesFile.exists()
    fun hasSavedArticlesFile(): Boolean = savedArticlesFile.exists()

    suspend fun readCachedArticles(): List<Article> = cacheMutex.withLock {
        withContext(Dispatchers.IO) {
            readJsonOrDefault(cachedArticlesFile) { emptyList() }
        }
    }

    suspend fun writeCachedArticles(articles: List<Article>, maxRetained: Int = 500) = cacheMutex.withLock {
        withContext(Dispatchers.IO) {
            writeJsonAtomically(cachedArticlesFile, json.encodeToString(articles.take(maxRetained)))
        }
    }

    suspend fun readSavedArticles(): List<Article> = savedMutex.withLock {
        withContext(Dispatchers.IO) {
            readJsonOrDefault(savedArticlesFile) { emptyList() }
        }
    }

    suspend fun writeSavedArticles(articles: List<Article>) = savedMutex.withLock {
        withContext(Dispatchers.IO) {
            writeJsonAtomically(savedArticlesFile, json.encodeToString(articles))
        }
    }

    suspend fun updateSavedArticles(transform: (List<Article>) -> List<Article>): List<Article> =
        savedMutex.withLock {
            withContext(Dispatchers.IO) {
                val current = readJsonOrDefault<List<Article>>(savedArticlesFile) { emptyList() }
                val updated = transform(current)
                writeJsonAtomically(savedArticlesFile, json.encodeToString(updated))
                updated
            }
        }

    suspend fun readSavedNotes(): Map<String, String> = notesMutex.withLock {
        withContext(Dispatchers.IO) {
            readJsonOrDefault(savedNotesFile) { emptyMap() }
        }
    }

    suspend fun updateSavedNotes(transform: (Map<String, String>) -> Map<String, String>): Map<String, String> =
        notesMutex.withLock {
            withContext(Dispatchers.IO) {
                val current = readJsonOrDefault<Map<String, String>>(savedNotesFile) { emptyMap() }
                val updated = transform(current)
                writeJsonAtomically(savedNotesFile, json.encodeToString(updated))
                updated
            }
        }

    private inline fun <reified T> readJsonOrDefault(file: File, defaultValue: () -> T): T {
        if (!file.exists()) return defaultValue()
        val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return defaultValue()
        if (raw.isBlank()) return defaultValue()
        return runCatching { json.decodeFromString<T>(raw) }.getOrElse { defaultValue() }
    }

    private fun writeJsonAtomically(target: File, payload: String) {
        if (!baseDir.exists()) {
            baseDir.mkdirs()
        }
        val tmp = File(baseDir, "${target.name}.tmp")
        tmp.writeText(payload, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(payload, Charsets.UTF_8)
            tmp.delete()
        }
    }
}
