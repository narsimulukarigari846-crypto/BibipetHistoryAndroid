package `in`.bibipet.history

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private const val VERSION_URL =
    "https://aqvnqdziuojbsczthtnn.supabase.co/functions/v1/bibipet-visitor-api?mode=version"
private const val SYNC_PREFS = "bibipet_sync_state"

internal fun parseSiteVersion(responseBody: String?): String? {
    if (responseBody.isNullOrBlank()) return null

    // Keep parsing independent of Android's org.json runtime so JVM unit tests
    // can exercise the same logic used by the worker.
    val match = Regex("""(?s)^\s*\{.*?"version"\s*:\s*"([^"\\]*(?:\\.[^"\\]*)*)".*\}\s*$""")
        .find(responseBody) ?: return null

    return match.groupValues[1].takeIf { it.isNotBlank() }
}

class UpdateSync(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private fun markCheckFailed() {
        applicationContext.getSharedPreferences(SYNC_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("last_check_ok", false)
            .apply()
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(VERSION_URL)
                .header("Cache-Control", "no-cache")
                .build()

            OkHttpClient().newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    markCheckFailed()
                    return@withContext Result.retry()
                }

                val version = parseSiteVersion(response.body?.string())
                if (version == null) {
                    markCheckFailed()
                    return@withContext Result.retry()
                }

                applicationContext.getSharedPreferences(SYNC_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString("latest_site_version", version)
                    .putLong("last_version_check_ms", System.currentTimeMillis())
                    .putBoolean("last_check_ok", true)
                    .apply()

                Result.success()
            }
        } catch (_: Exception) {
            markCheckFailed()
            Result.retry()
        }
    }
}

fun scheduleUpdateSync(context: Context) {
    val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    val request = PeriodicWorkRequestBuilder<UpdateSync>(
        12, TimeUnit.HOURS
    )
        .setConstraints(constraints)
        .build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        "BibipetHistoryUpdate",
        ExistingPeriodicWorkPolicy.UPDATE,
        request
    )
}
