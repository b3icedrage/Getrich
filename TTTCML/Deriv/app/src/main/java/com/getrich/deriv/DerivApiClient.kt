package com.getrich.deriv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import org.json.JSONObject

data class OAuthToken(val accessToken: String, val expiresIn: Long)

class DerivApiClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun exchangeOAuthCode(clientId: String, code: String, verifier: String, redirectUri: String): Result<OAuthToken> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = FormBody.Builder()
                    .add("grant_type", "authorization_code")
                    .add("client_id", clientId)
                    .add("code", code)
                    .add("code_verifier", verifier)
                    .add("redirect_uri", redirectUri)
                    .build()
                val request = Request.Builder()
                    .url("https://auth.deriv.com/oauth2/token")
                    .post(body)
                    .header("Accept", "application/json")
                    .build()
                http.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) error("Deriv token exchange failed (HTTP ${response.code}). Check the registered client ID and redirect URL.")
                    val json = JSONObject(raw)
                    val token = json.optString("access_token")
                    require(token.isNotBlank()) { "Deriv did not return an access token." }
                    OAuthToken(token, json.optLong("expires_in", 0L))
                }
            }
        }

    suspend fun fetchOptionsAccountsOAuth(token: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(token.isNotBlank()) { "OAuth session is missing." }
            val request = Request.Builder()
                .url("https://api.derivws.com/trading/v1/options/accounts")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .get().build()
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) error("Deriv account request failed (HTTP ${response.code}).")
                body
            }
        }
    }
}