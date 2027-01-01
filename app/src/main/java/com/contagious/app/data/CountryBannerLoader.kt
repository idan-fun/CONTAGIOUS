package com.contagious.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.contagious.app.specialty.ActiveSpecialty
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object CountryBannerLoader {
    private const val DISK_CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L
    private const val MISSING_TTL_MS = 2L * 60L * 1000L
    private const val MEMORY_CACHE_MAX_ENTRIES = 12
    private val COUNTRY_CODE_REGEX = Regex("^[a-z]{2}(-[a-z]{2,3})?$")

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val memoryCache = LruCache<String, ImageBitmap>(MEMORY_CACHE_MAX_ENTRIES)
    private val missingAt = ConcurrentHashMap<String, Long>()

    suspend fun loadBannerForCountry(
        context: Context,
        countryCode: String?
    ): ImageBitmap? {
        val cc = countryCode?.trim()?.lowercase(Locale.US)?.takeIf { COUNTRY_CODE_REGEX.matches(it) } ?: return null
        synchronized(memoryCache) { memoryCache.get(cc) }?.let { return it }
        val missedTs = missingAt[cc]
        if (missedTs != null && (System.currentTimeMillis() - missedTs) < MISSING_TTL_MS) {
            return null
        }

        val specialty = ActiveSpecialty.current
        return withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "country_banners").apply { mkdirs() }
            val cacheFile = File(cacheDir, "$cc.jpg")

            if (cacheFile.exists() && (System.currentTimeMillis() - cacheFile.lastModified()) < DISK_CACHE_TTL_MS) {
                decodeFile(cacheFile)?.let { bmp ->
                    synchronized(memoryCache) { memoryCache.put(cc, bmp) }
                    return@withContext bmp
                }
            }

            var sawNotFound = false
            for (baseUrl in specialty.countryBannerBaseUrls) {
                val req = Request.Builder()
                    .url("$baseUrl/$cc.jpg")
                    .header("User-Agent", specialty.userAgent)
                    .build()
                val fetched = runCatching {
                    httpClient.newCall(req).execute().use { resp ->
                        when {
                            resp.isSuccessful -> resp.body?.bytes()
                            resp.code == 404 -> {
                                sawNotFound = true
                                null
                            }
                            else -> null
                        }
                    }
                }.getOrNull()

                if (fetched != null && fetched.isNotEmpty()) {
                    val bmp = decodeBytes(fetched)
                    if (bmp != null) {
                        runCatching { cacheFile.writeBytes(fetched) }
                        synchronized(memoryCache) { memoryCache.put(cc, bmp) }
                        missingAt.remove(cc)
                        return@withContext bmp
                    }
                }
            }

            if (sawNotFound) {
                missingAt[cc] = System.currentTimeMillis()
            }

            if (cacheFile.exists()) {
                decodeFile(cacheFile)?.let { bmp ->
                    synchronized(memoryCache) { memoryCache.put(cc, bmp) }
                    return@withContext bmp
                }
            }
            null
        }
    }

    private fun decodeOptions(): BitmapFactory.Options = BitmapFactory.Options().apply {
        inSampleSize = 2
        inPreferredConfig = Bitmap.Config.RGB_565
    }

    private fun decodeBytes(bytes: ByteArray): ImageBitmap? = runCatching {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions())?.asImageBitmap()
    }.getOrNull()

    private fun decodeFile(file: File): ImageBitmap? = runCatching {
        BitmapFactory.decodeFile(file.absolutePath, decodeOptions())?.asImageBitmap()
    }.getOrNull()
}
