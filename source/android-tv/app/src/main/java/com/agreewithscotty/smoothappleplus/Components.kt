package com.agreewithscotty.smoothappleplus

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

val Ink = Color(0xff090c10)
val Mint = Color(0xff79ecd7)
val Soft = Color(0xffc1c9d0)
val Panel = Color(0xff1b232b)

@Composable
fun Label(
    value: String, size: Int, modifier: Modifier = Modifier, color: Color = Color.White,
    weight: FontWeight = FontWeight.Normal, lines: Int = 1, tracking: Float = 0f
) {
    Text(value, modifier = modifier, color = color, fontSize = size.sp, fontWeight = weight,
        letterSpacing = tracking.sp, lineHeight = (size * 1.28).sp, maxLines = lines, overflow = TextOverflow.Ellipsis)
}

enum class Glyph { PLAY, ADD, CHECK, SEARCH, BACK }

@Composable
private fun Icon(glyph: Glyph, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(16.dp)) {
        val u = size.width / 16f
        fun line(x: Int, y: Int, x2: Int, y2: Int) = drawLine(tint, Offset(x*u, y*u),
            Offset(x2*u, y2*u), 1.7f*u, StrokeCap.Round)
        when (glyph) {
            Glyph.PLAY -> drawPath(Path().apply {
                moveTo(3*u, 1.5f*u); lineTo(14*u, 8*u); lineTo(3*u, 14.5f*u); close()
            }, tint)
            Glyph.ADD -> { line(2,8,14,8); line(8,2,8,14) }
            Glyph.CHECK -> { line(2,8,6,12); line(6,12,14,4) }
            Glyph.SEARCH -> {
                drawCircle(tint, 5*u, Offset(6.5f*u,6.5f*u), style = Stroke(1.6f*u))
                line(10,10,14,14)
            }
            Glyph.BACK -> { line(2,8,14,8); line(2,8,8,2); line(2,8,8,14) }
        }
    }
}

@Composable
fun Brand() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Glyph.PLAY, Mint, Modifier.size(23.dp))
        Spacer(Modifier.width(5.dp))
        Label("Smooth", 19, weight = FontWeight.ExtraBold, tracking = -0.6f)
        Label(" Apple Plus", 19, color = Mint, weight = FontWeight.Medium, tracking = -0.6f)
    }
}

@Composable
fun Action(
    text: String, modifier: Modifier = Modifier, glyph: Glyph? = null,
    nav: Boolean = false, active: Boolean = false, onClick: () -> Unit
) {
    var focus by remember { mutableStateOf(false) }
    val bg = when {
        focus -> if (nav) Color.White else Mint
        active -> Color.White.copy(alpha = .19f)
        nav -> Color.Transparent
        else -> Color(0xe62b333a)
    }
    val fg = when {
        focus -> Ink
        active -> Mint
        nav -> Color(0xffe0e4e8)
        else -> Color.White
    }
    Row(modifier.height(if (nav) 35.dp else 40.dp).clip(RoundedCornerShape(24.dp))
        .background(bg).onFocusChanged { focus = it.isFocused }
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = if (nav) 14.dp else 19.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        glyph?.let { Icon(it, fg) }
        Label(text, if (nav) 14 else 15, color = fg, weight = FontWeight.SemiBold)
    }
}

@Composable
private fun Picture(url: String, small: Boolean, modifier: Modifier) {
    val image by produceState<android.graphics.Bitmap?>(null, url, small) {
        value = null
        value = Art.load(url, small)
    }
    image?.let { bitmap ->
        Image(bitmap.asImageBitmap(), null, modifier, contentScale = ContentScale.Crop)
    }
}

@Composable
fun Backdrop(item: Title?) {
    Box(Modifier.fillMaxSize().background(Ink)) {
        if (item != null) {
            Box(Modifier.align(Alignment.TopEnd).fillMaxWidth(.82f).fillMaxHeight(.83f)
                .background(Brush.radialGradient(listOf(Color(0xff265259), Ink)))) {
                key(item.id, item.hero) {
                    Picture(item.hero.ifBlank { item.image }, false, Modifier.fillMaxSize())
                }
            }
        }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
            0f to Ink, .18f to Ink, .45f to Ink.copy(alpha = .72f), .71f to Ink.copy(alpha = .10f), 1f to Color.Transparent
        )).background(Brush.verticalGradient(
            0f to Ink.copy(alpha = .95f), .12f to Ink.copy(alpha = .55f), .28f to Color.Transparent, .43f to Color.Transparent,
            .69f to Ink.copy(alpha = .82f), .82f to Ink
        )))
    }
}

@Composable
fun Summary(item: Title, modifier: Modifier = Modifier) {
    Column(modifier.widthIn(max = 510.dp)) {
        val line = listOf(item.kind, item.year, item.rating, item.runtime, item.genre).filter { it.isNotBlank() }.joinToString("   ·   ")
        Label(line, 14, color = Mint, weight = FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        val titleSize = when { item.title.length <= 18 -> 43; item.title.length <= 29 -> 33; else -> 25 }
        Label(item.title, titleSize, weight = FontWeight.Bold, tracking = -1.1f, lines = 2)
        Spacer(Modifier.height(6.dp))
        Label(item.description.ifBlank { "Open details to check the synopsis and preview availability." },
            16, color = Color(0xffe1e5ea), lines = 3, modifier = Modifier.widthIn(max = 445.dp))
    }
}

@Composable
fun Tile(item: Title, current: Boolean, modifier: Modifier, highlight: () -> Unit, open: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.045f else 1f, label = "card")
    val shape = RoundedCornerShape(10.dp)
    Column(modifier.width(181.dp).onFocusChanged {
        focused = it.isFocused
        if (it.isFocused) highlight()
    }.clickable(role = Role.Button, onClick = open)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f/9f).graphicsLayer { scaleX = scale; scaleY = scale }
            .border(if (focused) 3.dp else 1.dp, when {
                focused -> Mint; current -> Color.White; else -> Color.White.copy(alpha = .14f)
            }, shape).clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xff214145), Panel))), contentAlignment = Alignment.Center) {
            Label(item.title, 16, weight = FontWeight.Bold, lines = 2, modifier = Modifier.padding(12.dp).clearAndSetSemantics {})
            Picture(item.image, true, Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(8.dp))
        Label(item.title, 14, color = if (focused) Mint else Color.White, weight = FontWeight.SemiBold)
    }
}
