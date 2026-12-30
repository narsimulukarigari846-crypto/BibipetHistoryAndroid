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
    fun acceptsOnlyOfficialHttpsOriginForWebViewNavigation() {
        assertEquals(true, isOfficialHttpsOrigin(
            "https://bibipet-history-live-free.onrender.com/new-page?x=1",
            "https://bibipet-history-live-free.onrender.com/"
        ))
        assertEquals(false, isOfficialHttpsOrigin(
            "https://evil.example/new-page",
            "https://bibipet-history-live-free.onrender.com/"
        ))
        assertEquals(false, isOfficialHttpsOrigin(
            "http://bibipet-history-live-free.onrender.com/",
            "https://bibipet-history-live-free.onrender.com/"
        ))
        assertEquals(false, isOfficialHttpsOrigin(
            "https://bibipet-history-live-free.onrender.com.attacker.example/",
            "https://bibipet-history-live-free.onrender.com/"
        ))
    }

    @Test
    fun allowsOnlySafeExternalNavigationSchemes() {
        assertEquals(true, isSafeExternalNavigation("https://example.com/path"))
        assertEquals(true, isSafeExternalNavigation("http://example.com/path"))
        assertEquals(true, isSafeExternalNavigation("mailto:help@example.com"))
        assertEquals(true, isSafeExternalNavigation("tel:+911234567890"))
        assertEquals(false, isSafeExternalNavigation("javascript:alert(1)"))
        assertEquals(false, isSafeExternalNavigation("intent://example.com/#Intent;scheme=https;end"))
        assertEquals(false, isSafeExternalNavigation("file:///etc/passwd"))
        assertEquals(false, isSafeExternalNavigation("content://provider/item"))
        assertEquals(false, isSafeExternalNavigation("data:text/html,hello"))
        assertEquals(false, isSafeExternalNavigation("blob:https://example.com/id"))
    }

    @Test
    fun rejectsUnsafeExternalHttpUrls() {
        assertEquals(false, isSafeExternalNavigation("https://user@example.com/path"))
        assertEquals(false, isSafeExternalNavigation("https://example.com:8443/path"))
        assertEquals(false, isSafeExternalNavigation("http://example.com:8080/path"))
        assertEquals(false, isSafeExternalNavigation("https:///missing-host"))
        assertEquals(false, isSafeExternalNavigation("tel:javascript:alert(1)"))
        assertEquals(false, isSafeExternalNavigation("mailto:help@example.com%0d%0aBcc:evil@example.com"))
    }

    @Test
    fun nativeBridgeRequiresOfficialTopLevelDocument() {
        val official = "https://bibipet-history-live-free.onrender.com/"
        assertEquals(true, shouldAcceptNativeBridgeMessage(
            true, "https://bibipet-history-live-free.onrender.com", official
        ))
        assertEquals(false, shouldAcceptNativeBridgeMessage(
            false, "https://bibipet-history-live-free.onrender.com", official
        ))
        assertEquals(false, shouldAcceptNativeBridgeMessage(
            true, "https://attacker.example", official
        ))
        assertEquals(false, shouldAcceptNativeBridgeMessage(
            true, "http://bibipet-history-live-free.onrender.com", official
        ))
    }

    @Test
    fun acceptsRedirectsOnSameOfficialHttpsPath() {
        assertEquals(true, isSameOfficialRestorePage(
            "https://bibipet-history-live-free.onrender.com/forms/?from=old",
            "https://bibipet-history-live-free.onrender.com/forms#restored",
            "https://bibipet-history-live-free.onrender.com/"
        ))
    }

    @Test
    fun doesNotTreatEncodedPathSeparatorsAsRealSeparators() {
        assertEquals(false, isSameOfficialRestorePage(
            "https://bibipet-history-live-free.onrender.com/forms%2Fadmin",
            "https://bibipet-history-live-free.onrender.com/forms/admin",
            "https://bibipet-history-live-free.onrender.com/"
        ))
    }

    @Test
    fun rejectsUntrustedRestoreUrls() {
        assertEquals(false, isSameOfficialRestorePage(
            "http://bibipet-history-live-free.onrender.com/forms",
            "https://bibipet-history-live-free.onrender.com/forms",
            "https://bibipet-history-live-free.onrender.com/"
        ))
        assertEquals(false, isSameOfficialRestorePage(
            "https://evil.example/forms",
            "https://bibipet-history-live-free.onrender.com/forms",
            "https://bibipet-history-live-free.onrender.com/"
        ))
        assertEquals(false, isSameOfficialRestorePage(
            "not a url", "https://bibipet-history-live-free.onrender.com/forms",
            "https://bibipet-history-live-free.onrender.com/"
        ))
    }

    @Test
    fun rejectsNonStandardPortsAndUserInfo() {
        assertEquals(false, isSameOfficialRestorePage(
            "https://bibipet-history-live-free.onrender.com:8443/forms",
            "https://bibipet-history-live-free.onrender.com/forms",
            "https://bibipet-history-live-free.onrender.com/"
        ))
        assertEquals(false, isSameOfficialRestorePage(
            "https://attacker@bibipet-history-live-free.onrender.com/forms",
            "https://bibipet-history-live-free.onrender.com/forms",
            "https://bibipet-history-live-free.onrender.com/"
        ))
        assertEquals(false, isSameOfficialRestorePage(
            "https://bibipet-history-live-free.onrender.com/forms",
            "https://bibipet-history-live-free.onrender.com/forms",
            "http://bibipet-history-live-free.onrender.com/"
        ))
    }

    @Test
    fun retriesOnlyTransientRestoreFailuresWithinLimit() {
        assertEquals(true, shouldRetryRestore("partial", 1, 6))
        assertEquals(true, shouldRetryRestore("restore-error", 5, 6))
        assertEquals(false, shouldRetryRestore("snapshot-conflict", 1, 6))
        assertEquals(false, shouldRetryRestore("restored", 1, 6))
        assertEquals(false, shouldRetryRestore("partial", 6, 6))
        assertEquals(false, shouldRetryRestore("partial", 0, 6))
    }

    @Test
    fun decodesEscapedJsonVersionString() {
        assertEquals("site\"release", parseSiteVersion("""{"version":"site\"release"}"""))
    }

    @Test
    fun rejectsMalformedObjectWithTrailingContent() {
        assertNull(parseSiteVersion("""{"version":"20261230"} trailing"""))
    }

    @Test
    fun trimsWhitespaceAroundVersionValue() {
        assertEquals("20261230-v3", parseSiteVersion("""{"version":"  20261230-v3  "}"""))
    }

    @Test
    fun rejectsNonObjectAndNullVersionValues() {
        assertNull(parseSiteVersion("""null"""))
        assertNull(parseSiteVersion("""{"version":null}"""))
        assertNull(parseSiteVersion("""{"version":false}"""))
    }

    @Test
    fun rejectsEmptyResponse() {
        assertNull(parseSiteVersion(""))
        assertNull(parseSiteVersion(null))
    }
}
