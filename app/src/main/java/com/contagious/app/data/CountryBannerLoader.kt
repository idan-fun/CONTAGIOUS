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

object CountryBannerLoader {
    private val BASE_URLS = listOf(
        "https://idan-fun.github.io/CONTAGIOUS/assets/banners",
        "https://raw.githubusercontent.com/idan-fun/CONTAGIOUS/main/docs/assets/banners"
    )
    private const val DISK_CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L
    private const val MISSING_TTL_MS = 2L * 60L * 1000L

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val memoryCache = ConcurrentHashMap<String, ImageBitmap>()
    private val missingAt = ConcurrentHashMap<String, Long>()

    suspend fun loadBannerForCountry(
        context: Context,
        countryCode: String?
    ): ImageBitmap? {
        val cc = countryCode?.trim()?.lowercase(Locale.US)?.takeIf { it.length == 2 } ?: return null
        if (cc == "il") return null

        memoryCache[cc]?.let { return it }
        val missedTs = missingAt[cc]
        if (missedTs != null && (System.currentTimeMillis() - missedTs) < MISSING_TTL_MS) {
            return null
        }

        return withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "country_banners").apply { mkdirs() }
            val cacheFile = File(cacheDir, "$cc.jpg")

            if (cacheFile.exists() && (System.currentTimeMillis() - cacheFile.lastModified()) < DISK_CACHE_TTL_MS) {
                decodeFile(cacheFile)?.let { bmp ->
                    memoryCache[cc] = bmp
                    return@withContext bmp
                }
            }

            var sawNotFound = false
            for (baseUrl in BASE_URLS) {
                val req = Request.Builder()
                    .url("$baseUrl/$cc.jpg")
                    .header("User-Agent", "CONTAGIOUS-Android/1.0")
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
                    val bmp = runCatching {
                        BitmapFactory.decodeByteArray(fetched, 0, fetched.size)?.asImageBitmap()
                    }.getOrNull()
                    if (bmp != null) {
                        runCatching { cacheFile.writeBytes(fetched) }
                        memoryCache[cc] = bmp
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
