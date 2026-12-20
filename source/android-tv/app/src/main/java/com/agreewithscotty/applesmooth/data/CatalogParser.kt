package com.agreewithscotty.applesmooth.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

object CatalogParser {
    fun canvasShelves(body: String): Pair<List<Shelf>, String?> {
        val canvas = JSONObject(body).getJSONObject("data").getJSONObject("canvas")
        val shelves = parseShelves(canvas.optJSONArray("shelves"))
        return shelves to canvas.optString("nextToken").ifBlank { null }
    }

    fun shelfPage(body: String): Shelf {
        val shelf = JSONObject(body).getJSONObject("data").getJSONObject("shelf")
        return parseShelf(shelf)
    }

    fun searchShelves(body: String): List<Shelf> {
        val canvas = JSONObject(body).getJSONObject("data").optJSONObject("canvas") ?: return emptyList()
        return parseShelves(canvas.optJSONArray("shelves"))
    }

    fun showDetail(body: String): ShowDetail {
        val data = JSONObject(body).getJSONObject("data")
        val content = data.getJSONObject("content")
        val seasonsObj = data.optJSONObject("seasons") ?: JSONObject()
        val seasons = seasonsObj.keys().asSequence().map { key ->
            val season = seasonsObj.getJSONObject(key)
            Season(
                id = season.optString("id", key),
                title = season.optString("title", "Season"),
                seasonNumber = season.optInt("seasonNumber", 0),
            )
        }.sortedBy { it.seasonNumber }.toList()
        return ShowDetail(
            card = parseCard(content).copy(seasonCount = seasons.size.takeIf { it > 0 }),
            synopsis = content.optString("description"),
            seasons = seasons,
            trailerUrl = trailerUrl(content),
        )
    }

    fun movieDetail(body: String): MovieDetail {
        val data = JSONObject(body).getJSONObject("data")
        val content = data.getJSONObject("content")
        val duration = content.optInt("duration").takeIf { it > 0 }?.let { "${it / 60}m" }
        return MovieDetail(
            card = parseCard(content),
            synopsis = content.optString("description"),
            trailerUrl = trailerUrl(content),
            durationLabel = duration,
        )
    }

