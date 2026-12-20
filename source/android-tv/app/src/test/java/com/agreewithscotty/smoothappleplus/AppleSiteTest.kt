package com.agreewithscotty.smoothappleplus

import org.junit.Assert.*
import org.junit.Test

class AppleSiteTest {
    @Test fun startUsesAppleHomeOrSpecificCatalogPage() {
        for (url in listOf(null, "", "https://other.example/", "https://idmsa.apple.com/",
            "https://tv.apple.com/us/show/invalid", "https://tv.apple.com/us/movie/title/umc.cmc.abc?redirect=x")) {
            assertEquals(AppleSite.HOME, AppleSite.start(url))
        }
        for (type in listOf("show", "movie", "episode")) {
            val title = "https://tv.apple.com/us/$type/title/umc.cmc.abc123"
            assertEquals(title, AppleSite.start(title))
        }
    }

    @Test fun navigationStaysOnHttpsAppleHosts() {
        assertTrue(AppleSite.allows(AppleSite.HOME))
        assertTrue(AppleSite.allows("https://idmsa.apple.com/example?query=foo"))
        listOf("https://tv.apple.com.example.com/", "https://notapple.com", "https://tv.apple.com@other.example/",
            "https://user@tv.apple.com/", "https://tv.apple.com:8443/", "http://tv.apple.com/", "intent://tv.apple.com/",
            "https://example.com\\@tv.apple.com/", "file:///tmp/test", "javascript:void(0)", "about:blank",
            "https://tv.apple.com%2Eexample.org/").forEach { assertFalse(it, AppleSite.allows(it)) }
    }

    @Test fun protectedMediaOnlyOnAppleTV() {
        assertTrue(AppleSite.allows("https://tv.apple.com", media = true))
        assertFalse(AppleSite.allows("https://idmsa.apple.com/", media = true))
        assertFalse(AppleSite.allows("https://tv.apple.com.example.org/", media = true))
    }
}
