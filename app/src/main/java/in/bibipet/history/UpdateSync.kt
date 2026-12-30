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
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.net.URI
import java.util.concurrent.TimeUnit

private const val VERSION_URL =
    "https://aqvnqdziuojbsczthtnn.supabase.co/functions/v1/bibipet-visitor-api?mode=version"
private const val SYNC_PREFS = "bibipet_sync_state"
private const val MAX_VERSION_RESPONSE_BYTES = 64 * 1024
private const val VERSION_HOST = "aqvnqdziuojbsczthtnn.supabase.co"
private const val VERSION_PATH = "/functions/v1/bibipet-visitor-api"

internal object VersionSyncHttp {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }
}

internal fun shouldRetryVersionHttpStatus(code: Int): Boolean =
    code == 408 || code == 429 || code in 500..599

internal fun isTrustedVersionEndpoint(candidateUrl: String): Boolean {
    return try {
        val uri = URI(candidateUrl)
        uri.scheme.equals("https", true) &&
            uri.host.equals(VERSION_HOST, true) &&
            (uri.port == -1 || uri.port == 443) &&
            uri.rawUserInfo == null &&
            uri.rawPath == VERSION_PATH &&
            uri.rawFragment == null
    } catch (_: Exception) { false }
}

/** Read only a small, successful JSON response from the pinned HTTPS version endpoint. */
internal fun readVersionResponse(response: Response): String? {
    if (!response.isSuccessful || !isTrustedVersionEndpoint(response.request.url.toString())) return null
    val body = response.body ?: return null
    val mediaType = body.contentType() ?: return null
    if (mediaType.type != "application" ||
        (mediaType.subtype != "json" && !mediaType.subtype.endsWith("+json"))) return null
    val declaredLength = body.contentLength()
    if (declaredLength > MAX_VERSION_RESPONSE_BYTES) return null

    return try {
        body.byteStream().use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                if (total > MAX_VERSION_RESPONSE_BYTES) return null
                output.write(buffer, 0, count)
            }
            output.toString(Charsets.UTF_8.name())
        }
    } catch (_: Exception) { null }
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
                    return@withContext if (shouldRetryVersionHttpStatus(response.code)) {
                        Result.retry()
                    } else {
                        Result.failure()
                    }
                }
                val version = parseSiteVersion(readVersionResponse(response))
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