    fun episodes(body: String): Pair<List<Episode>, Int> {
        val data = JSONObject(body).getJSONObject("data")
        val array = data.optJSONArray("episodes") ?: JSONArray()
        val items = buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val duration = obj.optInt("duration").takeIf { it > 0 }?.let { "${it / 60}m" }
                add(
                    Episode(
                        id = obj.getString("id"),
                        title = obj.optString("title"),
                        seasonNumber = obj.optInt("seasonNumber"),
                        episodeNumber = obj.optInt("episodeNumber"),
                        durationLabel = duration,
                        still = artwork(obj.optJSONObject("images"), "contentImage", "posterArt", "shelfItemImage"),
                        synopsis = obj.optString("description").ifBlank { null },
                    ),
                )
            }
        }
        return items to data.optInt("totalEpisodeCount", items.size)
    }

    fun roomsFromHome(shelves: List<Shelf>, rawBody: String): List<RoomRef> {
        val canvas = JSONObject(rawBody).getJSONObject("data").getJSONObject("canvas")
        val array = canvas.optJSONArray("shelves") ?: return emptyList()
        val rooms = mutableListOf<RoomRef>()
        for (i in 0 until array.length()) {
            val shelf = array.getJSONObject(i)
            val items = shelf.optJSONArray("items") ?: continue
            for (j in 0 until items.length()) {
                val item = items.getJSONObject(j)
                if (item.optString("type") == "Room") {
                    rooms += RoomRef(
                        id = item.getString("id"),
                        title = cleanTitle(item.optString("title")),
                        art = artwork(item.optJSONObject("images"), "shelfItemImage", "posterArt"),
                    )
                }
            }
        }
        return rooms.distinctBy { it.id }
    }

    private fun parseShelves(array: JSONArray?): List<Shelf> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val shelf = parseShelf(array.getJSONObject(i))
                if (shelf.items.isNotEmpty() || shelf.title.isNotBlank()) add(shelf)
            }
        }
    }

    private fun parseShelf(shelf: JSONObject): Shelf {
        val header = shelf.optJSONObject("header")
        val title = cleanTitle(
            header?.optString("title").orEmpty().ifBlank { shelf.optString("title") },
        )
        val items = shelf.optJSONArray("items") ?: JSONArray()
        val cards = buildList {
            for (i in 0 until items.length()) {
                val item = items.getJSONObject(i)
                val type = item.optString("type")
                if (type == "Brand" || type == "Room") {
                    if (type == "Room") {
                        add(
                            TitleCard(
                                id = item.getString("id"),
                                title = cleanTitle(item.optString("title")),
                                type = "Room",
                                poster = artwork(item.optJSONObject("images"), "shelfItemImage", "posterArt"),
                                keyArt = artwork(item.optJSONObject("images"), "shelfItemImage"),
                                logo = null,
                                year = null,
                                rating = null,
                                genres = "Collection",
                            ),
                        )
                    }
                    continue
                }
                if (item.optString("id").isBlank() || item.optString("title").isBlank()) continue
                add(parseCard(item))
            }
        }
        return Shelf(
            id = shelf.optString("id"),
            title = title,
            items = cards,
            nextToken = shelf.optString("nextToken").ifBlank { null },
        )
    }

    fun parseCard(item: JSONObject): TitleCard {
        val images = item.optJSONObject("images")
        val rating = item.optJSONObject("rating")?.optString("displayName")
        val genres = item.optJSONArray("genres")?.let { array ->
            buildList {
                for (i in 0 until minOf(array.length(), 2)) {
                    add(array.getJSONObject(i).optString("name"))
                }
            }.filter { it.isNotBlank() }.joinToString(", ")
        }
        return TitleCard(
            id = item.optString("id"),
            title = cleanTitle(item.optString("title").ifBlank { item.optString("name") }),
            type = item.optString("localizedType").ifBlank { item.optString("type") },
            poster = artwork(images, "posterArt", "contentImageTall", "shelfItemImage"),
            keyArt = artwork(images, "shelfImageBackground", "contentImage16X9", "shelfItemImage", "contentImage"),
            logo = artwork(images, "contentLogo"),
            year = yearOf(item.optLong("releaseDate").takeIf { it > 0 } ?: item.optLong("eventTime")),
            rating = rating?.ifBlank { null },
            genres = genres?.ifBlank { null },
        )
    }

    private fun artwork(images: JSONObject?, vararg keys: String): Artwork? {
        if (images == null) return null
        for (key in keys) {
            val obj = images.optJSONObject(key) ?: continue
            val template = obj.optString("url").ifBlank { obj.optString("template") }
            if (template.isBlank()) continue
            return Artwork(
                template = template,
                width = obj.optInt("width", 0),
                height = obj.optInt("height", 0),
            )
        }
        return null
    }

    private fun trailerUrl(content: JSONObject): String? {
        val preview = content.optJSONObject("previewVideoWide") ?: content.optJSONObject("backgroundVideo")
        val playables = preview?.optJSONArray("playables")
        if (playables != null && playables.length() > 0) {
            val assets = playables.getJSONObject(0).optJSONObject("assets")
            val hls = assets?.optString("hlsUrl").orEmpty()
            if (hls.isNotBlank()) return hls
        }
        val assets = preview?.optJSONObject("assets")
        return assets?.optString("hlsUrl")?.ifBlank { null }
    }

    private fun yearOf(epochMs: Long): String? {
        if (epochMs <= 0L) return null
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.timeInMillis = epochMs
        return calendar.get(Calendar.YEAR).toString()
    }

    private fun cleanTitle(value: String): String = value.replace("\ufeff", "").trim()
}
