package `in`.bibipet.history

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebViewCallbackPolicyTest {
    @Test
    fun acceptsCallbackOnlyFromCurrentLiveWebView() {
        assertTrue(shouldAcceptWebViewCallback(isCurrentWebView = true, activityDestroyed = false))
        assertFalse(shouldAcceptWebViewCallback(isCurrentWebView = false, activityDestroyed = false))
        assertFalse(shouldAcceptWebViewCallback(isCurrentWebView = true, activityDestroyed = true))
        assertFalse(shouldAcceptWebViewCallback(isCurrentWebView = false, activityDestroyed = true))
    }
}
