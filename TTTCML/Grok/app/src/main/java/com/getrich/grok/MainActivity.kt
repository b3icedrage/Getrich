package com.getrich.grok

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val DEFAULT_URL = "https://pocketoption.com/en/cabinet/demo/"
private const val DESKTOP_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
private val AGENT_NAMES = listOf("Market Scanner", "Technical Analyst", "AI Predictor", "Bull Analyst", "Bear Analyst", "Risk Manager", "Chief Trading Officer")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CookieManager.getInstance().setAcceptCookie(true)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { GrokScreen() } }
    }
    override fun onPause() { CookieManager.getInstance().flush(); super.onPause() }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun GrokScreen() {
    val context = LocalContext.current
    val webState = remember { mutableStateOf<WebView?>(null) }
    val service = remember { NvidiaVisionService() }
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(DEFAULT_URL) }
    var apiKey by remember { mutableStateOf("") }
    var savedKey by remember { mutableStateOf("") }
    var strategyMode by remember { mutableStateOf("EMA9_VWAP") }
    var strategy by remember { mutableStateOf("EMA 9 / VWAP crossover: 3-minute chart. EMA9 crossing above VWAP is a bullish CALL candidate; crossing below VWAP is a bearish PUT candidate. The source video says to watch the next 60 seconds. Require a completed, clearly visible crossover; do not infer from a screenshot if the cross is ambiguous. Treat this as a setup to evaluate, not an instruction to trade.") }
    var interval by remember { mutableIntStateOf(5) }
    val emaVwapRule = "EMA 9 / VWAP crossover: 3-minute chart. EMA9 crossing above VWAP is a bullish CALL candidate; crossing below VWAP is a bearish PUT candidate. The source video says to watch the next 60 seconds. Require a completed, clearly visible crossover; do not infer from a screenshot if the cross is ambiguous. Treat this as a setup to evaluate, not an instruction to trade."
    val vwapBandRule = "VWAP band strategy: VWAP band multiplier #1 = 1 and #2 = 2.7; calculation timeframe = chart; wait for timeframe candle close. The source video explicitly shows an exit warning if a candle goes outside VWAP band #2 or price crosses through EMA 9. The entry rule is not sufficiently legible in the source video: do not invent one and do not issue a directional entry proposal from this preset alone. Assess visible context and WAIT unless the user supplies a complete entry rule."
    var autoScan by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var analysis by remember { mutableStateOf<DeskAnalysis?>(null) }
    var lastScan by remember { mutableStateOf("Not scanned yet") }
    var logs by remember { mutableStateOf(listOf("GROK ready • Pocket Option Demo • read-only analysis")) }
    var acknowledged by remember { mutableStateOf(false) }
    var mt5Profile by remember { mutableStateOf("DEMO") }

    fun log(message: String) {
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        logs = (logs + "[$stamp] $message").takeLast(60)
    }
    LaunchedEffect(Unit) { savedKey = GrokSecureStore.readApiKey(context) }

    fun openTarget() {
        val parsed = Uri.parse(url.trim())
        if (parsed.scheme != "https" || parsed.host.isNullOrBlank()) {
            log("Blocked URL: GROK accepts HTTPS websites only.")
            return
        }
        webState.value?.loadUrl(parsed.toString())
        log("Opening " + parsed.host)
    }
    fun capture(web: WebView): Bitmap? = try {
        if (web.width <= 0 || web.height <= 0) null else {
            val raw = Bitmap.createBitmap(web.width, web.height, Bitmap.Config.ARGB_8888)
            web.draw(Canvas(raw))
            Bitmap.createScaledBitmap(raw, 1280, 800, true).also { if (it !== raw) raw.recycle() }
        }
    } catch (_: Exception) { null }

    suspend fun scanNow() {
        val web = webState.value
        if (web == null) { log("Scan unavailable: browser has not loaded."); return }
        if (!savedKey.startsWith("nvapi-")) { log("Save your NVIDIA API key before scanning."); return }
        if (busy) return
        val shot = capture(web)
        if (shot == null) { log("Screenshot unavailable. Keep the browser visible."); return }
        busy = true
        acknowledged = false
        try {
            log("Running seven-role review using one NVIDIA model call…")
            val result = service.analyze(savedKey, shot, strategy)
            analysis = result
            lastScan = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            log("Chief Officer: " + result.decision + " • " + result.reason)
            if (result.riskVeto) log("Risk Manager veto active. Proposal blocked.")
        } catch (e: Exception) {
            log("Analysis error: " + (e.message ?: "Unknown error"))
        } finally { busy = false }
    }

    LaunchedEffect(autoScan, interval, savedKey, strategy) {
        while (autoScan) {
            delay(interval * 60_000L)
            scanNow()
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("GROK AI TRADING DESK", style = MaterialTheme.typography.titleLarge)
                Text("POCKET OPTION DEMO • READ-ONLY", style = MaterialTheme.typography.labelSmall)
            }
            AssistChip(onClick = {}, label = { Text("DEMO ONLY") })
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("SAFETY STATUS", style = MaterialTheme.typography.titleMedium)
                Text("MANUAL MODE • NO BROKER ORDERS • NO AI CLICKS OR TYPING", color = MaterialTheme.colorScheme.primary)
                Text("Analysis approval only acknowledges the report. You must place any demo trade yourself in Pocket Option.")
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MT5 ACCOUNT PROFILES", style = MaterialTheme.typography.titleMedium)
                Text("DEMO is the default workspace. These are profile labels only; GROK does not connect to MT5 or submit orders.", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(selected = mt5Profile == "DEMO", onClick = { mt5Profile = "DEMO"; log("Deriv MT5 Demo profile selected.") }, label = { Text("DEMO") })
                    FilterChip(selected = mt5Profile == "REAL_LOCKED", onClick = { mt5Profile = "REAL_LOCKED"; log("Real profile preview opened. Trading remains locked.") }, label = { Text("REAL • LOCKED") })
                }
                if (mt5Profile == "DEMO") {
                    Text("ACTIVE PROFILE: Deriv CFDs Standard • Server: Deriv-Demo", color = MaterialTheme.colorScheme.primary)
                    Text("Demo balance shown in your screenshot: $10,000 USD. Recheck the live balance in MT5 before relying on it.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("REAL PROFILE: Deriv CFDs Standard • Server: DerivSVG-Server", color = MaterialTheme.colorScheme.error)
                    Text("LOCKED — no real-account connection, credentials, order routing or execution is available in this build.", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { mt5Profile = "DEMO"; log("Returned to Demo profile. Real remains locked.") }) { Text("Return to Demo") }
                }
                Text("Deriv Options and Pocket Option remain separate products and are not connected to this MT5 profile selector.", style = MaterialTheme.typography.bodySmall)
            }
        }
        OutlinedTextField(value = url, onValueChange = { url = it }, Modifier.fillMaxWidth(), label = { Text("Website (default: Pocket Option Demo)") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { openTarget() }) { Text("Open website") }
            FilterChip(selected = interval == 5, onClick = { interval = 5 }, label = { Text("5 min") })
            FilterChip(selected = interval == 15, onClick = { interval = 15 }, label = { Text("15 min") })
        }
        OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, Modifier.fillMaxWidth(),
            label = { Text("NVIDIA API key (nvapi-…)") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (apiKey.trim().startsWith("nvapi-")) {
                    GrokSecureStore.saveApiKey(context, apiKey.trim()); savedKey = apiKey.trim(); apiKey = ""
                    log("NVIDIA key saved in encrypted device storage.")
                } else log("Key not saved: expected nvapi- prefix.")
            }) { Text("Save key securely") }
            OutlinedButton(onClick = { GrokSecureStore.saveApiKey(context, ""); savedKey = ""; apiKey = ""; autoScan = false; log("Stored key cleared.") }) { Text("Clear key") }
        }
        Text(if (savedKey.isNotBlank()) "NVIDIA key stored on this device" else "NVIDIA key not configured", style = MaterialTheme.typography.bodySmall)
        Text("STRATEGY PRESETS", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(selected = strategyMode == "EMA9_VWAP", onClick = { strategyMode = "EMA9_VWAP"; strategy = emaVwapRule }, label = { Text("EMA 9 / VWAP") })
            FilterChip(selected = strategyMode == "VWAP_BANDS", onClick = { strategyMode = "VWAP_BANDS"; strategy = vwapBandRule }, label = { Text("VWAP Bands") })
            FilterChip(selected = strategyMode == "CUSTOM", onClick = { strategyMode = "CUSTOM"; strategy = "Review visible chart structure, momentum, volatility and risk. Prefer WAIT when evidence is incomplete." }, label = { Text("Custom") })
        }
        OutlinedTextField(value = strategy, onValueChange = { strategy = it; strategyMode = "CUSTOM" }, Modifier.fillMaxWidth(),
            label = { Text("Selected strategy rules (editable)") }, minLines = 3, maxLines = 6)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("Automatic analysis scans", style = MaterialTheme.typography.titleSmall)
                Text("Read-only • app must stay visible", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = autoScan, onCheckedChange = { if (savedKey.startsWith("nvapi-")) autoScan = it else log("Save NVIDIA key first.") })
        }
        Button(onClick = { scope.launch { scanNow() } }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text(if (busy) "Analyzing…" else "SCAN NOW")
        }
        Text("Last scan: $lastScan", style = MaterialTheme.typography.bodySmall)
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(8.dp)) {
                Text("CHART WORKSPACE", style = MaterialTheme.typography.titleMedium)
                Box(Modifier.fillMaxWidth().height(520.dp).clipToBounds()) {
                    AndroidView(modifier = Modifier.fillMaxSize(), factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = false
                            settings.setSupportZoom(true)
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.userAgentString = DESKTOP_UA
                            setInitialScale(150)
                            webViewClient = WebViewClient()
                            webChromeClient = WebChromeClient()
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            webState.value = this
                            loadUrl(DEFAULT_URL)
                        }
                    }, update = { webState.value = it })
                }
            }
        }
        analysis?.let { result ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("CHIEF TRADING OFFICER", style = MaterialTheme.typography.titleMedium)
                    Text(result.decision.replace('_', ' '), style = MaterialTheme.typography.headlineSmall, color = if (result.decision == "WAIT" || result.decision == "REJECT") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    Text(result.reason)
                    Text("Instrument: ${result.instrument} • Timeframe: ${result.timeframe}")
                    Text("Market: ${result.marketState} • Data: ${result.dataQuality}")
                    if (result.direction != "NONE") Text("Demo idea: ${result.direction} • Proposed stake: ${result.stakePercent ?: "N/A"}% • Expiry: ${result.expiry}")
                    Text("5-minute scenario: ${result.scenario5m}")
                    Text("10-minute scenario: ${result.scenario10m}")
                    Text("Risk veto: ${if (result.riskVeto) "YES" else "NO"}")
                    result.riskReasons.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    if (result.decision == "PROPOSE_DEMO_TRADE" && !result.riskVeto) {
                        OutlinedButton(onClick = { acknowledged = true; log("User acknowledged analysis proposal. No order action performed.") }, enabled = !acknowledged) {
                            Text(if (acknowledged) "Proposal acknowledged" else "Acknowledge proposal")
                        }
                    }
                    Text("Acknowledgement never places an order. Review and act manually in Demo.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("BULL VS BEAR", style = MaterialTheme.typography.titleMedium)
                    Text("Bull case: ${result.bullCase}")
                    Divider()
                    Text("Bear case: ${result.bearCase}")
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SEVEN SPECIALIST REVIEWS", style = MaterialTheme.typography.titleMedium)
                    AGENT_NAMES.forEach { name ->
                        val agent = result.agents.firstOrNull { it.name == name }
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(name, style = MaterialTheme.typography.titleSmall)
                                    Text(agent?.status ?: "MISSING", style = MaterialTheme.typography.labelSmall)
                                }
                                Text(agent?.finding ?: "No review returned.", style = MaterialTheme.typography.bodyMedium)
                                Text("Evidence: ${agent?.evidence ?: "Unavailable"}", style = MaterialTheme.typography.bodySmall)
                                Text("Concern: ${agent?.concern ?: "Review missing"}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Text("These are seven role-based reviews generated in one model response, not seven independent AI models.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("AUDIT TIMELINE", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { logs = emptyList() }) { Text("Clear") }
                }
                logs.reversed().forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
        Text("Risk cap: maximum 3% of visible DEMO balance. If balance, market state, expiry, payout or chart evidence is unclear, GROK must WAIT. No live trading or automated broker interaction.", style = MaterialTheme.typography.bodySmall)
    }
}
