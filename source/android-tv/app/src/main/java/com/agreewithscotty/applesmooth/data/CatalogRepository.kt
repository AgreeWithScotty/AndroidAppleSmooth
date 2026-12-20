package com.agreewithscotty.applesmooth.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CatalogRepository(
    private val client: AppleClient,
) {
    suspend fun homeCached(): Pair<List<Shelf>, String?>? = withContext(Dispatchers.IO) {
        val body = client.cached(HOME_KEY) ?: return@withContext null
        runCatching { CatalogParser.canvasShelves(body) }.getOrNull()
    }

    suspend fun refreshHome(): Pair<List<Shelf>, String?> = withContext(Dispatchers.IO) {
        client.bootstrap()
        val first = client.get("/uts/v3/canvases/channels/tvs.sbd.4000", HOME_KEY)
        val (shelves, next) = CatalogParser.canvasShelves(first)
        if (next != null) {
            val second = client.get("/uts/v3/canvases/channels/tvs.sbd.4000?nextToken=$next", HOME_PAGE2_KEY)
            val (more, _) = CatalogParser.canvasShelves(second)
            (shelves + more) to null
        } else {
            shelves to next
        }
    }

    suspend fun rooms(): List<RoomRef> = withContext(Dispatchers.IO) {
        val body = client.cached(HOME_PAGE2_KEY) ?: client.get(
            "/uts/v3/canvases/channels/tvs.sbd.4000?nextToken=10",
            HOME_PAGE2_KEY,
        )
        val (shelves, _) = CatalogParser.canvasShelves(body)
        CatalogParser.roomsFromHome(shelves, body)
    }

    suspend fun room(roomId: String): List<Shelf> = withContext(Dispatchers.IO) {
        val body = client.get("/uts/v3/canvases/rooms/$roomId", "room-$roomId")
        CatalogParser.canvasShelves(body).first
    }

    suspend fun roomCached(roomId: String): List<Shelf>? = withContext(Dispatchers.IO) {
        client.cached("room-$roomId")?.let { CatalogParser.canvasShelves(it).first }
    }

    suspend fun shelfPage(shelfId: String, nextToken: String?): Shelf = withContext(Dispatchers.IO) {
        val path = if (nextToken.isNullOrBlank()) {
            "/uts/v3/shelves/$shelfId"
        } else {
            "/uts/v3/shelves/$shelfId?nextToken=$nextToken"
        }
        CatalogParser.shelfPage(client.get(path, "shelf-$shelfId-${nextToken.orEmpty()}"))
    }

    suspend fun allShelfItems(shelf: Shelf): Shelf = withContext(Dispatchers.IO) {
        val items = shelf.items.toMutableList()
        var token = shelf.nextToken
        var guard = 0
        while (!token.isNullOrBlank() && guard < 30) {
            val page = shelfPage(shelf.id, token)
            val fresh = page.items.filter { card -> items.none { it.id == card.id } }
            if (fresh.isEmpty()) break
            items += fresh
            token = page.nextToken
            guard++
        }
        shelf.copy(items = items, nextToken = null)
    }

    suspend fun search(term: String): List<Shelf> = withContext(Dispatchers.IO) {
        val encoded = java.net.URLEncoder.encode(term, Charsets.UTF_8.name())
        CatalogParser.searchShelves(client.get("/uts/v3/search?searchTerm=$encoded", "search-$term"))
    }

    suspend fun show(id: String): ShowDetail = withContext(Dispatchers.IO) {
        CatalogParser.showDetail(client.get("/uts/v3/shows/$id", "show-$id"))
    }

    suspend fun movie(id: String): MovieDetail = withContext(Dispatchers.IO) {
        CatalogParser.movieDetail(client.get("/uts/v3/movies/$id", "movie-$id"))
    }

    suspend fun episodes(showId: String): List<Episode> = withContext(Dispatchers.IO) {
        val collected = mutableListOf<Episode>()
        var skip = 0
        val take = 50
        var total = Int.MAX_VALUE
        while (skip < total && skip < 400) {
            val token = Paging.episodeToken(skip, take)
            val body = client.get(
                "/uts/v3/shows/$showId/episodes?nextToken=$token&selectedSeasonEpisodesOnly=false",
                "episodes-$showId-$token",
            )
            val (page, count) = CatalogParser.episodes(body)
            total = count
            if (page.isEmpty()) break
            collected += page.filter { episode -> collected.none { it.id == episode.id } }
            skip += page.size
            if (page.size < take) break
        }
        collected
    }

    suspend fun sports(): List<Shelf> = withContext(Dispatchers.IO) {
        val mls = CatalogParser.canvasShelves(
            client.get("/uts/v3/canvases/channels/tvs.sbd.7000", "sports-mls"),
        ).first
        val f1 = CatalogParser.canvasShelves(
            client.get("/uts/v3/canvases/channels/tvs.sbd.241000", "sports-f1"),
        ).first
        mls + f1
    }

    companion object {
        const val HOME_KEY = "home-canvas"
        const val HOME_PAGE2_KEY = "home-canvas-2"
        const val ROOM_TV = "edt.item.690d376a-3d01-4c9f-825e-79e3f8ba78ea"
        const val ROOM_MOVIES = "uts.room.movies-on-apple-tv"
        const val ROOM_KIDS = "uts.room.kids-tv-plus"
    }
}
