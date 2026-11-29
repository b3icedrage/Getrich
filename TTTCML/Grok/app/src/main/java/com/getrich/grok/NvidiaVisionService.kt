package com.getrich.grok

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

data class AgentReview(val name: String, val status: String, val finding: String, val evidence: String, val concern: String)
data class DeskAnalysis(
    val instrument: String,
    val timeframe: String,
    val marketState: String,
    val dataQuality: String,
    val decision: String,
    val direction: String,
    val scenario5m: String,
    val scenario10m: String,
    val bullCase: String,
    val bearCase: String,
    val riskVeto: Boolean,
    val riskReasons: List<String>,
    val stakePercent: Double?,
    val expiry: String,
    val reason: String,
    val agents: List<AgentReview>
)

class NvidiaVisionService {
    private val client = OkHttpClient.Builder().callTimeout(90, TimeUnit.SECONDS)
        .connectTimeout(20, TimeUnit.SECONDS).readTimeout(90, TimeUnit.SECONDS).build()

    suspend fun analyze(apiKey: String, bitmap: Bitmap, strategy: String): DeskAnalysis = withContext(Dispatchers.IO) {
        require(apiKey.startsWith("nvapi-")) { "Enter a valid NVIDIA API key beginning with nvapi-." }
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, output)
        val imageData = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        val names = listOf("Market Scanner", "Technical Analyst", "AI Predictor", "Bull Analyst", "Bear Analyst", "Risk Manager", "Chief Trading Officer")
        val prompt = """
You are one cautious visual-analysis system simulating seven specialist review roles. This is ONE model call, not seven independent model instances. Analyze only the supplied screenshot and user strategy:
$strategy

Return exactly one valid JSON object, no markdown, with this schema:
{"instrument":"UNKNOWN","timeframe":"UNKNOWN","market_state":"UNKNOWN","data_quality":"UNREADABLE","decision":"WAIT","direction":"NONE","scenario_5m":"Insufficient evidence","scenario_10m":"Insufficient evidence","bull_case":"No supported bullish case","bear_case":"No supported bearish case","risk_veto":true,"risk_reasons":["..."],"proposed_stake_percent":null,"expiry":"UNSPECIFIED","reason":"...","agent_reviews":[{"name":"Market Scanner","status":"NO_DATA","finding":"...","evidence":"...","concern":"..."},{"name":"Technical Analyst","status":"NO_DATA","finding":"...","evidence":"...","concern":"..."},{"name":"AI Predictor","status":"NO_DATA","finding":"...","evidence":"...","concern":"..."},{"name":"Bull Analyst","status":"NO_DATA","finding":"...","evidence":"...","concern":"..."},{"name":"Bear Analyst","status":"NO_DATA","finding":"...","evidence":"...","concern":"..."},{"name":"Risk Manager","status":"VETO","finding":"...","evidence":"...","concern":"..."},{"name":"Chief Trading Officer","status":"WAIT","finding":"...","evidence":"...","concern":"..."}]}

Rules:
- Allowed decision: WAIT, REJECT, PROPOSE_DEMO_TRADE. Allowed direction: BUY, SELL, NONE.
- Allowed data_quality: VALID, STALE, INCOMPLETE, UNREADABLE. market_state: OPEN, CLOSED, UNKNOWN.
- Use only visible evidence. Never invent prices, indicator readings, balance, payout, market hours, or timestamp. If not clearly visible, say UNKNOWN/NO_DATA.
- Technical review may assess visible candles and visible EMA9/21, RSI14, MACD, Donchian(50), Accelerator Oscillator(15,50,5), Awesome Oscillator(30,17). Never claim an indicator is visible if it is not.
- Scenarios are conditional, not probabilities or promises. State invalidation/uncertainty in text.
- Risk Manager must veto if data is stale, unclear, market state unknown/closed, expiry/payout or exposure is unknown, or risk cannot be assessed. Veto is final.
- If any required information is missing, choose WAIT. Only PROPOSE_DEMO_TRADE when evidence is clear, risk is not vetoed, and all critical fields are supported. Proposed stake may never exceed 3% of demo balance; if balance is not visible, use null and WAIT.
- Human approval is always required. Approval in this app only acknowledges the analysis; it NEVER clicks, types, or submits any broker order.
- Each role must provide a concise finding, evidence and concern. Do not fabricate seven separate model calls.
""".trimIndent()
        val payload = JSONObject().apply {
            put("model", "nvidia/nemotron-3.5-super-vl-120b-a12b")
            put("temperature", 0.1)
            put("max_tokens", 1800)
            put("messages", org.json.JSONArray().put(JSONObject().apply {
                put("role", "user")
                put("content", org.json.JSONArray()
                    .put(JSONObject().put("type", "text").put("text", prompt))
                    .put(JSONObject().put("type", "image_url").put("image_url",
                        JSONObject().put("url", "data:image/jpeg;base64,$imageData").put("detail", "high")))
                )
            }))
        }
        val request = Request.Builder().url("https://integrate.api.nvidia.com/v1/chat/completions")
            .header("Authorization", "Bearer $apiKey").header("Accept", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType())).build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("NVIDIA API HTTP " + response.code + ": " + body.take(500))
            val content = JSONObject(body).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
            parseDesk(content)
        }
    }

    private fun parseDesk(raw: String): DeskAnalysis {
        val cleaned = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        require(start >= 0 && end > start) { "Model did not return a valid analysis object." }
        val obj = JSONObject(JSONTokener(cleaned.substring(start, end + 1)))
        val reviews = obj.optJSONArray("agent_reviews")
        val agents = (0 until (reviews?.length() ?: 0)).map { i ->
            val a = reviews!!.optJSONObject(i) ?: JSONObject()
            AgentReview(a.optString("name", "Agent"), a.optString("status", "NO_DATA"),
                a.optString("finding", "No finding returned."), a.optString("evidence", "No evidence returned."),
                a.optString("concern", "Not specified."))
        }
        val required = listOf("Market Scanner", "Technical Analyst", "AI Predictor", "Bull Analyst", "Bear Analyst", "Risk Manager", "Chief Trading Officer")
        val complete = required.all { name -> agents.any { it.name == name } }
        val quality = obj.optString("data_quality", "UNREADABLE").uppercase()
        val market = obj.optString("market_state", "UNKNOWN").uppercase()
        val veto = obj.optBoolean("risk_veto", true) || !complete || quality != "VALID" || market != "OPEN"
        val rawDecision = obj.optString("decision", "WAIT").uppercase()
        val decision = if (veto || rawDecision !in setOf("WAIT", "REJECT", "PROPOSE_DEMO_TRADE")) "WAIT" else rawDecision
        val rawDirection = obj.optString("direction", "NONE").uppercase()
        val direction = if (decision == "PROPOSE_DEMO_TRADE" && rawDirection in setOf("BUY", "SELL")) rawDirection else "NONE"
        val stake = if (obj.isNull("proposed_stake_percent")) null else obj.optDouble("proposed_stake_percent", Double.NaN)
        val safeStake = stake?.takeIf { it.isFinite() && it > 0 && it <= 3.0 }
        val finalDecision = if (decision == "PROPOSE_DEMO_TRADE" && (direction == "NONE" || safeStake == null)) "WAIT" else decision
        val reasons = obj.optJSONArray("risk_reasons")
        val riskReasons = (0 until (reasons?.length() ?: 0)).map { reasons!!.optString(it) }
        return DeskAnalysis(obj.optString("instrument", "UNKNOWN"), obj.optString("timeframe", "UNKNOWN"),
            market, quality, finalDecision, if (finalDecision == "PROPOSE_DEMO_TRADE") direction else "NONE",
            obj.optString("scenario_5m", "Unavailable"), obj.optString("scenario_10m", "Unavailable"),
            obj.optString("bull_case", "Unavailable"), obj.optString("bear_case", "Unavailable"),
            veto || (stake != null && safeStake == null), riskReasons, safeStake, obj.optString("expiry", "UNSPECIFIED"),
            obj.optString("reason", "Insufficient supported evidence."), agents)
    }
}
