package `in`.bibipet.history

/**
 * A recovery may advance the installed website version only when the page
 * explicitly confirms completion and the target version is known.
 */
internal fun shouldPersistInstalledVersion(status: String, version: String?): Boolean {
    val recoveryConfirmed = status == "restored" || status == "no-snapshot-complete"
    return recoveryConfirmed && !version.isNullOrBlank() && version != "తెలియదు"
}

/** Accept only HTTPS pages on the configured official host and the same normalized path. */
internal fun isSameOfficialRestorePage(first: String?, second: String?, officialUrl: String): Boolean {
    if (first.isNullOrBlank() || second.isNullOrBlank()) return false
    return try {
        val official = java.net.URI(officialUrl)
        val a = java.net.URI(first)
        val b = java.net.URI(second)
        if (!"https".equals(official.scheme, ignoreCase = true) ||
            !"https".equals(a.scheme, ignoreCase = true) ||
            !"https".equals(b.scheme, ignoreCase = true) ||
            official.host.isNullOrBlank() ||
            !official.host.equals(a.host, ignoreCase = true) ||
            !official.host.equals(b.host, ignoreCase = true) ||
            a.rawUserInfo != null || b.rawUserInfo != null ||
            !isDefaultHttpsPort(a.port) || !isDefaultHttpsPort(b.port)) return false
        fun isDefaultHttpsPort(port: Int): Boolean = port == -1 || port == 443
        fun normalizedPath(uri: java.net.URI): String =
            uri.path.orEmpty().trimEnd('/').ifBlank { "/" }
        normalizedPath(a) == normalizedPath(b)
    } catch (_: Exception) { false }
}

/** Retry only transient restore failures and never beyond the configured limit. */
internal fun shouldRetryRestore(status: String, attempt: Int, maxAttempts: Int): Boolean {
    if (maxAttempts <= 0 || attempt < 1 || attempt >= maxAttempts) return false
    return status == "partial" || status == "restore-error"
}
