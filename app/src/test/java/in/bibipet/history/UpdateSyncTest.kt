package `in`.bibipet.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateSyncTest {

    @Test
    fun parsesVersionFromValidPayload() {
        assertEquals("20261230-video-songs-only-v2", parseSiteVersion("""{"version":"20261230-video-songs-only-v2"}"""))
    }

    @Test
    fun rejectsMissingVersion() {
        assertNull(parseSiteVersion("""{"status":"ok"}"""))
    }

    @Test
    fun rejectsBlankVersion() {
        assertNull(parseSiteVersion("""{"version":"   "}"""))
    }

    @Test
    fun rejectsMalformedJson() {
        assertNull(parseSiteVersion("""{"version":"""))
    }

    @Test
    fun acceptsVersionWithWhitespaceAndOtherFields() {
        assertEquals(
            "20261230-video-songs-only-v2",
            parseSiteVersion(""" { "status": "ok", "version" : "20261230-video-songs-only-v2", "cached": false } """)
        )
    }

    @Test
    fun rejectsNonStringVersion() {
        assertNull(parseSiteVersion("""{"version":20261230}"""))
    }

    @Test
    fun rejectsTrailingGarbageAfterJsonObject() {
        assertNull(parseSiteVersion("""{"version":"20261230"} unexpected"""))
    }

    @Test
    fun rejectsNonObjectPayload() {
        assertNull(parseSiteVersion("""[{"version":"20261230"}]"""))
    }

    @Test
    fun persistsVersionOnlyAfterConfirmedRecovery() {
        assertEquals(true, shouldPersistInstalledVersion("restored", "20261230-video-songs-only-v2"))
        assertEquals(true, shouldPersistInstalledVersion("no-snapshot-complete", "20261230-video-songs-only-v2"))
    }

    @Test
    fun doesNotPersistVersionForUnconfirmedRecovery() {
        assertEquals(false, shouldPersistInstalledVersion("snapshot-conflict", "20261230-video-songs-only-v2"))
        assertEquals(false, shouldPersistInstalledVersion("partial", "20261230-video-songs-only-v2"))
        assertEquals(false, shouldPersistInstalledVersion("restore-error", "20261230-video-songs-only-v2"))
    }

    @Test
    fun doesNotClearPendingRecoveryWithoutKnownVersion() {
        assertEquals(false, shouldPersistInstalledVersion("restored", ""))
        assertEquals(false, shouldPersistInstalledVersion("restored", "తెలియదు"))
        assertEquals(false, shouldPersistInstalledVersion("no-snapshot-complete", ""))
    }

    @Test
    fun rejectsEmptyResponse() {
        assertNull(parseSiteVersion(""))
        assertNull(parseSiteVersion(null))
    }
}
