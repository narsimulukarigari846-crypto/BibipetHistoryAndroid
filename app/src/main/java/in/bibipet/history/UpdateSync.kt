package `in`.bibipet.history

import android.content.Context
import androidx.work.BackoffPolicy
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

internal object VersionSyncHttp {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .build()
    }
}

internal fun parseSiteVersion(responseBody: String?): String? {
    if (responseBody.isNullOrBlank()) return null
    return try {
        val tokener = org.json.JSONTokener(responseBody)
        val payload = tokener.nextValue() as? org.json.JSONObject ?: return null
        if (tokener.nextClean() != '\u0000') return null
        val value = payload.opt("version") as? String
        value?.trim()?.takeIf { it.isNotEmpty() }
    } catch (_: Exception) {
        null
    }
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

            VersionSyncHttp.client.newCall(request).execute().use { response ->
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
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
        .build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        "BibipetHistoryUpdate",
        ExistingPeriodicWorkPolicy.UPDATE,
        request
    )
}
