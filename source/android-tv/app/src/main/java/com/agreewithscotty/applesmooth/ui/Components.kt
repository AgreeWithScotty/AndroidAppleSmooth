package com.agreewithscotty.applesmooth.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.agreewithscotty.applesmooth.data.Artwork
import com.agreewithscotty.applesmooth.data.ArtworkUrl
import com.agreewithscotty.applesmooth.data.TitleCard

@Composable
fun FocusFrame(
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
    content: @Composable (focused: Boolean) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .testTag(tag)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .border(
                width = if (focused) 3.dp else 1.dp,
                color = if (focused) Room.Focus else Color.Transparent,
                shape = RoundedCornerShape(10.dp),
            )
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .focusable(),
    ) {
        content(focused)
    }
}

@Composable
fun ArtImage(
    artwork: Artwork?,
    widthPx: Int,
    heightPx: Int,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val url = artwork?.let { ArtworkUrl.resolve(it.template, widthPx, heightPx) }
    Box(modifier = modifier.background(Room.Tile), contentAlignment = Alignment.Center) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
            )
        }
    }
}

@Composable
fun posterIsPortrait(card: TitleCard): Boolean {
    val art = card.poster ?: return false
    if (art.width > 0 && art.height > 0) return art.height >= art.width
    return true
}

@Composable
fun PosterTile(
    card: TitleCard,
    tag: String,
    width: Dp = 148.dp,
    onClick: () -> Unit,
    onFocused: (TitleCard) -> Unit,
) {
    if (!posterIsPortrait(card)) {
        WideTile(card, tag, onClick, onFocused)
        return
    }
    FocusFrame(
        modifier = Modifier.width(width),
        tag = tag,
        onClick = onClick,
        onFocused = { onFocused(card) },
    ) { focused ->
        Column {
            ArtImage(
                artwork = card.poster,
                widthPx = 296,
                heightPx = 444,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(186.dp),
                contentScale = ContentScale.Fit,
            )
            Column(Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                Text(
                    text = card.title,
                    style = Type.Body.copy(color = Room.Ivory),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (focused) {
                    Text(
                        text = card.metadataLine,
                        style = Type.Meta,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun WideTile(
    card: TitleCard,
    tag: String,
    onClick: () -> Unit,
    onFocused: (TitleCard) -> Unit,
) {
    FocusFrame(
        modifier = Modifier
            .width(280.dp)
            .semantics { contentDescription = card.title },
        tag = tag,
        onClick = onClick,
        onFocused = { onFocused(card) },
    ) { focused ->
        Column {
            ArtImage(
                artwork = card.keyArt ?: card.poster,
                widthPx = 560,
                heightPx = 315,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
                contentScale = ContentScale.Fit,
            )
            Column(Modifier.padding(8.dp)) {
                Text(card.title, style = Type.Body.copy(color = Room.Ivory), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (focused) Text(card.metadataLine, style = Type.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun PlaceholderPoster(width: Dp = 148.dp) {
    Box(
        modifier = Modifier
            .width(width)
            .height(222.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Room.Tile),
    )
}

@Composable
fun ActionChip(
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    FocusFrame(tag = tag, onClick = onClick) { focused ->
        Box(
            modifier = Modifier
                .background(if (focused) Room.Ivory else Room.Panel)
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Text(label, style = Type.Body.copy(color = if (focused) Room.Black else Room.Ivory))
        }
    }
}

@Composable
fun RetryBar(message: String, onRetry: () -> Unit) {
    Column(Modifier.padding(12.dp)) {
        Text(message, style = Type.Body)
        ActionChip(label = "Retry", tag = "retry", onClick = onRetry)
    }
}
