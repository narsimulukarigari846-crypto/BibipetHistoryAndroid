package in.bibipet.history

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Safe background refresh foundation. It never recreates an Activity, reloads a screen,
 * or changes the user's current navigation/playback state.
 * The current public backend contract supports visitor-feed refresh only. A versioned
 * content manifest/API must be added before all site content can sync natively.
 */
class BackgroundSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val feed = api(JSONObject().put("action", "public-feed"))
        applicationContext.getSharedPreferences("bibipet_sync_cache", Context.MODE_PRIVATE)
            .edit()
            .putString("visitor_count", feed.opt("count")?.toString() ?: "—")
            .putString("live_count", feed.opt("liveCount")?.toString() ?: "—")
            .putLong("last_success_ms", System.currentTimeMillis())
            .apply()
        Result.success()
    } catch (_: Exception) {
        if (runAttemptCount < 4) Result.retry() else Result.failure()
    }

    companion object {
        fun schedule(context: Context) {
            val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            val request = PeriodicWorkRequestBuilder<BackgroundSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "bibipet-background-content-refresh",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

object UpdateSync {
    fun schedule(context: Context) = BackgroundSyncWorker.schedule(context)
    suspend fun refresh(context: Context) {
        val feed = api(JSONObject().put("action", "public-feed"))
        context.getSharedPreferences("bibipet_sync_cache", Context.MODE_PRIVATE)
            .edit()
            .putString("visitor_count", feed.opt("count")?.toString() ?: "—")
            .putString("live_count", feed.opt("liveCount")?.toString() ?: "—")
            .putLong("last_success_ms", System.currentTimeMillis())
            .apply()
    }
}
