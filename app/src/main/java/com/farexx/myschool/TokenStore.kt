package com.farexx.myschool

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class TokenStore(context: Context) {

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "farexx_auth",
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    var token: String?
        get() = prefs.getString("token", null)
        set(value) {
            prefs.edit().putString("token", value).apply()
        }

    var pendingState: String?
        get() = prefs.getString("pending_state", null)
        set(value) {
            prefs.edit().putString("pending_state", value).apply()
        }

    var mesHost: String?
        get() = prefs.getString("mesHost", null)
        set(value) {
            prefs.edit().putString("mesHost", value).apply()
        }

    fun clear() {
        prefs.edit().clear().apply()
    }
}