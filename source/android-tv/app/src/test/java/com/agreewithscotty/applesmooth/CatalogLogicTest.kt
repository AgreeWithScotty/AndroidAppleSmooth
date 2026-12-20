package com.agreewithscotty.applesmooth

import com.agreewithscotty.applesmooth.data.AppleClient
import com.agreewithscotty.applesmooth.data.ArtworkUrl
import com.agreewithscotty.applesmooth.data.CatalogParser
import com.agreewithscotty.applesmooth.data.Paging
import com.agreewithscotty.applesmooth.data.SessionGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogLogicTest {
    @Test
    fun artworkTemplateUsesExactPixels() {
        val url = ArtworkUrl.resolve(
            "https://is1-ssl.mzstatic.com/image/thumb/example/{w}x{h}sr.{f}",
            400,
            600,
        )
        assertEquals("https://is1-ssl.mzstatic.com/image/thumb/example/400x600sr.jpg", url)
        val cropped = ArtworkUrl.resolve("https://img/{w}x{h}{c}.{f}", 560, 315)
        assertEquals("https://img/560x315sr.jpg", cropped)
    }

    @Test
    fun storedSessionOpensHome() {
        assertTrue(SessionGate.startOnHome(true))
        assertFalse(SessionGate.startOnHome(false))
    }

    @Test
    fun episodeTokenAndNearEnd() {
        assertEquals("0:50", Paging.episodeToken(0, 50))
        assertTrue(Paging.nearEnd(18, 20))
        assertFalse(Paging.nearEnd(2, 20))
    }

    @Test
    fun parsesShowSeasonsAndTrailer() {
        val body = """
            {"data":{"content":{"id":"umc.cmc.show","title":"Ted Lasso","type":"Show","description":"Coach",
            "releaseDate":1597363200000,"rating":{"displayName":"TV-MA"},
            "genres":[{"name":"Comedy"}],
            "images":{"posterArt":{"url":"https://img/{w}x{h}.{f}","width":2000,"height":3000},
            "contentImage16X9":{"url":"https://wide/{w}x{h}.{f}","width":3840,"height":2160}},
            "previewVideoWide":{"playables":[{"assets":{"hlsUrl":"https://play.example/preview.m3u8"}}]}},
            "seasons":{"s1":{"id":"s1","title":"Season 1","seasonNumber":1},"s2":{"id":"s2","title":"Season 2","seasonNumber":2}}}}
        """.trimIndent()
        val detail = CatalogParser.showDetail(body)
        assertEquals("Ted Lasso", detail.card.title)
        assertEquals(2, detail.seasons.size)
        assertEquals("https://play.example/preview.m3u8", detail.trailerUrl)
        assertEquals("TV-MA", detail.card.rating)
    }

    @Test
    fun parsesEpisodesAndCanvas() {
        val episodes = CatalogParser.episodes(
            """{"data":{"totalEpisodeCount":2,"episodes":[
                {"id":"e1","title":"Pilot","seasonNumber":1,"episodeNumber":1,"duration":1800,
                 "images":{"contentImage":{"url":"https://still/{w}x{h}.{f}","width":3840,"height":2160}}}
            ]}}""",
        )
        assertEquals(1, episodes.first.size)
        assertEquals(2, episodes.second)
        assertEquals("Pilot", episodes.first.first().title)

        val canvas = CatalogParser.canvasShelves(
            """{"data":{"canvas":{"nextToken":"10","shelves":[{"id":"s","header":{"title":"New Releases"},
            "items":[{"id":"umc.cmc.1","title":"Severance","type":"Show","localizedType":"TV Show",
            "images":{"posterArt":{"url":"https://p/{w}x{h}.{f}","width":2000,"height":3000}}}]}]}}}""",
        )
        assertEquals("10", canvas.second)
        assertEquals("Severance", canvas.first.first().items.first().title)
    }

    @Test
    fun parsesBootstrapHtml() {
        val html = """{"developerToken":"abc.def.ghi","utsk":"token-value","v":"102","sfh":143441}"""
        val cfg = AppleClient.parseConfig(html)
        assertEquals("abc.def.ghi", cfg?.developerToken)
        assertEquals("token-value", cfg?.utsk)
        assertEquals("143441", cfg?.storefront)
    }
}
