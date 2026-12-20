package com.agreewithscotty.applesmooth.player

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Text
import com.agreewithscotty.applesmooth.data.LibraryStore
import com.agreewithscotty.applesmooth.data.PlaybackRequest
import com.agreewithscotty.applesmooth.data.ProgressItem
import com.agreewithscotty.applesmooth.ui.ActionChip
import com.agreewithscotty.applesmooth.ui.Room
import com.agreewithscotty.applesmooth.ui.Type
import kotlinx.coroutines.delay

@Composable
fun PlayerScreen(
    request: PlaybackRequest,
    library: LibraryStore,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    if (request.streamUrl.isNullOrBlank()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Room.Black)
                .padding(Room.Overscan)
                .testTag("screen-player"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(request.title, style = Type.Display)
            Text(
                request.entitlementNote
                    ?: "This title needs an Apple TV subscription in Apple’s official app. A public trailer was not published for it.",
                style = Type.Body,
            )
            ActionChip("Back", "player-back", onBack)
        }
        return
    }

    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            val itemBuilder = MediaItem.Builder().setUri(request.streamUrl)
            if (!request.licenseUrl.isNullOrBlank()) {
                itemBuilder.setDrmConfiguration(
                    MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID)
                        .setLicenseUri(request.licenseUrl)
                        .build(),
                )
            }
            setMediaItem(itemBuilder.build())
            prepare()
            if (request.resumeMs > 0) seekTo(request.resumeMs)
            playWhenReady = true
        }
    }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var chrome by remember { mutableStateOf(true) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                position = player.currentPosition
                duration = player.duration.coerceAtLeast(0L)
            }
        }
        player.addListener(listener)
        onDispose {
            library.saveProgress(
                ProgressItem(
                    id = request.id,
                    title = request.title,
                    type = "Preview",
                    positionMs = player.currentPosition,
                    durationMs = player.duration.coerceAtLeast(0L),
                    posterTemplate = null,
                ),
            )
            player.release()
        }
    }

    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition
            duration = player.duration.coerceAtLeast(0L)
            delay(500)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Room.Black)
            .testTag("screen-player"),
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    this.player = player
                    setOnKeyListener { _, keyCode, event ->
                        if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                        when (keyCode) {
                            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                                player.playWhenReady = !player.playWhenReady
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                player.play(); true
                            }
                            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                player.pause(); true
                            }
                            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                player.seekTo((player.currentPosition + 10_000).coerceAtMost(player.duration.coerceAtLeast(0))); true
                            }
                            KeyEvent.KEYCODE_MEDIA_REWIND, KeyEvent.KEYCODE_DPAD_LEFT -> {
                                player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0)); true
                            }
                            KeyEvent.KEYCODE_BACK -> {
                                onBack(); true
                            }
                            else -> false
                        }
                    }
                    isFocusable = true
                    requestFocus()
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (chrome) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Room.Black.copy(alpha = 0.72f))
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(request.title, style = Type.Title)
                Text("${formatMs(position)}  /  ${formatMs(duration)}", style = Type.Meta)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ActionChip(if (player.isPlaying) "Pause" else "Play", "player-play") {
                        player.playWhenReady = !player.playWhenReady
                    }
                    ActionChip("Audio", "player-audio") { cycleTracks(player, C.TRACK_TYPE_AUDIO) }
                    ActionChip("Subtitles", "player-subs") { cycleTracks(player, C.TRACK_TYPE_TEXT) }
                    ActionChip("Back", "player-back", onBack)
                }
            }
        }
    }
}

private fun cycleTracks(player: ExoPlayer, type: Int) {
    val groups = player.currentTracks.groups.filter { it.type == type && it.length > 0 }
    if (groups.isEmpty()) return
    val group = groups.first()
    val current = (0 until group.length).firstOrNull { group.isTrackSelected(it) } ?: -1
    val next = (current + 1) % group.length
    player.trackSelectionParameters = player.trackSelectionParameters
        .buildUpon()
        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, next))
        .build()
}

private fun formatMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val total = ms / 1000
    val m = total / 60
    val s = total % 60
    return "%d:%02d".format(m, s)
}
