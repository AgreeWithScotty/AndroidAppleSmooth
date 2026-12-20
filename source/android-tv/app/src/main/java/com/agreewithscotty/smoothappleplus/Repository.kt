package com.agreewithscotty.smoothappleplus

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.SystemClock
import android.util.Log
import android.util.LruCache
import androidx.core.content.edit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

private const val TAG = "SmoothApple"
private val downloads = Dispatchers.IO.limitedParallelism(5)

private fun fetch(route: String, maxBytes: Int, redirects: Int = 0): ByteArray {
    val source = URL(route).openConnection() as HttpsURLConnection
    source.connectTimeout = 7000
    source.readTimeout = 10000
    source.instanceFollowRedirects = false
    source.useCaches = false
    try {
        val status = source.responseCode
        if (status in setOf(301, 302, 303, 307, 308) && redirects < 3) {
            val location = source.getHeaderField("Location") ?: throw IOException("HTTP $status")
            val next = URL(source.url, location)
            if (next.protocol != "https" || next.host != source.url.host || next.port != -1 ||
                next.userInfo != null || next.ref != null) throw IOException("Unsupported redirect")
            source.disconnect()
            Log.i(TAG, "redirect status=$status hop=${redirects + 1}")
            return fetch(next.toString(), maxBytes, redirects + 1)
        }
        if (status != 200) throw IOException("HTTP $status")
        if (source.contentLength > maxBytes) throw IOException("Oversize response")
        return source.inputStream.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16384)
            while (true) {
                val size = stream.read(buffer)
                if (size < 0) break
                if (out.size() + size > maxBytes) throw IOException("Oversize response")
                out.write(buffer, 0, size)
            }
            out.toByteArray()
        }
    } finally {
        source.disconnect()
    }
}

private suspend fun <T> request(stage: String, block: () -> T): T? = withContext(downloads) {
    val start = SystemClock.elapsedRealtime()
    try {
        block().also { if (stage != "image") Log.i(TAG, "$stage ok elapsedMs=${SystemClock.elapsedRealtime() - start}") }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        val status = error.message?.takeIf { it.matches(Regex("HTTP [0-9]{3}")) }.orEmpty()
        Log.w(TAG, "$stage failed $status error=${error.javaClass.simpleName} elapsedMs=${SystemClock.elapsedRealtime() - start}")
        null
    }
}

class Library(context: Context) {
    private val prefs = context.getSharedPreferences("library", Context.MODE_PRIVATE)
    val starters = context.assets.open("collection.json").bufferedReader().use { Catalog.read(it.readText()) }
    fun recent() = Catalog.read(prefs.getString("recent", "[]")!!)
    fun saved() = Catalog.read(prefs.getString("saved", "[]")!!)
    fun save(items: List<Title>) = prefs.edit { putString("saved", Catalog.encode(items)) }
    fun clear() = prefs.edit { clear() }
    fun cache(items: List<Title>) = prefs.edit { putString("recent", Catalog.encode(items)) }

    suspend fun refresh() = request("discover") {
        val items = Catalog.discover(fetch(HOME, 4_000_000).toString(Charsets.UTF_8))
        check(items.isNotEmpty())
        items
    }

    suspend fun details(item: Title) = request("title") {
        require(Catalog.isTitle(item.url))
        Catalog.details(item, fetch(item.url, 4_000_000).toString(Charsets.UTF_8))
    }
}

object Art {
    private val cache = object : LruCache<String, Bitmap>(20 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    suspend fun load(url: String, small: Boolean): Bitmap? {
        if (!Catalog.isArt(url)) return null
        val key = "$small/$url"
        cache.get(key)?.let { return it }
        return request("image") {
            val bytes = fetch(url, 3_000_000)
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            require(opts.outWidth in 1..4096 && opts.outHeight in 1..4096)
            opts.inJustDecodeBounds = false
            opts.inSampleSize = 1
            val target = if (small) 480 else 1280
            while (opts.outWidth / opts.inSampleSize > target * 1.5) opts.inSampleSize *= 2
            requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)).also { cache.put(key, it) }
        }
    }
}
