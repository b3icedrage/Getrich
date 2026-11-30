package com.getrich.deriv

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecureCredentials(context: Context) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()
    private val prefs = EncryptedSharedPreferences.create(
        context, "deriv_secure_credentials", masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun saveAppId(appId: String) { prefs.edit().putString("app_id", appId.trim()).apply() }
    fun appId(): String = prefs.getString("app_id", "").orEmpty()
    fun saveOAuthToken(token: String, expiresAtMillis: Long) {
        prefs.edit().putString("oauth_access_token", token)
            .putLong("oauth_expires_at", expiresAtMillis).apply()
    }
    fun oauthToken(): String = prefs.getString("oauth_access_token", "").orEmpty()
    fun oauthExpiresAt(): Long = prefs.getLong("oauth_expires_at", 0L)
    fun savePendingOAuth(state: String, verifier: String) {
        prefs.edit().putString("oauth_state", state).putString("oauth_verifier", verifier).apply()
    }
    fun pendingState(): String = prefs.getString("oauth_state", "").orEmpty()
    fun pendingVerifier(): String = prefs.getString("oauth_verifier", "").orEmpty()
    fun clearPendingOAuth() { prefs.edit().remove("oauth_state").remove("oauth_verifier").apply() }
    fun clear() { prefs.edit().clear().apply() }
}