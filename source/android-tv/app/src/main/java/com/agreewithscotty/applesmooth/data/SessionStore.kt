package com.agreewithscotty.applesmooth.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SessionStore(context: Context) {
    private val prefs: SharedPreferences = openPrefs(context.applicationContext)

    fun hasSession(): Boolean = prefs.getBoolean(KEY_SIGNED_IN, false)

    fun profileName(): String = prefs.getString(KEY_PROFILE, "Viewer") ?: "Viewer"

    fun signIn(profileName: String) {
        prefs.edit()
            .putBoolean(KEY_SIGNED_IN, true)
            .putString(KEY_PROFILE, profileName.ifBlank { "Viewer" })
            .commit()
    }

    fun signOut() {
        prefs.edit().clear().commit()
    }

    companion object {
        const val PREFS = "apple_smooth_session"
        private const val KEY_SIGNED_IN = "signed_in"
        private const val KEY_PROFILE = "profile_name"

        fun seedForTests(context: Context, profileName: String = "Test Viewer") {
            SessionStore(context).signIn(profileName)
        }

        private fun openPrefs(context: Context): SharedPreferences {
            return try {
                val masterKey = MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                EncryptedSharedPreferences.create(
                    context,
                    PREFS,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
                )
            } catch (_: Exception) {
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            }
        }
    }
}
