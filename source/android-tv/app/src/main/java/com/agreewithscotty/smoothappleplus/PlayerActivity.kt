package com.agreewithscotty.smoothappleplus

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.drm.DefaultDrmSessionManagerProvider
import androidx.media3.exoplayer.drm.KeyRequestInfo
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.ui.PlayerView
import java.io.IOException
import okhttp3.OkHttpClient

/** A protected item requires a one-use, in-process grant. A preview is a separate route. */
@OptIn(UnstableApi::class)
class PlayerActivity : ComponentActivity() {
    private var grant: Grant? = null
    internal var keysLoaded = false
    internal var firstFrame = false
    internal var playbackError: String? = null
    internal val elapsedMs get() = player?.currentPosition ?: 0L
    private val timeout = Runnable { if (!isFinishing) finish() }
    private lateinit var root: FrameLayout
    private lateinit var video: PlayerView
    private var player: ExoPlayer? = null
    private var session: MediaSession? = null
    private var position = 0L
    private var autoPlay = true
    private var failed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val key = intent.getStringExtra("grant")
        if (key != null) {
            grant = PlayerQueue.take(key)
            if (grant == null || intent.hasExtra("video")) { finish(); return }
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else if (!Catalog.isPreview(intent.getStringExtra("video").orEmpty())) {
            finish()
            return
        }
        position = savedInstanceState?.getLong("position") ?: 0L
        autoPlay = savedInstanceState?.getBoolean("playing") ?: true
        root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        setContentView(root)
        video = PlayerView(this).apply {
            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
            setShowSubtitleButton(true)
            setShowNextButton(false)
            setShowPreviousButton(false)
            controllerShowTimeoutMs = 3500
            isFocusable = true
        }
        onBackPressedDispatcher.addCallback(this) {
            if (!failed && video.isControllerFullyVisible && player?.isPlaying == true) {
                video.hideController()
            } else finish()
        }
    }

    override fun onStart() {
        super.onStart()
        if (!isFinishing) startPlayback()
    }

