package com.agreewithscotty.smoothappleplus

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.*
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.addCallback

class AppleSiteActivity : ComponentActivity() {
    companion object {
        fun open(context: Context, url: String? = null) {
            if (WebView.getCurrentWebViewPackage() == null) {
                Toast.makeText(context, R.string.no_webview, Toast.LENGTH_LONG).show()
                return
            }
            context.startActivity(Intent(context, AppleSiteActivity::class.java).putExtra("page", url))
        }

        fun clear(context: Context) {
            PlayerQueue.clear()
            if (WebView.getCurrentWebViewPackage() == null) return
            WebView(context).apply { clearCache(true); destroy() }
            WebStorage.getInstance().deleteAllData()
            CookieManager.getInstance().apply { removeAllCookies { flush() } }
        }
    }

    private lateinit var page: WebView
    private lateinit var root: FrameLayout
    private var video: View? = null
    private var hideVideo: WebChromeClient.CustomViewCallback? = null

    @SuppressLint("SetJavaScriptEnabled") // Apple's web app requires scripts. There is no native JS bridge.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        WebView.setWebContentsDebuggingEnabled(false)
        val destination = AppleSite.start(intent.getStringExtra("page"))
        root = RemoteSurface(this, destination == AppleSite.HOME)
        page = WebView(this).apply {
            setBackgroundColor(Color.BLACK)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                // The web player starts playback asynchronously after selecting a title.
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                useWideViewPort = true
                loadWithOverviewMode = true
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                    if (request.isForMainFrame) !AppleSite.allows(request.url.toString())
                    else request.url.scheme !in setOf("https", "about", "blob", "data")

                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                    if (request.isForMainFrame) {
                        Toast.makeText(this@AppleSiteActivity, R.string.site_failed, Toast.LENGTH_LONG).show()
                        finish()
                    }
                }

                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                    root.removeView(view)
                    view.destroy()
                    Toast.makeText(this@AppleSiteActivity, R.string.site_failed, Toast.LENGTH_LONG).show()
                    finish()
                    return true
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(consoleMessage: ConsoleMessage) = true

                override fun onPermissionRequest(request: PermissionRequest) {
                    val protectedMedia = PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                    if (protectedMedia in request.resources && AppleSite.allows(request.origin.toString(), media = true)
                        && AppleSite.allows(url.orEmpty(), media = true)) {
                        request.grant(arrayOf(protectedMedia))
                    } else request.deny()
                }

                override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                    if (video != null) return callback.onCustomViewHidden()
                    video = view
                    hideVideo = callback
                    root.addView(view)
                    view.keepScreenOn = true
                    view.requestFocus()
                }
                override fun onHideCustomView() = leaveVideo()
            }
        }
        root.addView(page)
        setContentView(root)
        onBackPressedDispatcher.addCallback(this) {
            when {
                video != null -> leaveVideo()
                page.canGoBack() -> page.goBack()
                else -> finish()
            }
        }
        page.requestFocus()
        page.loadUrl(destination)
    }

    private fun leaveVideo() {
        video?.let(root::removeView)
        video = null
        val callback = hideVideo
        hideVideo = null
        callback?.onCustomViewHidden()
        if (page.parent != null) page.requestFocus()
    }

    override fun onPause() {
        if (page.parent != null) page.onPause()
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (page.parent != null) page.onResume()
    }

    override fun onDestroy() {
        leaveVideo()
        if (page.parent != null) {
            root.removeView(page)
            page.destroy()
        }
        super.onDestroy()
    }
}
