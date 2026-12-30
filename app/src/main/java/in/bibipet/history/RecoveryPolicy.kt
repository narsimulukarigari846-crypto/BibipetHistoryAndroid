package `in`.bibipet.history

/**
 * A recovery may advance the installed website version only when the page
 * explicitly confirms completion and the target version is known.
 */
internal fun shouldPersistInstalledVersion(status: String, version: String?): Boolean {
    val recoveryConfirmed = status == "restored" || status == "no-snapshot-complete"
    return recoveryConfirmed && !version.isNullOrBlank() && version != "తెలియదు"
}

/** Accept only the configured HTTPS origin, with no user-info or nonstandard port. */
internal fun isOfficialHttpsOrigin(candidateUrl: String?, officialUrl: String): Boolean {
    if (candidateUrl.isNullOrBlank()) return false
    return try {
        val official = java.net.URI(officialUrl)
        val candidate = java.net.URI(candidateUrl)
        fun isDefaultHttpsPort(port: Int): Boolean = port == -1 || port == 443
        "https".equals(official.scheme, ignoreCase = true) &&
            "https".equals(candidate.scheme, ignoreCase = true) &&
            !official.host.isNullOrBlank() &&
            official.host.equals(candidate.host, ignoreCase = true) &&
            candidate.rawUserInfo == null &&
            isDefaultHttpsPort(candidate.port)
    } catch (_: Exception) { false }
}

/** Accept native bridge messages only from the trusted top-level document. */
internal fun shouldAcceptNativeBridgeMessage(
    isMainFrame: Boolean,
    sourceOrigin: String?,
    officialUrl: String
): Boolean = isMainFrame && isOfficialHttpsOrigin(sourceOrigin, officialUrl)

/** Redirect-safe recovery matching: same trusted HTTPS origin and normalized path. */
internal fun isSameOfficialRestorePage(first: String?, second: String?, officialUrl: String): Boolean {
    if (!isOfficialHttpsOrigin(first, officialUrl) ||
        !isOfficialHttpsOrigin(second, officialUrl)) return false
    return try {
        val a = java.net.URI(first!!)
        val b = java.net.URI(second!!)
        fun normalizedPath(uri: java.net.URI): String =
            uri.rawPath.orEmpty().trimEnd('/').ifBlank { "/" }
        normalizedPath(a) == normalizedPath(b)
    } catch (_: Exception) { false }
}

/** Retry only transient restore failures and never beyond the configured limit. */
internal fun shouldRetryRestore(status: String, attempt: Int, maxAttempts: Int): Boolean {
    if (maxAttempts <= 0 || attempt < 1 || attempt >= maxAttempts) return false
    return status == "partial" || status == "restore-error"
}
