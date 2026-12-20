package com.agreewithscotty.smoothappleplus

import org.json.JSONObject
import java.net.URI
import java.util.UUID

/** For the isolated licensed demo stream test only. Apple pages play their own media. */
class Grant private constructor(
    val asset: String, val manifest: String, val license: String, val format: String,
    val expiry: Long, private val hosts: Set<String>
) {
    fun allows(value: String): Boolean = runCatching {
        val uri = URI(value)
        uri.scheme == "https" && uri.host != null && uri.host in hosts && uri.userInfo == null &&
            uri.port == -1 && uri.fragment == null && !Catalog.isPreview(value)
    }.getOrDefault(false)

    companion object {
        fun parse(asset: String, data: JSONObject, hosts: Set<String>, now: Long): Grant {
            require(asset.matches(Regex("""umc\.cmc\.[a-z0-9]+""")))
            require(data.getString("asset") == asset && data.getString("status") == "authorized")
            require(data.getString("drm") == "widevine")
            val format = data.getString("format")
            require(format == "hls" || format == "dash")
            val expiry = data.getLong("expiresAt")
            require(expiry > now)
            val grant = Grant(asset, data.getString("manifest"), data.getString("license"), format, expiry, hosts)
            require(grant.allows(grant.manifest) && grant.allows(grant.license))
            return grant
        }
    }
}

// A private one-use handle prevents putting signed resource URLs in Android intents.
object PlayerQueue {
    private var pending: Pair<String, Grant>? = null
    @Synchronized fun put(grant: Grant): String {
        val key = UUID.randomUUID().toString()
        pending = key to grant
        return key
    }
    @Synchronized fun take(key: String): Grant? {
        val saved = pending ?: return null
        if (saved.first != key) return null
        pending = null
        return saved.second.takeIf { it.expiry > System.currentTimeMillis() / 1000 }
    }
    @Synchronized fun clear() { pending = null }
}
