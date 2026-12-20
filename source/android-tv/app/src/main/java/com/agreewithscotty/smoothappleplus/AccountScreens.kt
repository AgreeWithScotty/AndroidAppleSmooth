package com.agreewithscotty.smoothappleplus

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
private fun Sheet(title: String, body: String, cancel: () -> Unit, buttons: @Composable (Modifier) -> Unit) {
    Dialog(onDismissRequest = cancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val first = remember { FocusRequester() }
        Column(Modifier.width(620.dp).background(Panel, RoundedCornerShape(20.dp)).padding(30.dp)) {
            Label(title, 25, weight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Label(body, 16, color = Soft, lines = 9)
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { buttons(Modifier.focusRequester(first)) }
        }
        LaunchedEffect(title) { first.requestFocus() }
    }
}

@Composable
fun Settings(status: String, dismiss: () -> Unit, refresh: () -> Unit, account: () -> Unit, clear: () -> Unit) {
    var confirming by remember { mutableStateOf(false) }
    if (confirming) {
        Sheet("Clear this TV’s data?", "Removes your watchlist, cached listings and Apple website data from Smooth on this TV.",
            { confirming = false }) { first ->
            Action("Keep data", first) { confirming = false }
            Action("Clear data", onClick = clear)
        }
    } else {
        Sheet("Smooth Apple Plus   ·   ${BuildConfig.VERSION_NAME}",
            "$status\n\nSign in at tv.apple.com inside Smooth. Apple controls which titles play here. The US watchlist stays on this TV. Previews play outside Apple’s parental controls.",
            dismiss) { first ->
            Action("Done", first, onClick = dismiss)
            Action("Refresh", onClick = refresh)
            Action("Apple TV", onClick = account)
            Action("Clear data", onClick = { confirming = true })
        }
    }
}
