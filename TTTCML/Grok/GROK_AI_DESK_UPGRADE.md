# GROK AI Trading Desk — Upgrade Specification

## Purpose

Recreate the multi-agent trading desk concept from the supplied reference recording inside the existing Android-native GROK app. This is a research and DEMO-only analysis interface, not a broker-certified trading system.

## Existing project constraints

- Repository: `b3icedrage/Getrich`
- App root: `TTTCML/Grok/`
- Package: `com.getrich.grok`
- Android-native Kotlin + Jetpack Compose + WebView
- Target: Pocket Option Demo, opened by the user and logged in manually
- Vision model: NVIDIA NIM `nvidia/nemotron-3.5-super-vl-120b-a12b`
- Desktop browser viewport target: 1280×800
- Monitoring intervals: 5 or 15 minutes
- No live trading, broker order API, or automatic order submission

## Seven-agent review pipeline

The seven roles are logical specialist reviews orchestrated by the existing NVIDIA vision service. Do not imply that seven independent model instances ran unless the implementation actually makes seven separate model calls. Each role must return a structured result with evidence, uncertainty, and a reason.

1. **Market Scanner** — identify visible instrument, timeframe, market session, data freshness, volatility and candidate setups. It must return NO_DATA when the screenshot does not support a reliable reading.
2. **Technical Analyst** — inspect candle structure, trend, support/resistance, EMA 9/21, RSI 14, MACD, Donchian 50, Accelerator Oscillator (15,50,5), and Awesome Oscillator (30,17), only when the relevant data/indicators are actually visible or available. Never invent indicator values.
3. **AI Predictor** — produce conditional 5- and 10-minute scenarios, invalidation levels and uncertainty. Predictions are scenarios, not promises or calibrated probabilities unless calibration has been measured.
4. **Bull Analyst** — make the strongest evidence-based BUY/HIGHER case and state what would invalidate it.
5. **Bear Analyst** — make the strongest evidence-based SELL/LOWER case and state what would invalidate it.
6. **Risk Manager** — independent veto for stale/unclear data, market closure, abnormal volatility, missing expiry/payout, excessive exposure, consecutive losses, or violated risk limits. Default maximum proposed stake is 3% of the DEMO balance; allow a lower user-configured cap. A veto cannot be overridden by agent consensus.
7. **Chief Trading Officer** — synthesize the six reviews into exactly one of WAIT, REJECT, or PROPOSE_DEMO_TRADE. Explain disagreements and list the evidence used. The Chief cannot override the Risk Manager veto.

## Decision contract

Use a typed Kotlin model or validated JSON schema with fields equivalent to:

- `instrument`, `timeframe`, `observed_at`, `data_freshness_seconds`
- `market_state`: OPEN, CLOSED, UNKNOWN
- `data_quality`: VALID, STALE, INCOMPLETE, UNREADABLE
- `agent_reviews[]`: agent_id, status, evidence[], concerns[], confidence_label, summary
- `bull_case`, `bear_case`, `scenario_5m`, `scenario_10m`
- `risk_veto`, `risk_reasons[]`
- `decision`: WAIT, REJECT, PROPOSE_DEMO_TRADE
- `direction`: BUY, SELL, NONE
- `proposed_stake_percent`, `expiry`, `invalidation`, `reason`
- `human_approval_required`: always true for any trade-related proposal

Reject malformed, incomplete, contradictory, stale, or unsupported model output. If required fields are absent, return WAIT. Never derive an exact price, payout, balance, expiry or indicator reading from an unclear screenshot.

## UI layout

Build a responsive desk in Compose that works on a phone without horizontal clipping. The desktop-style view should scale/pan or scroll intentionally, while critical controls remain reachable.

- **Header:** GROK AI TRADING DESK, DEMO badge, Pocket Option Demo target, timestamp/data freshness, prominent PAUSED / MANUAL APPROVAL REQUIRED state.
- **Agent rail:** seven cards with status (IDLE, RUNNING, COMPLETE, FAILED, VETO), short finding and last update. Do not show fabricated green checkmarks.
- **Chart workspace:** browser WebView, instrument and timeframe, captured screenshot timestamp, and visible chart evidence. Do not fabricate candlesticks or live prices.
- **Trade Review:** WAIT / REJECT / PROPOSAL, evidence-based confidence label, direction, expiry and stake only when supported, data freshness and risk checklist.
- **Bull vs Bear:** side-by-side evidence and counterarguments.
- **Chief Officer Decision:** final synthesis and reasons for WAIT/rejection/proposal.
- **Audit Timeline:** timestamp every scan, agent result, veto, pause, user approval/rejection and error.
- **Controls:** Start/Stop Analysis, Scan Now, 5m/15m interval, Manual Mode, and review/reject controls.

Use a compact mobile layout with vertically stacked panels; provide proper scrolling on every screen. Do not shrink all text to fit a desktop screenshot.

## Mandatory safety invariants

1. Keep the app in DEMO mode. Never enable or navigate into a real-money account.
2. AI analysis must be read-only. The seven-agent pipeline may produce a proposal, but it must not click, type into, or interact with any trade ticket.
3. Remove automatic AI click/type execution from the monitoring loop. No automatic browser actions, even for controls that appear non-trading.
4. Manual login, passwords, OTP, CAPTCHA and account security remain user-only.
5. Trade proposal approval is a separate explicit user action, but approval must not dispatch a broker order. It only acknowledges/reviews the analysis proposal. The user places any demo order manually in Pocket Option.
6. If the market is closed, screenshot is stale, chart is obscured, or required evidence is unavailable, return WAIT / NO DATA.
7. Never display simulated equity, win rate, profit, trade count, or performance as real account results. Label simulations clearly and calculate statistics only from recorded, auditable demo outcomes.
8. Persist a tamper-evident local event log where practical; include prompt/model version, screenshot time, response, decision and user action. Do not log API keys or credentials.
9. The NVIDIA API key stays in encrypted on-device storage and is never committed to source control.
10. A risk veto is final. No confidence score or majority vote can bypass it.

## Validation and acceptance criteria

- Unit tests cover JSON parsing, missing fields, stale data, market-closed state, risk veto, contradictory bull/bear reviews and stake cap.
- UI tests verify all seven agent cards, WAIT/REJECT/proposal states, mobile scrolling, and reachable pause controls.
- Safety tests prove the AI loop cannot invoke WebActionInjector click/type functions and that no broker order endpoint exists.
- Build the debug APK with the existing GROK Android workflow; report the actual CI result and artifact link. Do not claim the APK is ready until the workflow succeeds.

## Reference interpretation

The supplied recording is approximately 30 seconds and repeatedly shows a social-media post plus an embedded trading dashboard/equity panel. It does not expose enough detail to verify the underlying strategy, broker execution, trade history, or claimed overnight return. Treat the reported $143.60 to $4,167.21 result as an unverified claim, not a performance target or benchmark.
