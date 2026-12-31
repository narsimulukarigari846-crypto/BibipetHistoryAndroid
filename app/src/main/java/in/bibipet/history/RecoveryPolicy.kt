package `in`.bibipet.history

/**
 * A recovery may advance the installed website version only when the page
 * explicitly confirms completion and the target version is known.
 */
internal fun shouldPersistInstalledVersion(status: String, version: String?): Boolean {
    val recoveryConfirmed = status == "restored" || status == "no-snapshot-complete"
    return recoveryConfirmed && !version.isNullOrBlank() && version != "తెలియదు"
}

/** Auto-apply only after a verified live version and a fully loaded official page, with no recovery conflict. */
internal fun shouldAutoApplyUpdate(
    isOfficialPage: Boolean,
    pageFullyLoaded: Boolean,
    liveVersionVerified: Boolean,
    hasPendingRecovery: Boolean,
    busy: Boolean,
    restoreInProgress: Boolean,
    latestVersion: String?,
    installedVersion: String?
): Boolean = isOfficialPage && pageFullyLoaded && liveVersionVerified &&
    !hasPendingRecovery && !busy && !restoreInProgress &&
    !latestVersion.isNullOrBlank() && latestVersion != "తెలియదు" &&
    isVersionUpdateAvailable(latestVersion, installedVersion)

/**
 * Numeric website versions are monotonic: never auto-apply an older release.
 * Opaque release identifiers retain the existing change-detection behavior.
 */
internal fun isVersionUpdateAvailable(latestVersion: String, installedVersion: String?): Boolean {
    if (latestVersion.isBlank() || latestVersion == "తెలియదు") return false
    if (installedVersion.isNullOrBlank() || installedVersion == "తెలియదు") return true
    val latestNumber = latestVersion.toLongOrNull()
    val installedNumber = installedVersion.toLongOrNull()
    return if (latestNumber != null && installedNumber != null) {
        latestNumber > installedNumber
    } else {
        latestVersion != installedVersion
    }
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

/** Allow only ordinary browser, dialer, or email hand-offs outside the app origin. */
internal fun isSafeExternalNavigation(candidateUrl: String?): Boolean {
    if (candidateUrl.isNullOrBlank() || candidateUrl.any { it.code < 32 || it.code == 127 }) return false
    return try {
        val candidate = java.net.URI(candidateUrl)
        when (candidate.scheme?.lowercase(java.util.Locale.ROOT)) {
            "https", "http" -> !candidate.host.isNullOrBlank() &&
                candidate.rawUserInfo == null &&
                (candidate.port == -1 || candidate.port == if (candidate.scheme.equals("https", true)) 443 else 80)
            "mailto" -> candidate.rawSchemeSpecificPart.isNotBlank() &&
                candidate.rawSchemeSpecificPart.none { it.code < 32 || it.code == 127 } &&
                !Regex("%0[ad]", RegexOption.IGNORE_CASE).containsMatchIn(candidate.rawSchemeSpecificPart)
            "tel" -> candidate.rawSchemeSpecificPart.matches(Regex("[+0-9(). -]{3,32}"))
            else -> false
        }
    } catch (_: Exception) { false }
}

/** Ignore asynchronous WebView results after replacement or Activity destruction. */
internal fun shouldAcceptWebViewCallback(isCurrentWebView: Boolean, activityDestroyed: Boolean): Boolean =
    isCurrentWebView && !activityDestroyed
