package com.agreewithscotty.smoothappleplus

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class CatalogTest {
    private val starter = Catalog.read(File("src/main/assets/collection.json").readText())
    private val sample = starter.first()

    @Test fun collection() {
        assertEquals(16, starter.size)
        assertEquals(starter, Catalog.read(Catalog.encode(starter)))
        assertTrue(starter.all { it.image.isNotBlank() && it.hero.isNotBlank() })
        assertEquals(8, selection(Section.SHOWS, starter, emptyList(), "").size)
        assertEquals(8, selection(Section.MOVIES, starter, emptyList(), "").size)
        assertEquals(listOf(sample), selection(Section.SEARCH, starter, emptyList(), "   SEVER  "))
        assertTrue(selection(Section.SEARCH, starter, emptyList(), "Sci-Fi").any { it.title == "Silo" })
        assertTrue(selection(Section.SEARCH, starter, emptyList(), "No such title").isEmpty())
        assertEquals(2, selection(Section.SEARCH, starter, emptyList(), "tom hanks").size)
        assertEquals("TV-MA", sample.rating)
    }

    @Test fun localList() {
        val saved = toggle(toggle(emptyList(), sample), starter.last())
        assertEquals(sample, saved.last())
        assertEquals(listOf(starter.last()), toggle(saved, sample.copy(genre = "Updated")))
        assertEquals(saved, selection(Section.SAVED, emptyList(), saved, ""))
        assertTrue(Catalog.read("oops").isEmpty())
    }

    @Test fun originChecks() {
        assertFalse(Catalog.isDestination(sample.url + "?other=1"))
        assertFalse(Catalog.isDestination(sample.url.replace("apple.com", "apple.com.example.net")))
        assertFalse(Catalog.isPreview("https://play-edge.itunes.apple.com@other.test/playlist.m3u8"))
        assertFalse(Catalog.isMedia("https://vod-x.tv.apple.com.test/segment"))
        assertFalse(Catalog.isArt("http://is1-ssl.mzstatic.com/image/thumb/1"))
        assertFalse(Catalog.isArt("https://other.com/image/thumb/1"))
        assertFalse(Catalog.isMedia("file:///playlist.m3u8"))
        assertTrue(Catalog.isMedia("https://vod-ak-aoc.tv.apple.com/segment"))
    }

    @Test fun publicCardParsing() {
        val card = """<a href="${sample.url}?ctx=1"><img alt="A &amp; B"><div data-testid="caption">Thriller</div></a>"""
        val items = Catalog.discover(card + card + card.replace("tv.apple.com", "tv.other.test"))
        assertEquals(listOf(Title(sample.url, "A & B", "Thriller")), items)
        assertTrue(Catalog.discover("No results").isEmpty())
    }

    @Test fun wrongTitleCannotPlay() {
        assertTrue(runCatching { Catalog.details(sample, """<meta name="apple:content_id" content="other">""") }.isFailure)
    }

    @Test fun missingPreviewIsNotAnEpisode() {
        val head = """<meta name="apple:content_id" content="${sample.id}"><meta property="og:url" content="${sample.url}"></head>"""
        val page = head + """<a href="https://tv.apple.com/us/episode/first/umc.cmc.abc"><div class="title">First</div></a>"""
        val details = Catalog.details(sample, page)
        assertNull(details.preview)
        assertEquals("First", details.episodes.single().name)
    }

    // Optional regression against live captures, never packaged. Set APPLE_PUBLIC_PAGES to a local folder.
    @Test fun publicPages() {
        val dir = System.getenv("APPLE_PUBLIC_PAGES")
        org.junit.Assume.assumeTrue(!dir.isNullOrBlank())
        val shelf = Catalog.discover(File(dir, "home.html").readText())
        assertTrue(shelf.size >= 10)
        for (title in starter) {
            val slug = title.url.split('/').last { it != title.id }
            val parsed = Catalog.details(title, File(dir, "$slug.html").readText())
            assertNotNull(slug, parsed.preview)
            if (title == sample) {
                assertEquals("Good News About Hell", parsed.episodes.first().name)
                assertTrue(parsed.season.isNotBlank())
            }
            println("$slug preview=${parsed.preview != null} episodes=${parsed.episodes.size}")
        }
        println("Parsed ${shelf.size} unique public cards")
    }
}
