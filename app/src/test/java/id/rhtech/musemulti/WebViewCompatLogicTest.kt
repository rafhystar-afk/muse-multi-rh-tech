package id.rhtech.musemulti

import org.junit.Assert.assertEquals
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
}
