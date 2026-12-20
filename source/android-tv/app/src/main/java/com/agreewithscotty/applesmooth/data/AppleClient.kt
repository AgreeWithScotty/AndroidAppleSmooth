package com.agreewithscotty.applesmooth.data

import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class AppleSessionConfig(
    val developerToken: String,
    val utsk: String,
    val version: String,
    val storefront: String,
    val locale: String,
)

class AppleClient(
    private val cache: DiskCache,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    @Volatile
    private var config: AppleSessionConfig? = null

    fun cached(key: String): String? = cache.read(key)

    fun get(pathAndQuery: String, cacheKey: String = pathAndQuery): String {
        val cfg = ensureConfig()
        val url = if (pathAndQuery.startsWith("http")) {
            pathAndQuery
        } else {
            "https://uts-api.itunes.apple.com$pathAndQuery${if (pathAndQuery.contains("?")) "&" else "?"}${defaultQuery(cfg)}"
        }
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${cfg.developerToken}")
            .header("Origin", "https://tv.apple.com")
            .header("Referer", "https://tv.apple.com/")
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()
        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                error("Apple catalog request failed (${response.code})")
            }
            cache.write(cacheKey, body)
            return body
        }
    }

    fun bootstrap(): AppleSessionConfig = ensureConfig()

    private fun ensureConfig(): AppleSessionConfig {
        config?.let { return it }
        synchronized(this) {
            config?.let { return it }
            val cached = cache.read(CONFIG_KEY)
            if (cached != null) {
                parseConfig(cached)?.let {
                    config = it
                    return it
                }
            }
            val html = fetchHtml("https://tv.apple.com/")
            cache.write(CONFIG_KEY, html)
            val parsed = parseConfig(html) ?: error("Apple TV catalog token was not found")
            config = parsed
            return parsed
        }
    }

    private fun fetchHtml(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .build()
        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) error("Apple TV page request failed (${response.code})")
            return body
        }
    }

    private fun defaultQuery(cfg: AppleSessionConfig): String {
        fun enc(value: String) = URLEncoder.encode(value, Charsets.UTF_8.name())
        return "caller=web&locale=${enc(cfg.locale)}&pfm=web&sf=${enc(cfg.storefront)}&v=${enc(cfg.version)}&utsk=${enc(cfg.utsk)}"
    }

    companion object {
        private const val CONFIG_KEY = "apple-config-html"
        private const val USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        fun parseConfig(html: String): AppleSessionConfig? {
            val token = Regex("\"developerToken\":\"([^\"]+)\"").find(html)?.groupValues?.get(1) ?: return null
            val utsk = Regex("\"utsk\":\"([^\"]+)\"").find(html)?.groupValues?.get(1) ?: return null
            val version = Regex("\"v\":\"(\\d+)\"").find(html)?.groupValues?.get(1) ?: "102"
            val storefront = Regex("\"sfh\":(\\d+)").find(html)?.groupValues?.get(1)
                ?: Regex("\"sf\":\"(\\d+)\"").find(html)?.groupValues?.get(1)
                ?: "143441"
            return AppleSessionConfig(token, utsk, version, storefront, "en-US")
        }
    }
}
