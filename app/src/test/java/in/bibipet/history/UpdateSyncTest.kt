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
    fun rejectsEmptyResponse() {
        assertNull(parseSiteVersion(""))
        assertNull(parseSiteVersion(null))
    }
}
