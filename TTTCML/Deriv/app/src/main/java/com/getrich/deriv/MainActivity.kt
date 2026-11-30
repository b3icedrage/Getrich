package com.getrich.deriv

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64
import org.json.JSONObject
import java.net.URLEncoder

private const val DERIV_REDIRECT_URI = "https://deriv-oauth-callback.kipkiruibrian102198.workers.dev/callback"
private const val DERIV_APP_ID_DEFAULT = "355oHuhQa7gqKSQHcou4R"

class MainActivity : ComponentActivity() {
    private lateinit var credentials: SecureCredentials
    private lateinit var api: DerivApiClient
    private val status = mutableStateOf("Not connected · Demo-first setup")
    private val accountSummary = mutableStateOf("Connect your Deriv account using the official Deriv sign-in page.")
    private val busy = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        credentials = SecureCredentials(this)
        api = DerivApiClient()
        if (credentials.oauthToken().isNotBlank()) {
            status.value = if (credentials.oauthExpiresAt() > System.currentTimeMillis()) "OAuth session saved on this device" else "Deriv session expired · Sign in again"
        }
        setContent {
            MaterialTheme {
                DerivHome(
                    initialAppId = credentials.appId().ifBlank { DERIV_APP_ID_DEFAULT },
                    status = status.value,
                    accountSummary = accountSummary.value,
                    busy = busy.value,
                    onAppIdChanged = { credentials.saveAppId(it) },
                    onConnect = { startOAuth(it) },
                    onDisconnect = {
                        credentials.clear()
                        status.value = "Disconnected"
                        accountSummary.value = "No Deriv account is connected."
                    }
                )
            }
        }
        handleOAuthIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOAuthIntent(intent)
    }

    private fun startOAuth(clientId: String) {
        if (clientId.isBlank()) {
            status.value = "Enter the Deriv OAuth App ID first."
            return
        }
        try {
            val verifier = randomUrlSafe(64)
            val challenge = Base64.encodeToString(
                MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
            val state = randomUrlSafe(32)
            credentials.saveAppId(clientId)
            credentials.savePendingOAuth(state, verifier)
            val query = listOf(
                "response_type" to "code",
                "client_id" to clientId,
                "redirect_uri" to DERIV_REDIRECT_URI,
                "scope" to "trade account_manage",
                "state" to state,
                "code_challenge" to challenge,
                "code_challenge_method" to "S256"
            ).joinToString("&") { (k, v) -> "${k}=${URLEncoder.encode(v, "UTF-8")}" }
            status.value = "Opening Deriv secure authorization…"
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://auth.deriv.com/oauth2/auth?$query")))
        } catch (e: Exception) {
            status.value = "Could not start Deriv authorization: ${e.message ?: "unknown error"}"
        }
    }

    private fun handleOAuthIntent(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme != "com.getrich.deriv" || uri.host != "oauth" || uri.path != "/callback") return
        val returnedState = uri.getQueryParameter("state").orEmpty()
        val expectedState = credentials.pendingState()
        val verifier = credentials.pendingVerifier()
        if (returnedState.isBlank() || expectedState.isBlank() || returnedState != expectedState || verifier.isBlank()) {
            status.value = "Authorization rejected: state verification failed. Start again from the app."
            credentials.clearPendingOAuth()
            return
        }
        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            credentials.clearPendingOAuth()
            status.value = "Deriv authorization was not completed: $error"
            return
        }
        val code = uri.getQueryParameter("code").orEmpty()
        if (code.isBlank()) {
            status.value = "Deriv returned no authorization code. Please try again."
            credentials.clearPendingOAuth()
            return
        }
        val clientId = credentials.appId()
        credentials.clearPendingOAuth()
        busy.value = true
        status.value = "Verifying authorization and exchanging the one-time code…"
        lifecycleScope.launch {
            val result = api.exchangeOAuthCode(clientId, code, verifier, DERIV_REDIRECT_URI)
            result.onSuccess { token ->
                val expiry = System.currentTimeMillis() + token.expiresIn * 1000L
                credentials.saveOAuthToken(token.accessToken, expiry)
                status.value = "Deriv OAuth connected · token stored encrypted on this device"
                val accounts = api.fetchOptionsAccountsOAuth(token.accessToken)
                accounts.onSuccess { raw ->
                    accountSummary.value = summarizeAccounts(raw)
                }.onFailure { e ->
                    accountSummary.value = "Authorization succeeded, but account lookup failed: ${e.message ?: "unknown error"}"
                }
            }.onFailure { e ->
                status.value = "OAuth exchange failed: ${e.message ?: "check App ID, scopes and redirect URL"}"
                accountSummary.value = "No active Deriv session was saved."
            }
            busy.value = false
        }
    }

    private fun randomUrlSafe(bytes: Int): String {
        val data = ByteArray(bytes)
        SecureRandom().nextBytes(data)
        return Base64.encodeToString(data, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DerivHome(
    initialAppId: String,
    status: String,
    accountSummary: String,
    busy: Boolean,
    onAppIdChanged: (String) -> Unit,
    onConnect: (String) -> Unit,
    onDisconnect: () -> Unit
) {
    var appId by remember { mutableStateOf(initialAppId) }
    var model by remember { mutableStateOf(TradingModel.CLASSIC) }
    Scaffold(topBar = {
        TopAppBar(title = { Text("DERIV", style = MaterialTheme.typography.headlineSmall) },
            actions = { Text("DEMO FIRST", modifier = Modifier.padding(end = 16.dp), color = MaterialTheme.colorScheme.primary) })
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Your Deriv trading workspace", style = MaterialTheme.typography.headlineMedium)
            Text("Sign in directly with Deriv. Your Deriv password is never entered into this app.")
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Official Deriv OAuth connection", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = appId,
                        onValueChange = { appId = it; onAppIdChanged(it) },
                        label = { Text("Deriv OAuth App ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(enabled = !busy, onClick = { onConnect(appId) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (busy) "Please wait…" else "Connect with Deriv")
                    }
                    OutlinedButton(enabled = !busy, onClick = onDisconnect, modifier = Modifier.fillMaxWidth()) { Text("Disconnect this device") }
                    Text(status, color = MaterialTheme.colorScheme.primary)
                    Text(accountSummary, style = MaterialTheme.typography.bodyMedium)
                    Text("Permissions requested: trade and account management. Only approve if these match what you intend to allow.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Trading model", style = MaterialTheme.typography.titleLarge)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        SegmentedButton(selected = model == TradingModel.CLASSIC, onClick = { model = TradingModel.CLASSIC }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Classic") }
                        SegmentedButton(selected = model == TradingModel.FOUR_AGENT, onClick = { model = TradingModel.FOUR_AGENT }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Four-Agent") }
                    }
                    if (model == TradingModel.CLASSIC) Text("Classic signal and risk engine · Demo-only execution is not yet enabled.")
                    else {
                        Text("Agent 1 · Scan markets")
                        Text("Agent 2 · Rank opportunities")
                        Text("Agent 3 · Risk approval")
                        Text("Agent 4 · Execution gate (currently disabled)")
                    }
                }
            }
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Safety status", style = MaterialTheme.typography.titleLarge)
                    Text("Real trading: LOCKED")
                    Text("Automatic execution: OFF")
                    Text("This build connects and reads account information only. It does not place trades.")
                    Text("OAuth access tokens are stored using Android encrypted preferences. Deriv does not issue refresh tokens; sign in again when the token expires.")
                }
            }
        }
    }
}

private fun summarizeAccounts(raw: String): String = runCatching {
    val root = JSONObject(raw)
    val data = root.optJSONArray("data")
    if (data == null || data.length() == 0) "Connected, but no options accounts were returned."
    else buildString {
        append("Found ${data.length()} options account(s):\n")
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            append("• ")
            append(item.optString("account_type", item.optString("type", "Account")))
            append(" · ")
            append(item.optString("account_id", item.optString("id", "ID not provided")))
            append("\n")
        }
    }
}.getOrElse { "Connected. Account response received." }