    private fun startPlayback() {
        val authorized = grant
        val mode = if (authorized == null) "preview" else "protected"
        if (authorized != null) {
            val remaining = authorized.expiry * 1000 - System.currentTimeMillis()
            if (remaining <= 0) { finish(); return }
            root.removeCallbacks(timeout)
            root.postDelayed(timeout, remaining)
        }
        firstFrame = false
        keysLoaded = false
        playbackError = null
        failed = false
        root.removeAllViews()
        root.addView(video, MATCH_PARENT, MATCH_PARENT)
        // Suppress library messages that can contain full media URLs.
        androidx.media3.common.util.Log.setLogLevel(androidx.media3.common.util.Log.LOG_LEVEL_OFF)
        val sources = if (authorized == null) DefaultMediaSourceFactory(ResolvingDataSource.Factory(
            DefaultHttpDataSource.Factory().setConnectTimeoutMs(8000).setReadTimeoutMs(12000)
                .setAllowCrossProtocolRedirects(false)
        ) { spec ->
            if (!Catalog.isMedia(spec.uri.toString())) throw IOException("Unexpected preview origin")
            spec
        }) else {
            // Widevine provisioning uses the platform's own HTTPS destination. It is
            // independent of the CDN. The license itself is pinned to the grant URI below.
            val drmNetwork = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
                .addInterceptor { chain ->
                    val request = chain.request()
                    if (!request.url.isHttps || System.currentTimeMillis()/1000 >= authorized.expiry)
                        throw IOException("Invalid DRM request")
                    val response = chain.proceed(request)
                    Log.i("SmoothApple", "DRM HTTP status=${response.code}")
                    if (response.isRedirect) {
                        response.close()
                        throw IOException("DRM redirects unsupported")
                    }
                    response
                }.build()
            val network = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
                .addInterceptor { chain ->
                    val req = chain.request()
                    if (!authorized.allows(req.url.toString()) || System.currentTimeMillis()/1000 >= authorized.expiry)
                        throw IOException("Stream authorization invalid")
                    chain.proceed(req)
                }.build()
            val http = OkHttpDataSource.Factory(network)
            val drm = DefaultDrmSessionManagerProvider().apply {
                setDrmHttpDataSourceFactory(OkHttpDataSource.Factory(drmNetwork))
            }
            DefaultMediaSourceFactory(http).setDrmSessionManagerProvider(drm)
        }
        val engine = ExoPlayer.Builder(this)
            .setMediaSourceFactory(sources)
            .setAudioAttributes(AudioAttributes.DEFAULT, true)
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(10000)
            .setSeekForwardIncrementMs(10000)
            .build()
        player = engine
        engine.trackSelectionParameters = engine.trackSelectionParameters.buildUpon()
            .setMaxVideoSize(1920, 1080)
            .setPreferredVideoMimeType(MimeTypes.VIDEO_H264)
            .setPreferredAudioMimeType(MimeTypes.AUDIO_AAC)
            .build()
        if (authorized == null) session = MediaSession.Builder(this, engine).build()
        else engine.addAnalyticsListener(object : AnalyticsListener {
            override fun onDrmKeysLoaded(eventTime: AnalyticsListener.EventTime, keyRequestInfo: KeyRequestInfo) {
                if (player == engine) {
                    keysLoaded = true
                    Log.i("SmoothApple", "protected license loaded")
                }
            }
        })
        video.player = engine
        video.requestFocus()
        engine.addListener(object : Player.Listener {
            override fun onRenderedFirstFrame() {
                if (player == engine) firstFrame = true
                Log.i("SmoothApple", "$mode firstFrame")
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                video.keepScreenOn = isPlaying
                Log.i("SmoothApple", "$mode playing=$isPlaying positionMs=${engine.currentPosition}")
            }
            override fun onPlayerError(error: PlaybackException) {
                playbackError = error.errorCodeName
                val reasons = generateSequence<Throwable>(error) { it.cause }.take(6).joinToString("/") { it.javaClass.simpleName }
                Log.w("SmoothApple", "$mode failed ${error.errorCodeName} cause=$reasons")
                root.post { if (engine == player) showFailure(error.errorCodeName) }
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    Log.i("SmoothApple", "$mode ended positionMs=${engine.currentPosition}")
                    finish()
                }
            }
        })
        val media = MediaItem.Builder().apply {
            if (authorized == null) {
                setUri(intent.getStringExtra("video")!!)
                setMimeType(MimeTypes.APPLICATION_M3U8)
            } else {
                setMediaId(authorized.asset)
                setUri(authorized.manifest)
                setMimeType(if (authorized.format == "dash") MimeTypes.APPLICATION_MPD else MimeTypes.APPLICATION_M3U8)
                setDrmConfiguration(MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID)
                    .setLicenseUri(authorized.license).setForceDefaultLicenseUri(true).build())
            }
        }
            .setMediaMetadata(MediaMetadata.Builder().setTitle(intent.getStringExtra("name")).build())
            .build()
        engine.setMediaItem(media, position)
        engine.playWhenReady = autoPlay
        engine.prepare()
    }

    private fun showFailure(reason: String) {
        failed = true
        releasePlayer()
        root.removeAllViews()
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(TextView(context).apply {
                text = getString(if (grant == null) R.string.preview_problem else R.string.stream_problem, reason)
                textSize = 17f
                gravity = Gravity.CENTER
                setPadding(20, 20, 20, 36)
            })
        }
        val retry = Button(this).apply {
            setText(if (grant == null) R.string.retry else R.string.stream_retry)
            setOnClickListener { autoPlay = true; startPlayback() }
        }
        actions.addView(retry)
        actions.addView(Button(this).apply {
            setText(R.string.close)
            setOnClickListener { finish() }
        })
        root.addView(actions, MATCH_PARENT, MATCH_PARENT)
        retry.requestFocus()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong("position", player?.currentPosition ?: position)
        outState.putBoolean("playing", player?.playWhenReady ?: autoPlay)
        super.onSaveInstanceState(outState)
    }

    private fun releasePlayer() {
        val engine = player ?: return
        position = engine.currentPosition
        autoPlay = engine.playWhenReady
        video.keepScreenOn = false
        video.player = null
        session?.release()
        session = null
        player = null
        engine.release()
    }

    override fun onStop() {
        if (::root.isInitialized) root.removeCallbacks(timeout)
        releasePlayer()
        if (grant != null) finish()
        super.onStop()
    }
}
