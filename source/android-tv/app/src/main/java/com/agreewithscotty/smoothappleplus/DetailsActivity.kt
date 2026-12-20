package com.agreewithscotty.smoothappleplus

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme

class DetailsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val item = Catalog.read(intent.getStringExtra("item").orEmpty()).singleOrNull()
        if (item == null) { finish(); return }
        val library = Library(applicationContext)
        setContent { MaterialTheme { DetailPage(item, library) } }
    }

    private fun play(item: Title, url: String) {
        startActivity(Intent(this, PlayerActivity::class.java)
            .putExtra("video", url).putExtra("name", item.title + " · Preview"))
    }

    @Composable
    private fun DetailPage(start: Title, library: Library) {
        var saved by remember { mutableStateOf(library.saved()) }
        var auto by rememberSaveable { mutableStateOf(intent.getBooleanExtra("preview", false)) }
        var result by remember { mutableStateOf<Details?>(null) }
        var loading by remember { mutableStateOf(true) }
        var retry by remember { mutableIntStateOf(0) }
        var highlight by remember { mutableStateOf<Episode?>(null) }
        val first = remember { FocusRequester() }
        val title = result?.item ?: start
        val episodes = result?.episodes.orEmpty()
        val preview = result?.preview
        val inList = saved.any { it.id == title.id }
        LaunchedEffect(Unit) { first.requestFocus() }
        LaunchedEffect(retry) {
            loading = true
            val info = library.details(start)
            result = info
            loading = false
            if (auto && info?.preview != null) play(info.item, info.preview)
            auto = false
        }
        Box(Modifier.fillMaxSize()) {
            Backdrop(title)
            Row(Modifier.fillMaxWidth().padding(horizontal = 42.dp, vertical = 21.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Action("Back", glyph = Glyph.BACK, nav = true) { finish() }
                Spacer(Modifier.weight(1f))
                Brand()
            }
            Column(Modifier.fillMaxWidth().fillMaxHeight(.606f).padding(horizontal = 42.dp),
                verticalArrangement = Arrangement.Bottom) {
                Summary(title)
                    if (title.cast.isNotBlank()) {
                        Spacer(Modifier.height(5.dp))
                        Label("Starring   " + title.cast, 14, color = Soft, modifier = Modifier.widthIn(max = 515.dp))
                    }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Action("Watch", Modifier.focusRequester(first), Glyph.PLAY) {
                        AppleSiteActivity.open(this@DetailsActivity, title.url)
                    }
                    if (preview != null) {
                        Action("Play preview") { play(title, preview) }
                    }
                    Action(if (inList) "Saved" else "Watchlist", glyph = if (inList) Glyph.CHECK else Glyph.ADD) {
                        saved = toggle(saved, title)
                        library.save(saved)
                    }
                    if (result == null && !loading) Action("Retry") { retry++ }
                }
            }
            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().fillMaxHeight(.34f)
                .background(Ink.copy(alpha = .65f)).padding(top = 15.dp)) {
                val status = when {
                    loading -> "Checking preview and viewing options…"
                    result == null -> "Couldn’t load this title. Check your connection and select Retry."
                    episodes.isNotEmpty() -> listOf(result?.season.orEmpty(), "Selected episodes").filter { it.isNotBlank() }.joinToString("   ·   ")
                    preview == null -> "No public preview available."
                    else -> "How to watch"
                }
                Label(status, 18, weight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 42.dp))
                Spacer(Modifier.height(12.dp))
                if (episodes.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 42.dp)) {
                        items(episodes, key = { it.url }) { episode ->
                            val number = episode.label.removePrefix("EPISODE ").trim()
                            Action(listOf(number, episode.name).filter { it.isNotBlank() }.joinToString(". "),
                                Modifier.widthIn(max = 290.dp).onFocusChanged {
                                    if (it.isFocused) highlight = episode
                                    else if (highlight == episode) highlight = null
                                }) { AppleSiteActivity.open(this@DetailsActivity, episode.url) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                val explanation = if (episodes.isNotEmpty()) "Choose an episode to open it on tv.apple.com inside Smooth."
                    else "Choose Watch to open this title on tv.apple.com inside Smooth."
                Label(highlight?.summary?.ifBlank { explanation } ?: explanation, 15, color = Soft, lines = 3,
                    modifier = Modifier.padding(horizontal = 42.dp).widthIn(max = 770.dp))
            }
        }
    }
}
