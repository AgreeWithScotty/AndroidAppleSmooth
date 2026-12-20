package com.agreewithscotty.smoothappleplus

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val library by lazy { Library(applicationContext) }
    private var saved by mutableStateOf(emptyList<Title>())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Browse() } }
    }

    override fun onResume() {
        super.onResume()
        saved = library.saved()
    }

    private fun showDetails(title: Title, preview: Boolean = false) {
        startActivity(Intent(this, DetailsActivity::class.java)
            .putExtra("item", Catalog.encode(listOf(title))).putExtra("preview", preview))
    }

    @Composable
    private fun Browse() {
        var section by rememberSaveable { mutableStateOf(Section.HOME) }
        var query by rememberSaveable { mutableStateOf("") }
        var selectedId by rememberSaveable { mutableStateOf("") }
        var feed by remember { mutableStateOf(library.recent()) }
        var syncing by remember { mutableStateOf(true) }
        var stale by remember { mutableStateOf(false) }
        var cleared by remember { mutableStateOf(false) }
        var attempt by remember { mutableIntStateOf(0) }
        var info by remember { mutableStateOf(false) }
        val firstAction = remember { FocusRequester() }
        val menu = remember { Section.entries.associateWith { FocusRequester() } }
        val field = remember { FocusRequester() }
        val currentTile = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current

        LaunchedEffect(attempt) {
            if (attempt < 0) return@LaunchedEffect
            cleared = false
            syncing = true
            val fresh = library.refresh()
            if (fresh != null) {
                library.cache(fresh)
                feed = fresh
            }
            stale = fresh == null
            syncing = false
        }

        val all = remember(feed, saved) { (library.starters + feed + saved).distinctBy { it.id } }
        val visible = remember(section, query, all, saved) { selection(section, all, saved, query) }
        val current = visible.firstOrNull { it.id == selectedId } ?: visible.firstOrNull()
        val live by produceState<Details?>(null, current?.id) {
            value = null
            if (current != null && current.hero.isBlank()) {
                delay(250)
                value = library.details(current)
            }
        }
        val item = live?.takeIf { it.item.id == current?.id }?.item ?: current
        val watching = saved.any { it.id == item?.id }
        val search = section == Section.SEARCH
        val row = rememberLazyListState()
        var switch by remember { mutableIntStateOf(0) }
        fun change(to: Section) {
            keyboard?.hide()
            section = to
            selectedId = ""
            query = ""
            switch++
        }

        LaunchedEffect(switch) {
            if (switch > 0) row.scrollToItem(0)
            when {
                search -> field.requestFocus()
                current != null -> firstAction.requestFocus()
                else -> menu.getValue(section).requestFocus()
            }
        }
        LaunchedEffect(query) { if (search) row.scrollToItem(0) }
        LaunchedEffect(visible.isEmpty()) {
            if (visible.isEmpty() && !search) menu.getValue(section).requestFocus()
        }
        BackHandler(section != Section.HOME) { change(Section.HOME) }

        Box(Modifier.fillMaxSize()) {
            Backdrop(item)
            Row(Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 21.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Brand()
                Spacer(Modifier.weight(1f))
                Section.entries.forEach { tab ->
                    Action(tab.label, Modifier.focusRequester(menu.getValue(tab)).focusProperties {
                        down = when {
                            search -> field
                            current != null -> firstAction
                            else -> FocusRequester.Cancel
                        }
                    }, glyph = if (tab == Section.SEARCH) Glyph.SEARCH else null,
                        nav = true, active = section == tab) { change(tab) }
                }
                Action("Settings", nav = true) { info = true }
            }
            if (search) {
                SearchBox(query, Modifier.padding(start = 42.dp, top = 76.dp).focusRequester(field)
                    .focusProperties {
                        up = menu.getValue(Section.SEARCH)
                        if (item != null) down = firstAction
                    }.onPreviewKeyEvent {
                        if (it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_DOWN && item != null) {
                            if (it.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                                keyboard?.hide()
                                firstAction.requestFocus()
                            }
                            true
                        } else false
                    },
                    { query = it.take(70); selectedId = "" },
                    { keyboard?.hide(); if (item != null) firstAction.requestFocus() })
            }
            if (item != null) {
                Column(Modifier.fillMaxWidth().fillMaxHeight(.612f).padding(start = 42.dp, end = 42.dp),
                    verticalArrangement = Arrangement.Bottom) {
                    Summary(item)
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val controls = Modifier.focusProperties {
                            up = if (search) field else menu.getValue(section)
                            down = if (row.layoutInfo.visibleItemsInfo.any { it.key == item.id }) currentTile else FocusRequester.Default
                        }
                        Action("Watch", controls.focusRequester(firstAction), Glyph.PLAY) {
                            AppleSiteActivity.open(this@MainActivity, item.url)
                        }
                        Action("Sign in", controls) { AppleSiteActivity.open(this@MainActivity) }
                        Action("Details", controls) { showDetails(item) }
                        Action("Preview", controls) { showDetails(item, true) }
                        Action(if (watching) "Saved" else "Watchlist", controls,
                            if (watching) Glyph.CHECK else Glyph.ADD) {
                            saved = toggle(saved, item)
                            library.save(saved)
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().align(Alignment.BottomStart).padding(bottom = 22.dp)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 42.dp), verticalAlignment = Alignment.CenterVertically) {
                        val heading = when (section) {
                            Section.HOME -> "Featured on Apple TV"
                            Section.SAVED -> "Saved on this TV"
                            Section.SEARCH -> if (query.isBlank()) "All titles" else "Search results"
                            else -> section.label
                        }
                        Label(heading, 19, weight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        if (stale) Label("Using saved catalog   ·   ", 13, color = Soft)
                        Label("${visible.indexOf(current) + 1}  /  ${visible.size}", 13, color = Soft)
                    }
                    LazyRow(state = row, contentPadding = PaddingValues(horizontal = 42.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(visible, key = { it.id }) { title ->
                            val selected = title.id == item.id
                            val target = if (selected) Modifier.focusRequester(currentTile) else Modifier
                            Tile(title, selected, target.focusProperties { up = firstAction },
                                { selectedId = title.id }, { showDetails(title) })
                        }
                    }
                }
            } else {
                Column(Modifier.align(Alignment.CenterStart).padding(start = 42.dp)) {
                    Label(if (search) "No matching titles" else "Your watchlist is empty", 32, weight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Label(if (search) "Try another title, cast member, genre or year." else "Choose Watchlist on a show or movie to save it here.", 16, color = Soft)
                    Spacer(Modifier.height(20.dp))
                    Action("Browse Home") { change(Section.HOME) }
                }
            }
        }
        if (info) Settings(
            when {
                syncing -> "Updating the US catalog…"
                cleared -> "Local data cleared. Refresh to load Apple’s public listings."
                stale -> "Update failed. Showing previously saved titles."
                else -> "${feed.size} public listings retrieved from Apple TV."
            },
            { info = false }, { attempt++ }, { info = false; AppleSiteActivity.open(this@MainActivity) },
            {
                library.clear()
                AppleSiteActivity.clear(this@MainActivity)
                attempt = -1
                syncing = false
                stale = false
                cleared = true
                saved = emptyList()
                feed = emptyList()
                info = false
                change(Section.HOME)
            }
        )
    }
}

@Composable
private fun SearchBox(query: String, modifier: Modifier, edit: (String) -> Unit, submit: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    BasicTextField(value = query, onValueChange = edit, singleLine = true,
        modifier = modifier.width(355.dp).onFocusChanged { focused = it.isFocused }
            .background(Panel, RoundedCornerShape(18.dp)).border(2.dp, if (focused) Mint else Soft, RoundedCornerShape(18.dp))
            .padding(horizontal = 15.dp, vertical = 8.dp),
        textStyle = TextStyle(color = Color.White, fontSize = 16.sp), cursorBrush = SolidColor(Mint),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { submit() }),
        decorationBox = { input ->
            Box {
                if (query.isEmpty()) Label("Search by title, cast, genre or year", 14, color = Soft)
                input()
            }
        }
    )
}
