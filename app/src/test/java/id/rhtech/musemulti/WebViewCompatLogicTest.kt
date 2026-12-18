package id.rhtech.musemulti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v4.1.1: user-agent WebView tanpa penanda "; wv" untuk Spaces. */
class WebViewCompatLogicTest {

    @Test
    fun stripWebViewMarkerRemovesWv() {
        val ua = "Mozilla/5.0 (Linux; Android 16; Infinix X6886 Build/BP2A; wv) " +
            "AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/131.0 Mobile Safari/537.36"
        assertEquals(
            "Mozilla/5.0 (Linux; Android 16; Infinix X6886 Build/BP2A) " +
                "AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/131.0 Mobile Safari/537.36",
            stripWebViewMarker(ua)
        )
    }

    @Test
    fun stripWebViewMarkerKeepsPlainUserAgent() {
        val ua = "Mozilla/5.0 (Linux; Android 16) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36"
        assertEquals(ua, stripWebViewMarker(ua))
    }

    @Test
    fun stripWebViewMarkerHandlesNullAndEmpty() {
        assertEquals("", stripWebViewMarker(null))
        assertEquals("", stripWebViewMarker(""))
    }

    @Test
    fun spaceLikeUrlsSkipUsageObserver() {
        assertTrue(isSpaceLikeUrl("https://muse.ai/spaces/abc"))
        assertTrue(isSpaceLikeUrl("https://muse.ai/artifacts/xyz?x=1"))
        assertFalse(isSpaceLikeUrl("https://muse.ai/chat/123"))
        assertFalse(shouldInjectUsageObserver("https://muse.ai/spaces/abc"))
        assertTrue(shouldInjectUsageObserver("https://muse.ai/chat/123"))
        assertFalse(shouldInjectUsageObserver("https://example.com/chat"))
        assertFalse(shouldInjectUsageObserver(null))
    }

    @Test
    fun externalBrowserUrlOnlyHttp() {
        assertEquals("https://muse.ai/spaces/abc", externalBrowserUrl(" https://muse.ai/spaces/abc "))
        assertNull(externalBrowserUrl("about:blank"))
        assertNull(externalBrowserUrl("blob:https://muse.ai/x"))
        assertNull(externalBrowserUrl(null))
        assertNull(externalBrowserUrl(""))
    }
}
