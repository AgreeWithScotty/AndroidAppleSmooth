package com.agreewithscotty.smoothappleplus

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

const val HOME = "https://tv.apple.com/us"

data class Title(
    val url: String,
    val title: String,
    val genre: String = "",
    val year: String = "",
    val description: String = "",
    val image: String = "",
    val hero: String = "",
    val rating: String = "",
    val runtime: String = "",
    val cast: String = ""
) {
    val id get() = url.substringAfterLast('/')
    val kind get() = if ("/show/" in url) "Series" else "Movie"
    fun json() = JSONObject().put("url", url).put("title", title).put("genre", genre)
        .put("year", year).put("description", description).put("image", image).put("hero", hero)
        .put("rating", rating).put("runtime", runtime).put("cast", cast)
}

data class Episode(val label: String, val name: String, val url: String, val summary: String)
data class Details(val item: Title, val preview: String?, val episodes: List<Episode>, val season: String)

object Catalog {
    private val titleLink = Regex("""https://tv\.apple\.com/us/(?:show|movie)/[a-z0-9%-]+/umc\.cmc\.[a-z0-9]+""")
    private val episodeLink = Regex("""https://tv\.apple\.com/us/episode/[a-z0-9%-]+/umc\.cmc\.[a-z0-9]+""")
    private val artHost = Regex("""is\d+-ssl\.mzstatic\.com""")
    private val anchor = Regex("""<a\s[^>]*?href="(https://tv\.apple\.com/us/(?:show|movie|episode)/[^"]+)"[^>]*>""")
    private val meta = Regex("""<meta (?:name|property)="([^"]+)" content="([^"]*)"""")
    private val imageLink = Regex("""https://is\d+-ssl\.mzstatic\.com/image/thumb/[^" ,]+\.webp""")
    private val imageAlt = Regex("""<img alt="([^"]+)"""")
    private val hidden = Regex("""<span class="visually-hidden[^"]*">([^<]+)</span>""")
    private val caption = Regex("""data-testid="caption"[^>]*>([^<]+)""")
    private val date = Regex(""""datePublished":\s*"(\d{4})""")
    private val rating = Regex("""data-testid="information-rating-value">([^<]+)""")
    private val runtime = Regex("""data-testid="information-duration-value">([^<]+)""")
    private val schema = Regex("""<script id=schema:(?:tv-series|movie)[^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
    private val season = Regex("""data-testid="accessory-button-select-text">([^<]+)""")
    private val summary = Regex("""<p data-testid="truncate-text"[^>]*>(.*?)</p>""", RegexOption.DOT_MATCHES_ALL)
    private val tags = Regex("<[^>]*>")
    private val entities = Regex("""&(#\d+|#x[0-9a-fA-F]+|amp|quot|apos|nbsp|lt|gt);""")
    private fun decode(value: String) = entities.replace(value) { m ->
        when (val key = m.groupValues[1]) {
            "amp" -> "&"; "quot" -> "\""; "apos" -> "'"; "nbsp" -> " "; "lt" -> "<"; "gt" -> ">"
            else -> {
                val n = if (key.startsWith("#x")) key.drop(2).toIntOrNull(16) else key.drop(1).toIntOrNull()
                if (n != null && Character.isValidCodePoint(n)) String(Character.toChars(n)) else ""
            }
        }
    }.trim()

    private fun safeUri(value: String): URI? = runCatching { URI(value) }.getOrNull()?.takeIf {
        it.scheme == "https" && it.userInfo == null && it.port == -1 && it.host != null && it.fragment == null
    }

    fun isArt(value: String) = safeUri(value)?.let { artHost.matches(it.host) && it.path.startsWith("/image/thumb/") } == true
    fun isPreview(value: String) = safeUri(value)?.let {
        it.host == "play-edge.itunes.apple.com" && it.path.endsWith("/playlist.m3u8")
    } == true
    fun isMedia(value: String) = isPreview(value) || safeUri(value)?.host?.let {
        it.startsWith("vod-") && it.endsWith(".tv.apple.com")
    } == true

    fun isTitle(value: String) = titleLink.matches(value)
    fun isDestination(value: String) = isTitle(value) || episodeLink.matches(value)

    fun encode(items: List<Title>) = JSONArray().apply { items.forEach { put(it.json()) } }.toString()
    fun read(text: String): List<Title> = runCatching {
        val data = JSONArray(text)
        (0 until data.length()).mapNotNull { i ->
            val row = data.optJSONObject(i) ?: return@mapNotNull null
            val url = row.optString("url")
            val title = row.optString("title")
            if (!isTitle(url) || title.isBlank()) return@mapNotNull null
            Title(url, title, row.optString("genre"), row.optString("year"), row.optString("description"),
                row.optString("image").takeIf(::isArt).orEmpty(), row.optString("hero").takeIf(::isArt).orEmpty(),
                row.optString("rating"), row.optString("runtime"), row.optString("cast"))
        }.distinctBy { it.id }
    }.getOrDefault(emptyList())

    // Only use links from rendered public cards. Ignore embedded scripts and account data.
    private fun cards(html: String) = anchor.findAll(html.substringBefore("<script type=\"application/json\""))
        .mapNotNull { m ->
            val start = m.range.last + 1
            val end = html.indexOf("</a>", start)
            if (end < start || end - start > 32000) null
            else m.groupValues[1].substringBefore('?') to html.substring(start, end)
        }

    private fun String.extract(pattern: Regex) = decode(pattern.find(this)?.groupValues?.get(1).orEmpty())
    fun discover(html: String) = cards(html).mapNotNull { (url, card) ->
        if (!isTitle(url)) return@mapNotNull null
        val title = card.extract(imageAlt).ifBlank { card.extract(hidden) }
        if (title.isBlank()) return@mapNotNull null
        val art = imageLink.findAll(card).take(2).lastOrNull()?.value?.takeIf(::isArt).orEmpty()
        Title(url, title, card.extract(caption), image = art)
    }.distinctBy { it.id }.take(100).toList()

    fun details(item: Title, html: String): Details {
        val head = html.substringBefore("</head>")
        val fields = meta.findAll(head).associate { it.groupValues[1] to decode(it.groupValues[2]) }
        require(isTitle(item.url) && fields["apple:content_id"] == item.id &&
            fields["og:url"]?.substringBefore('?')?.substringAfterLast('/') == item.id) { "Unmatched title" }
        val art = imageLink.findAll(html.substringBefore("<h1")).map { it.value }
            .firstOrNull { "/1200x675" in it && isArt(it) }
        val synopsis = summary.find(html)?.groupValues?.get(1)?.replace(tags, "")?.let(::decode)
        val cast = runCatching {
            val json = schema.find(head)?.groupValues?.get(1) ?: return@runCatching ""
            val actors = JSONObject(json).optJSONArray("actor") ?: return@runCatching ""
            (0 until minOf(actors.length(), 6)).mapNotNull { actors.optJSONObject(it)?.optString("name") }
                .filter { it.isNotBlank() }.joinToString(", ")
        }.getOrNull()
        val full = item.copy(
            genre = fields["apple:description"].orEmpty().ifBlank { item.genre },
            year = head.extract(date).ifBlank { item.year },
            description = item.description.ifBlank { synopsis.orEmpty().take(550) },
            image = fields["og:image"]?.takeIf(::isArt) ?: item.image,
            hero = art ?: item.hero,
            rating = html.extract(rating).substringBefore(" for ").ifBlank { item.rating },
            runtime = html.extract(runtime).ifBlank { item.runtime },
            cast = cast.orEmpty().ifBlank { item.cast }
        )
        val preview = fields["og:video"]?.takeIf { isPreview(it) &&
            fields["og:video:type"].equals("application/x-mpegURL", ignoreCase = true) }
        val episodes = if (item.kind == "Series") cards(html).mapNotNull { (url, card) ->
            if (!episodeLink.matches(url)) return@mapNotNull null
            fun part(name: String) = card.extract(Regex("""<div class="$name(?: [^"]*)?">([^<]+)"""))
            val name = part("title").ifBlank { return@mapNotNull null }
            Episode(part("tag"), name, url, part("description"))
        }.distinctBy { it.url }.take(30).toList() else emptyList()
        return Details(full, preview, episodes, html.extract(season))
    }
}

enum class Section(val label: String) {
    HOME("Home"), SHOWS("Series"), MOVIES("Movies"), SAVED("Watchlist"), SEARCH("Search")
}

fun selection(section: Section, items: List<Title>, saved: List<Title>, query: String): List<Title> =
    when (section) {
        Section.HOME -> items
        Section.SHOWS -> items.filter { it.kind == "Series" }
        Section.MOVIES -> items.filter { it.kind == "Movie" }
        Section.SAVED -> saved
        Section.SEARCH -> items.filter {
            val term = query.trim()
            it.title.contains(term, true) || it.genre.contains(term, true) || it.year.contains(term, true) ||
                it.cast.replace('\u00a0', ' ').contains(term, true)
        }
    }

fun toggle(saved: List<Title>, item: Title): List<Title> =
    if (saved.any { it.id == item.id }) saved.filterNot { it.id == item.id } else listOf(item) + saved
