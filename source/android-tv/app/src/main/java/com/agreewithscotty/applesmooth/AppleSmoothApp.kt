package com.agreewithscotty.applesmooth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.tv.material3.darkColorScheme
import com.agreewithscotty.applesmooth.data.CatalogRepository
import com.agreewithscotty.applesmooth.data.Episode
import com.agreewithscotty.applesmooth.data.LibraryStore
import com.agreewithscotty.applesmooth.data.MovieDetail
import com.agreewithscotty.applesmooth.data.Paging
import com.agreewithscotty.applesmooth.data.PlaybackRequest
import com.agreewithscotty.applesmooth.data.RoomRef
import com.agreewithscotty.applesmooth.data.SessionStore
import com.agreewithscotty.applesmooth.data.Shelf
import com.agreewithscotty.applesmooth.data.ShowDetail
import com.agreewithscotty.applesmooth.data.TitleCard
import com.agreewithscotty.applesmooth.player.PlayerScreen
import com.agreewithscotty.applesmooth.ui.ActionChip
import com.agreewithscotty.applesmooth.ui.ArtImage
import com.agreewithscotty.applesmooth.ui.FocusFrame
import com.agreewithscotty.applesmooth.ui.PlaceholderPoster
import com.agreewithscotty.applesmooth.ui.PosterTile
import com.agreewithscotty.applesmooth.ui.RetryBar
import com.agreewithscotty.applesmooth.ui.Room
import com.agreewithscotty.applesmooth.ui.Type
import com.agreewithscotty.applesmooth.ui.WideTile
import kotlinx.coroutines.launch

private enum class Dest(val label: String, val tag: String) {
    Home("Home", "nav-home"),
    Shows("TV Shows", "nav-shows"),
    Movies("Movies", "nav-movies"),
    Collections("Collections", "nav-collections"),
    Sports("Sports", "nav-sports"),
    UpNext("Up Next", "nav-upnext"),
    Progress("In Progress", "nav-progress"),
    Search("Search", "nav-search"),
    Settings("Settings", "nav-settings"),
}

private sealed class Route {
    data object SignIn : Route()
    data class Board(val dest: Dest) : Route()
    data class Genre(val room: RoomRef) : Route()
    data class Series(val id: String) : Route()
    data class Movie(val id: String) : Route()
    data class Play(val request: PlaybackRequest) : Route()
}

