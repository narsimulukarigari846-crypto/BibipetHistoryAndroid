package `in`.bibipet.history

/**
 * A recovery may advance the installed website version only when the page
 * explicitly confirms completion and the target version is known.
 */
internal fun shouldPersistInstalledVersion(status: String, version: String?): Boolean {
    val recoveryConfirmed = status == "restored" || status == "no-snapshot-complete"
    return recoveryConfirmed && !version.isNullOrBlank() && version != "తెలియదు"
}
