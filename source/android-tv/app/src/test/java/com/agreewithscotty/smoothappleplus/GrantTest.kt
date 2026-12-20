package com.agreewithscotty.smoothappleplus

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class GrantTest {
    private val asset = "umc.cmc.test123"
    private val hosts = setOf("stream.example", "license.example")
    private fun sample() = JSONObject()
        .put("asset", asset).put("status", "authorized").put("expiresAt", 2000)
        .put("format", "dash").put("manifest", "https://stream.example/play.mpd")
        .put("drm", "widevine").put("license", "https://license.example/issue")
    private fun rejected(obj: JSONObject) = assertTrue(runCatching { Grant.parse(asset, obj, hosts, 1000) }.isFailure)

    @Test fun deniedIfIdentityOnlyOrAssetMismatch() {
        for (state in listOf("identified","unconfigured","expired","limit","denied")) rejected(sample().put("status", state))
        rejected(sample().put("asset", "umc.cmc.other"))
        rejected(sample().put("expiresAt", 999))
        rejected(sample().put("drm", "none"))
        rejected(sample().put("format", "unknown"))
    }

    @Test fun rejectsInsecureOriginsAndPreviews() {
        rejected(sample().put("manifest", "http://stream.example/1"))
        rejected(sample().put("manifest", "https://stream.example@other.example/1"))
        rejected(sample().put("license", "https://license.example.evil.test/issue"))
        rejected(sample().put("license", "https://license.example:8090/issue"))
        rejected(sample().put("manifest", "https://play-edge.itunes.apple.com/playlist.m3u8"))
    }

    @Test fun singleUseAndExpiration() {
        val grant = Grant.parse(asset, sample().put("expiresAt", System.currentTimeMillis()/1000+60), hosts, 1000)
        val id = PlayerQueue.put(grant)
        assertNull(PlayerQueue.take("wrong"))
        assertSame(grant, PlayerQueue.take(id))
        assertNull(PlayerQueue.take(id))
        val old = Grant.parse(asset, sample(), hosts, 1000)
        assertNull(PlayerQueue.take(PlayerQueue.put(old)))
    }

    @Test fun noOutsideAppFallback() {
        val source = File("src/main").walkTopDown().filter { it.extension in listOf("kt", "xml") }.joinToString { it.readText() }
        for (bad in listOf("androidtv.appletv", "com.android.vending", "ACTION_VIEW", "market://", "getLaunchIntentForPackage", "getLeanbackLaunchIntentForPackage")) {
            assertFalse(bad, source.contains(bad))
        }
    }
}
