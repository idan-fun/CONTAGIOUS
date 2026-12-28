package com.contagious.app.data

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Fetches and caches optional country-specific 4:1 top banners hosted on GitHub Pages
 * (`docs/assets/banners/<cc>.jpg`). Returns null when offline or when no custom banner
 * exists for that country, so the UI smoothly falls back to the bundled Haifa banner.
 */
object CountryBannerLoader {
    private const val BASE_URL = "https://idan-fun.github.io/CONTAGIOUS/assets/banners"
    private const val DISK_CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val memoryCache = ConcurrentHashMap<String, ImageBitmap>()
    private val missingCountries = ConcurrentHashMap.newKeySet<String>()

    suspend fun loadBannerForCountry(
        context: Context,
        countryCode: String?
    ): ImageBitmap? {
        val cc = countryCode?.trim()?.lowercase(Locale.US)?.takeIf { it.length == 2 } ?: return null
        // Israel uses the bundled Haifa banner directly
        if (cc == "il") return null

        memoryCache[cc]?.let { return it }
        if (cc in missingCountries) return null

        return withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "country_banners").apply { mkdirs() }
            val cacheFile = File(cacheDir, "$cc.jpg")

            // 1. Check fresh disk cache
            if (cacheFile.exists() && (System.currentTimeMillis() - cacheFile.lastModified()) < DISK_CACHE_TTL_MS) {
                decodeFile(cacheFile)?.let { bmp ->
                    memoryCache[cc] = bmp
                    return@withContext bmp
                }
            }

            // 2. Fetch from GitHub Pages
            val req = Request.Builder()
                .url("$BASE_URL/$cc.jpg")
                .header("User-Agent", "CONTAGIOUS-Android/1.0")
                .build()

            val fetched = runCatching {
                httpClient.newCall(req).execute().use { resp ->
                    when {
                        resp.isSuccessful -> resp.body?.bytes()
                        resp.code == 404 -> {
                            missingCountries.add(cc)
                            null
                        }
                        else -> null
                    }
                }
            }.getOrNull()

            if (fetched != null && fetched.isNotEmpty()) {
                val bmp = runCatching {
                    BitmapFactory.decodeByteArray(fetched, 0, fetched.size)?.asImageBitmap()
                }.getOrNull()
                if (bmp != null) {
                    runCatching { cacheFile.writeBytes(fetched) }
                    memoryCache[cc] = bmp
                    return@withContext bmp
                }
            }

            // 3. Fallback to stale disk cache if offline
            if (cacheFile.exists()) {
                decodeFile(cacheFile)?.let { bmp ->
                    memoryCache[cc] = bmp
                    return@withContext bmp
                }
            }
            null
        }
    }

    private fun decodeFile(file: File): ImageBitmap? = runCatching {
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    }.getOrNull()
}