@Composable
fun AppleSmoothApp(
    startHome: Boolean,
    session: SessionStore,
    catalog: CatalogRepository,
    library: LibraryStore,
) {
    MaterialTheme(colorScheme = darkColorScheme()) {
        var route by remember { mutableStateOf<Route>(if (startHome) Route.Board(Dest.Home) else Route.SignIn) }
        var stack by remember { mutableStateOf(listOf<Route>()) }
        var focusedCard by remember { mutableStateOf<TitleCard?>(null) }

        fun open(next: Route) {
            stack = stack + route
            route = next
        }

        fun back() {
            if (stack.isNotEmpty()) {
                route = stack.last()
                stack = stack.dropLast(1)
            }
        }

        BackHandler(enabled = route !is Route.SignIn && !(route is Route.Board && (route as Route.Board).dest == Dest.Home && stack.isEmpty())) {
            if (route is Route.Board && (route as Route.Board).dest != Dest.Home) {
                route = Route.Board(Dest.Home)
                stack = emptyList()
            } else {
                back()
            }
        }

        when (val current = route) {
            Route.SignIn -> SignInScreen(
                onContinue = {
                    session.signIn("Living Room")
                    route = Route.Board(Dest.Home)
                    stack = emptyList()
                },
            )
            is Route.Play -> PlayerScreen(current.request, library, onBack = { back() })
            is Route.Series -> SeriesScreen(
                id = current.id,
                catalog = catalog,
                library = library,
                onPlay = { open(Route.Play(it)) },
            )
            is Route.Movie -> MovieScreen(
                id = current.id,
                catalog = catalog,
                library = library,
                onPlay = { open(Route.Play(it)) },
            )
            is Route.Genre -> GenreWall(
                room = current.room,
                catalog = catalog,
                onOpen = { card -> openTitle(card, ::open) },
                onFocus = { focusedCard = it },
            )
            is Route.Board -> Row(
                Modifier
                    .fillMaxSize()
                    .background(Room.Black),
            ) {
                TicketRail(
                    current = current.dest,
                    onSelect = { dest ->
                        route = Route.Board(dest)
                        stack = emptyList()
                    },
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(end = Room.Overscan, top = 28.dp, bottom = 24.dp),
                ) {
                    when (current.dest) {
                        Dest.Home -> HomeBoard(catalog, focusedCard, { focusedCard = it }, { openTitle(it, ::open) }, { open(Route.Genre(it)) })
                        Dest.Shows -> RoomBoard("TV Shows", CatalogRepository.ROOM_TV, catalog, { focusedCard = it }, { openTitle(it, ::open) }, { open(Route.Genre(it)) })
                        Dest.Movies -> RoomBoard("Movies", CatalogRepository.ROOM_MOVIES, catalog, { focusedCard = it }, { openTitle(it, ::open) }, { open(Route.Genre(it)) })
                        Dest.Collections -> CollectionsBoard(catalog, { open(Route.Genre(it)) })
                        Dest.Sports -> SportsBoard(catalog, { focusedCard = it }, { card ->
                            open(
                                Route.Play(
                                    PlaybackRequest(
                                        id = card.id,
                                        title = card.title,
                                        streamUrl = null,
                                        licenseUrl = null,
                                        entitlementNote = "Live and recent sports playback needs Apple’s official TV app entitlement and Widevine license.",
                                    ),
                                ),
                            )
                        })
                        Dest.UpNext -> LibraryBoard("Up Next", library.upNext(), { focusedCard = it }, { openTitle(it, ::open) })
                        Dest.Progress -> ProgressBoard(library, { item ->
                            open(
                                Route.Play(
                                    PlaybackRequest(
                                        id = item.id,
                                        title = item.title,
                                        streamUrl = null,
                                        licenseUrl = null,
                                        resumeMs = item.positionMs,
                                        entitlementNote = "Resume is stored on this TV. Feature playback still needs Apple’s official entitlement.",
                                    ),
                                ),
                            )
                        })
                        Dest.Search -> SearchBoard(catalog, { focusedCard = it }, { openTitle(it, ::open) })
                        Dest.Settings -> SettingsBoard(session) {
                            session.signOut()
                            route = Route.SignIn
                            stack = emptyList()
                        }
                    }
                }
            }
        }
    }
}

private fun openTitle(card: TitleCard, open: (Route) -> Unit) {
    when (card.type) {
        "Room" -> open(Route.Genre(RoomRef(card.id, card.title, card.keyArt)))
        "Movie" -> open(Route.Movie(card.id))
        "SportingEvent", "NotableMoment", "Promotional" -> open(
            Route.Play(
                PlaybackRequest(
                    id = card.id,
                    title = card.title,
                    streamUrl = null,
                    licenseUrl = null,
                    entitlementNote = "This sports item needs Apple’s official TV app entitlement.",
                ),
            ),
        )
        else -> open(Route.Series(card.id))
    }
}

