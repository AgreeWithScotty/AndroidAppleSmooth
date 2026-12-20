package com.agreewithscotty.smoothappleplus

import android.content.Intent
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

/** Official Media3 demo input, only in the instrumentation package. No Apple account involved. */
class ProtectedStreamTest {
    @Test fun googleWidevineFixture() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val asset = "umc.cmc.testfixture"
        val now = System.currentTimeMillis() / 1000
        val spec = JSONObject()
            .put("status", "authorized").put("asset", asset)
            .put("format", "dash").put("drm", "widevine").put("expiresAt", now + 120L)
            .put("manifest", "https://storage.googleapis.com/wvmedia/cenc/h264/tears/tears.mpd")
            .put("license", "https://proxy.uat.widevine.com/proxy?video_id=2015_tears&provider=widevine_test")
        val grant = Grant.parse(asset, spec, setOf("storage.googleapis.com", "proxy.uat.widevine.com"), now)
        val intent = Intent(instrumentation.targetContext, PlayerActivity::class.java)
            .putExtra("name", "Media3 Widevine test")
            .putExtra("grant", PlayerQueue.put(grant)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val screen = instrumentation.startActivitySync(intent) as PlayerActivity
        try {
            val limit = SystemClock.elapsedRealtime() + 45000
            while (SystemClock.elapsedRealtime() < limit) {
                var success = false
                var error: String? = null
                instrumentation.runOnMainSync {
                    error = screen.playbackError
                    success = screen.keysLoaded && screen.firstFrame && screen.elapsedMs >= 3000L
                }
                if (error != null) fail("Media3 error $error")
                if (success) return
                SystemClock.sleep(250)
            }
            fail("Expected DRM keys loaded, first frame and playback for 3 seconds")
        } finally {
            instrumentation.runOnMainSync { screen.finish() }
        }
    }
}
