package com.contagious.app.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.contagious.app.MainActivity
import com.contagious.app.R
import com.contagious.app.model.Article
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.FeedEngine
import com.contagious.app.specialty.ActiveSpecialty
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Schedules and delivers opt-in daily Watchlist digest notifications using Android's built-in
 * [JobScheduler] (zero extra dependencies, battery-friendly, persisted across reboots).
 */
object WatchlistDigestScheduler {

    const val JOB_ID = 4201
    const val NOTIFICATION_ID = 4201
    const val EXTRA_OPEN_WATCHLIST = "com.contagious.app.extra.OPEN_WATCHLIST"

    private val DAILY_INTERVAL_MS = TimeUnit.HOURS.toMillis(24)
    private val DAILY_FLEX_MS = TimeUnit.HOURS.toMillis(4)

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val specialty = ActiveSpecialty.current
        val existing = manager.getNotificationChannel(specialty.notificationChannelId)
        if (existing != null) return

        val channel = NotificationChannel(
            specialty.notificationChannelId,
            specialty.notificationChannelName,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Quiet daily digest when new papers match your pinned Watchlist keywords."
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    fun syncSchedule(context: Context, config: FeedConfig) {
        if (config.watchlistNotificationsEnabled && config.watchlistKeywords.isNotEmpty()) {
            scheduleDailyCheck(context)
        } else {
            cancelDailyCheck(context)
        }
    }

    fun scheduleDailyCheck(context: Context) {
        ensureNotificationChannel(context)
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return
        if (scheduler.getPendingJob(JOB_ID) != null) return

        val component = ComponentName(context, WatchlistDigestJobService::class.java)
        val jobInfo = JobInfo.Builder(JOB_ID, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(DAILY_INTERVAL_MS, DAILY_FLEX_MS)
            .setPersisted(true)
            .build()
        runCatching { scheduler.schedule(jobInfo) }
    }

    fun cancelDailyCheck(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return
        scheduler.cancel(JOB_ID)
    }

    fun postWatchlistDigestNotification(
        context: Context,
        matches: List<Article>,
        watchlistKeywords: List<String>
    ) {
        if (matches.isEmpty()) return
        if (!hasNotificationPermission(context)) return
        val nm = NotificationManagerCompat.from(context)
        if (!nm.areNotificationsEnabled()) return

        ensureNotificationChannel(context)
        val specialty = ActiveSpecialty.current

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_WATCHLIST, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val matchedTerms = matches
            .flatMap { FeedEngine.findMatchedWatchlistKeywords(it, watchlistKeywords) }
            .distinctBy { it.lowercase() }
            .take(3)

        val title = if (matches.size == 1) {
            "1 new Watchlist match"
        } else {
            "${matches.size} new Watchlist matches"
        }
        val topArticle = matches.first()
        val summaryLine = if (matchedTerms.isNotEmpty()) {
            "★ ${matchedTerms.joinToString(", ")} · ${topArticle.title}"
        } else {
            topArticle.title
        }

        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle(title)
            .setSummaryText(
                if (matchedTerms.isNotEmpty()) {
                    "${specialty.appName} · ★ ${matchedTerms.joinToString(", ")}"
                } else {
                    specialty.appName
                }
            )
        matches.take(5).forEach { article ->
            inboxStyle.addLine("${article.journalName}: ${article.title}")
        }
        if (matches.size > 5) {
            inboxStyle.addLine("+${matches.size - 5} more in Watchlist")
        }

        val notification = NotificationCompat.Builder(context, specialty.notificationChannelId)
            .setSmallIcon(R.drawable.ic_stat_watchlist)
            .setContentTitle(title)
            .setContentText(summaryLine)
            .setStyle(inboxStyle)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            nm.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently; skip quietly
        }
    }
}

class WatchlistDigestJobService : JobService() {

    private var serviceScope: CoroutineScope? = null
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        if (params == null) return false
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { serviceScope = it }
        activeJob = scope.launch {
            var needsReschedule = false
            try {
                val appContext = applicationContext
                val prefs = PreferencesRepository(appContext)
                val config = prefs.configFlow.first()
                if (!config.watchlistNotificationsEnabled || config.watchlistKeywords.isEmpty()) {
                    WatchlistDigestScheduler.cancelDailyCheck(appContext)
                    return@launch
                }

                val digestConfig = config.copy(maxDaysToKeep = minOf(config.maxDaysToKeep, 7))
                val client = EuropePmcClient()
                val result = client.fetchRecentArticles(digestConfig)
                if (result.isOfflineSample || result.articles.isEmpty()) {
                    needsReschedule = true
                    return@launch
                }

                val seenIds = prefs.loadSeenArticleIds()
                val notifiedIds = prefs.loadNotifiedWatchlistArticleIds()
                val newMatches = FeedEngine.selectNewWatchlistDigestMatches(
                    articles = result.articles,
                    config = config,
                    seenArticleIds = seenIds,
                    alreadyNotifiedIds = notifiedIds
                )

                if (newMatches.isNotEmpty()) {
                    WatchlistDigestScheduler.postWatchlistDigestNotification(
                        context = appContext,
                        matches = newMatches,
                        watchlistKeywords = config.watchlistKeywords
                    )
                    prefs.markWatchlistArticlesNotified(newMatches.map { it.id }.toSet())
                }
            } catch (_: Throwable) {
                needsReschedule = true
            } finally {
                jobFinished(params, needsReschedule)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        serviceScope?.cancel()
        serviceScope = null
        return true
    }
}
