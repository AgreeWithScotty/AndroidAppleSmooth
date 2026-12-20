package com.agreewithscotty.smoothappleplus

import java.net.URI

object AppleSite {
    const val HOME = "https://tv.apple.com/"

    fun start(value: String?) = value?.takeIf(Catalog::isDestination) ?: HOME

    fun allows(value: String, media: Boolean = false): Boolean = runCatching {
        val uri = URI(value)
        val name = uri.host ?: return false
        uri.scheme == "https" && uri.rawAuthority == name &&
            (name == "tv.apple.com" || (!media && name.endsWith(".apple.com")))
    }.getOrDefault(false)
}