@Composable
private fun TicketRail(current: Dest, onSelect: (Dest) -> Unit) {
    Column(
        modifier = Modifier
            .width(220.dp)
            .fillMaxHeight()
            .background(Room.Rail)
            .padding(start = 28.dp, top = 28.dp, end = 12.dp)
            .testTag("ticket-rail"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("PROJECTION", style = Type.Meta)
        Text("ROOM", style = Type.Title)
        Spacer(Modifier.height(12.dp))
        Dest.entries.forEach { dest ->
            FocusFrame(tag = dest.tag, onClick = { onSelect(dest) }) { focused ->
                val selected = dest == current
                Text(
                    text = dest.label,
                    style = Type.Rail.copy(color = if (focused || selected) Room.Ivory else Room.Mute),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (selected) Room.Panel else Room.Rail)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun SignInScreen(onContinue: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Room.Black)
            .padding(Room.Overscan)
            .testTag("screen-signin"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Sign in for this TV", style = Type.Display)
        Text(
            "Apple’s official Android TV app signs in with the remote, or with a QR code and a code at link.apple.com. Apple does not publish that device-code service for other apps, so this screen keeps a local profile on this installation.",
            style = Type.Body,
        )
        Text("Catalog browsing uses Apple’s public TV listings. Subscription playback stays with Apple’s official app.", style = Type.Body)
        Box(Modifier.focusRequester(focus)) {
            ActionChip("Continue on this TV", "signin-continue", onContinue)
        }
    }
}

@Composable
private fun HomeBoard(
    catalog: CatalogRepository,
    focused: TitleCard?,
    onFocus: (TitleCard) -> Unit,
    onOpen: (TitleCard) -> Unit,
    onRoom: (RoomRef) -> Unit,
) {
    var shelves by remember { mutableStateOf<List<Shelf>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            error = null
            runCatching { catalog.homeCached() }.getOrNull()?.let { shelves = it.first }
            runCatching { catalog.refreshHome() }
                .onSuccess { shelves = it.first }
                .onFailure { if (shelves.isEmpty()) error = it.message ?: "Catalog request failed" }
        }
    }
    LaunchedEffect(Unit) { load() }

    Column(Modifier.fillMaxSize().testTag("screen-home")) {
        Standee(focused, shelves.firstOrNull()?.items?.firstOrNull())
        if (error != null) RetryBar(error ?: "", ::load)
        ShelfColumn(shelves, catalog, onFocus, onOpen, onRoom)
    }
}

@Composable
private fun RoomBoard(
    title: String,
    roomId: String,
    catalog: CatalogRepository,
    onFocus: (TitleCard) -> Unit,
    onOpen: (TitleCard) -> Unit,
    onRoom: (RoomRef) -> Unit,
) {
    var shelves by remember { mutableStateOf<List<Shelf>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun load() {
        scope.launch {
            error = null
            catalog.roomCached(roomId)?.let { shelves = it }
            runCatching { catalog.room(roomId) }
                .onSuccess { shelves = it }
                .onFailure { if (shelves.isEmpty()) error = it.message }
        }
    }
    LaunchedEffect(roomId) { load() }
    Column(Modifier.fillMaxSize().testTag(if (title == "Movies") "screen-movies" else "screen-shows")) {
        Text(title, style = Type.Display)
        if (error != null) RetryBar(error ?: "", ::load)
        if (shelves.isEmpty() && error == null) PlaceholderRow()
        ShelfColumn(shelves, catalog, onFocus, onOpen, onRoom)
    }
}

@Composable
private fun CollectionsBoard(catalog: CatalogRepository, onRoom: (RoomRef) -> Unit) {
    var rooms by remember { mutableStateOf<List<RoomRef>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun load() {
        scope.launch {
            runCatching { catalog.refreshHome(); catalog.rooms() }
                .onSuccess { rooms = it }
                .onFailure { error = it.message }
        }
    }
    LaunchedEffect(Unit) { load() }
    Column(Modifier.fillMaxSize().testTag("screen-collections")) {
        Text("Collections", style = Type.Display)
        if (error != null) RetryBar(error ?: "", ::load)
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            itemsIndexed(rooms, key = { _, room -> room.id }) { _, room ->
                FocusFrame(tag = "room-${room.id}", onClick = { onRoom(room) }) {
                    Column {
                        ArtImage(room.art, 480, 270, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                        Text(room.title, style = Type.Body.copy(color = Room.Ivory), modifier = Modifier.padding(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SportsBoard(
    catalog: CatalogRepository,
    onFocus: (TitleCard) -> Unit,
    onOpen: (TitleCard) -> Unit,
) {
    var shelves by remember { mutableStateOf<List<Shelf>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun load() {
        scope.launch {
            runCatching { catalog.sports() }
                .onSuccess { shelves = it }
                .onFailure { error = it.message }
        }
    }
    LaunchedEffect(Unit) { load() }
    Column(Modifier.fillMaxSize().testTag("screen-sports")) {
        Text("Sports and Live", style = Type.Display)
        Text("MLS and Formula 1 listings from Apple TV.", style = Type.Body)
        if (error != null) RetryBar(error ?: "", ::load)
        if (shelves.isEmpty() && error == null) PlaceholderRow()
        ShelfColumn(shelves, catalog, onFocus, onOpen) {}
    }
}

@Composable
private fun LibraryBoard(
    title: String,
    cards: List<TitleCard>,
    onFocus: (TitleCard) -> Unit,
    onOpen: (TitleCard) -> Unit,
) {
    Column(Modifier.fillMaxSize().testTag(if (title == "Up Next") "screen-upnext" else "screen-library")) {
        Text(title, style = Type.Display)
        if (cards.isEmpty()) {
            Text("Nothing saved yet. Open a title and add it from the detail page.", style = Type.Body)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(top = 16.dp)) {
            itemsIndexed(cards, key = { _, card -> card.id }) { _, card ->
                PosterTile(card, "lib-${card.id}", onClick = { onOpen(card) }, onFocused = onFocus)
            }
        }
    }
}

@Composable
private fun ProgressBoard(
    library: LibraryStore,
    onOpen: (com.agreewithscotty.applesmooth.data.ProgressItem) -> Unit,
) {
    val items = library.inProgress()
    Column(Modifier.fillMaxSize().testTag("screen-progress")) {
        Text("In Progress", style = Type.Display)
        if (items.isEmpty()) Text("Resume points appear after you play a trailer.", style = Type.Body)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 16.dp)) {
            itemsIndexed(items, key = { _, item -> item.id }) { _, item ->
                FocusFrame(tag = "progress-${item.id}", onClick = { onOpen(item) }) {
                    Column(Modifier.padding(12.dp).fillMaxWidth()) {
                        Text(item.title, style = Type.Title)
                        Text("${item.positionMs / 1000}s watched", style = Type.Meta)
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchBoard(
    catalog: CatalogRepository,
    onFocus: (TitleCard) -> Unit,
    onOpen: (TitleCard) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var shelves by remember { mutableStateOf<List<Shelf>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val keys = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z", " ", "⌫")

    fun runSearch() {
        if (query.isBlank()) return
        scope.launch {
            error = null
            runCatching { catalog.search(query.trim()) }
                .onSuccess { shelves = it }
                .onFailure { error = it.message }
        }
    }

    Column(Modifier.fillMaxSize().testTag("screen-search")) {
        Text("Search", style = Type.Display)
        Text(if (query.isBlank()) "Spell a title with the remote." else query, style = Type.Title)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 12.dp)) {
            itemsIndexed(keys) { _, key ->
                ActionChip(key, "key-$key") {
                    query = when (key) {
                        "⌫" -> query.dropLast(1)
                        else -> query + key
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionChip("Search", "search-go", ::runSearch)
            ActionChip("Severance", "search-severance") {
                query = "SEVERANCE"
                scope.launch {
                    runCatching { catalog.search("Severance") }
                        .onSuccess { shelves = it }
                        .onFailure { error = it.message }
                }
            }
            ActionChip("Ted Lasso", "search-ted") {
                query = "TED LASSO"
                scope.launch {
                    runCatching { catalog.search("Ted Lasso") }
                        .onSuccess { shelves = it }
                        .onFailure { error = it.message }
                }
            }
        }
        if (error != null) RetryBar(error ?: "", ::runSearch)
        ShelfColumn(shelves, catalog, onFocus, onOpen) {}
    }
}

@Composable
private fun SettingsBoard(session: SessionStore, onSignOut: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .testTag("screen-settings"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Settings", style = Type.Display)
        Text("Profile: ${session.profileName()}", style = Type.Body)
        Text("Storefront: United States", style = Type.Body)
        Text("Session stays on this TV until you sign out.", style = Type.Body)
        ActionChip("Sign out", "settings-signout", onSignOut)
    }
}

@Composable
private fun GenreWall(
    room: RoomRef,
    catalog: CatalogRepository,
    onOpen: (TitleCard) -> Unit,
    onFocus: (TitleCard) -> Unit,
) {
    var items by remember { mutableStateOf<List<TitleCard>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun load() {
        scope.launch {
            runCatching {
                catalog.room(room.id).flatMap { shelf -> catalog.allShelfItems(shelf).items }
                    .distinctBy { it.id }
            }.onSuccess { items = it }.onFailure { error = it.message }
        }
    }
    LaunchedEffect(room.id) { load() }
    Column(
        Modifier
            .fillMaxSize()
            .background(Room.Black)
            .padding(Room.Overscan)
            .testTag("screen-genre"),
    ) {
        Text(room.title, style = Type.Display)
        Text("${items.size} titles", style = Type.Meta)
        if (error != null) RetryBar(error ?: "", ::load)
        if (items.isEmpty() && error == null) PlaceholderRow()
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(top = 12.dp),
        ) {
            itemsIndexed(items, key = { _, card -> card.id }) { index, card ->
                PosterTile(card, "genre-${card.id}", onClick = { onOpen(card) }, onFocused = onFocus)
                if (Paging.nearEnd(index, items.size)) {
                    // Full room pagination already ran in load(); this keeps the wall complete.
                }
            }
        }
    }
}

@Composable
private fun SeriesScreen(
    id: String,
    catalog: CatalogRepository,
    library: LibraryStore,
    onPlay: (PlaybackRequest) -> Unit,
) {
    var detail by remember { mutableStateOf<ShowDetail?>(null) }
    var episodes by remember { mutableStateOf<List<Episode>>(emptyList()) }
    var season by remember { mutableStateOf<Int?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun load() {
        scope.launch {
            runCatching { catalog.show(id) }.onSuccess {
                detail = it
                season = it.seasons.firstOrNull()?.seasonNumber
            }.onFailure { error = it.message }
            runCatching { catalog.episodes(id) }.onSuccess { episodes = it }
        }
    }
    LaunchedEffect(id) { load() }
    val show = detail
    Row(
        Modifier
            .fillMaxSize()
            .background(Room.Black)
            .padding(Room.Overscan)
            .testTag("screen-series"),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        ArtImage(show?.card?.poster, 360, 540, Modifier.width(220.dp).aspectRatio(2f / 3f))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(show?.card?.title ?: "Series", style = Type.Display)
            Text(show?.card?.metadataLine.orEmpty(), style = Type.Meta)
            Text(show?.synopsis.orEmpty(), style = Type.Body, maxLines = 4)
            if (error != null) RetryBar(error ?: "", ::load)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionChip("Play trailer", "series-trailer") {
                    onPlay(
                        PlaybackRequest(
                            id = id,
                            title = (show?.card?.title ?: "Trailer") + " trailer",
                            streamUrl = show?.trailerUrl,
                            licenseUrl = null,
                            resumeMs = library.progressFor(id)?.positionMs ?: 0L,
                            entitlementNote = "Feature playback needs Apple’s official app. This trailer is the public preview.",
                        ),
                    )
                }
                ActionChip(if (library.isInUpNext(id)) "Remove Up Next" else "Add Up Next", "series-upnext") {
                    show?.card?.let { library.toggleUpNext(it) }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(show?.seasons.orEmpty()) { _, item ->
                    ActionChip(item.title, "season-${item.seasonNumber}") { season = item.seasonNumber }
                }
            }
            val visible = episodes.filter { season == null || it.seasonNumber == season }
            Text("${visible.size} episodes", style = Type.Meta)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(visible, key = { _, ep -> ep.id }) { _, episode ->
                    FocusFrame(tag = "episode-${episode.id}", onClick = {
                        onPlay(
                            PlaybackRequest(
                                id = episode.id,
                                title = episode.title,
                                streamUrl = show?.trailerUrl,
                                licenseUrl = null,
                                entitlementNote = "Episode playback needs Apple entitlement. The public series trailer plays here when available.",
                            ),
                        )
                    }) {
                        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ArtImage(episode.still, 240, 135, Modifier.width(160.dp).aspectRatio(16f / 9f))
                            Column {
                                Text("S${episode.seasonNumber} E${episode.episodeNumber}  ${episode.title}", style = Type.Body.copy(color = Room.Ivory))
                                Text(episode.durationLabel.orEmpty(), style = Type.Meta)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MovieScreen(
    id: String,
    catalog: CatalogRepository,
    library: LibraryStore,
    onPlay: (PlaybackRequest) -> Unit,
) {
    var detail by remember { mutableStateOf<MovieDetail?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun load() {
        scope.launch {
            runCatching { catalog.movie(id) }.onSuccess { detail = it }.onFailure { error = it.message }
        }
    }
    LaunchedEffect(id) { load() }
    val movie = detail
    Row(
        Modifier
            .fillMaxSize()
            .background(Room.Black)
            .padding(Room.Overscan)
            .testTag("screen-movie"),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        ArtImage(movie?.card?.poster, 360, 540, Modifier.width(220.dp).aspectRatio(2f / 3f))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(movie?.card?.title ?: "Movie", style = Type.Display)
            Text(listOfNotNull(movie?.card?.metadataLine, movie?.durationLabel).joinToString("  ·  "), style = Type.Meta)
            Text(movie?.synopsis.orEmpty(), style = Type.Body)
            if (error != null) RetryBar(error ?: "", ::load)
            ActionChip("Play trailer", "movie-trailer") {
                onPlay(
                    PlaybackRequest(
                        id = id,
                        title = (movie?.card?.title ?: "Trailer") + " trailer",
                        streamUrl = movie?.trailerUrl,
                        licenseUrl = null,
                        entitlementNote = "Feature playback needs Apple’s official app. This trailer is the public preview.",
                    ),
                )
            }
            ActionChip(if (library.isInUpNext(id)) "Remove Up Next" else "Add Up Next", "movie-upnext") {
                movie?.card?.let { library.toggleUpNext(it) }
            }
        }
    }
}

@Composable
private fun Standee(focused: TitleCard?, fallback: TitleCard?) {
    val card = focused ?: fallback
    Row(
        Modifier
            .fillMaxWidth()
            .height(132.dp)
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
            ArtImage(
                card?.keyArt ?: card?.poster,
                640,
                360,
                Modifier
                    .width(320.dp)
                    .aspectRatio(16f / 9f),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tonight’s program", style = Type.Meta)
            Text(card?.title ?: "Apple TV", style = Type.Display)
            Text(card?.metadataLine ?: "Originals, collections, and live sports listings", style = Type.Body)
        }
    }
}

@Composable
private fun ShelfColumn(
    shelves: List<Shelf>,
    catalog: CatalogRepository,
    onFocus: (TitleCard) -> Unit,
    onOpen: (TitleCard) -> Unit,
    onRoom: (RoomRef) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(shelves) }
    LaunchedEffect(shelves) { expanded = shelves }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        itemsIndexed(expanded, key = { _, shelf -> shelf.id.ifBlank { shelf.title } }) { _, shelf ->
            if (shelf.items.isEmpty()) return@itemsIndexed
            Column {
                if (shelf.title.isNotBlank()) Text(shelf.title, style = Type.Title)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(top = 8.dp, end = 24.dp),
                ) {
                    itemsIndexed(shelf.items, key = { _, card -> card.id }) { index, card ->
                        if (card.type == "Room") {
                            FocusFrame(tag = "shelf-room-${card.id}", onClick = { onRoom(RoomRef(card.id, card.title, card.keyArt)) }) {
                                Column(Modifier.width(220.dp)) {
                                    ArtImage(card.keyArt ?: card.poster, 440, 248, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                                    Text(card.title, style = Type.Body.copy(color = Room.Ivory), modifier = Modifier.padding(8.dp))
                                }
                            }
                        } else {
                            PosterTile(card, "tile-${card.id}", onClick = { onOpen(card) }, onFocused = onFocus)
                        }
                        if (Paging.nearEnd(index, shelf.items.size) && !shelf.nextToken.isNullOrBlank()) {
                            LaunchedEffect(shelf.id, shelf.nextToken) {
                                scope.launch {
                                    runCatching { catalog.shelfPage(shelf.id, shelf.nextToken) }.onSuccess { page ->
                                        expanded = expanded.map {
                                            if (it.id == shelf.id) {
                                                it.copy(
                                                    items = (it.items + page.items).distinctBy { card -> card.id },
                                                    nextToken = page.nextToken,
                                                )
                                            } else it
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceholderRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 16.dp)) {
        repeat(5) { PlaceholderPoster() }
    }
}
