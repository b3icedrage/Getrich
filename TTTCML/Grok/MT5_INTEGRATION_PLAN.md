# GROK MT5 Auto-Trading Upgrade

Status: architecture scaffold only. No MT5 order execution is implemented by this document.

## User-selected target

- Automatic execution after the AI/risk pipeline approves a signal (no per-order approval).
- Support both Demo and Live MT5 accounts as separate profiles.
- The user must never paste MT5 credentials into ChatGPT or commit them to Git.
- The Android app is the mobile control/monitoring client; it is not itself an MT5 terminal.

## Critical platform constraint

The official MT5 Android app does not expose the desktop terminal's Expert Advisor (EA) runtime or trading API to third-party Android apps. A genuine MT5 auto-trader therefore needs an MT5 desktop terminal running continuously on a Windows computer or Windows VPS, with an EA attached to a chart. The MT5 terminal itself handles broker authentication. The Android app communicates with a separately hosted bridge over authenticated HTTPS.

A Cloudflare Worker or ordinary Android process cannot replace the MT5 desktop terminal/EA. Do not claim MT5 connectivity until a real terminal reports its account identity, server, connection state and EA heartbeat.

## Intended architecture

1. **Android GROK app**
   - Shows separate Demo and Live profiles, connection/heartbeat, account equity, positions, orders, daily P/L, risk status and event log.
   - Stores only a revocable bridge pairing token in Android Keystore-backed encrypted storage.
   - Never asks for or stores the broker trading password.
   - Provides Start, Pause and Emergency Stop controls.
   - Displays an unmistakable DEMO/LIVE label on every trade-related screen.

2. **MT5 terminal + EA**
   - Installed and authenticated by the user inside the official MT5 desktop terminal.
   - Runs on a continuously available Windows host.
   - Reads quotes, symbol metadata, account state, open positions and trade history from MT5.
   - Executes only short-lived, authenticated trade intents from the bridge.
   - Enforces server-side account binding, symbol allowlists, volume/lot-step validation, SL/TP validation, maximum spread, maximum open positions, daily loss stop, per-trade risk cap and duplicate-order prevention.
   - Reports fills, rejects, slippage and terminal/EA health to the bridge.

3. **Bridge service**
   - HTTPS only; pairing token is revocable and scoped to one terminal/account profile.
   - Uses signed, expiring, one-time intents with nonce/idempotency keys. Rejects replayed, expired, malformed or wrong-account commands.
   - Keeps broker passwords out of its database and logs.
   - Separates Demo and Live account identities; refuses a Live command when the selected profile is Demo or vice versa.
   - Provides a hard global kill switch and an account-level pause.
   - Does not expose a public unauthenticated trade endpoint.

4. **Seven-agent AI desk**
   - Uses actual MT5 quotes/candles and broker symbol metadata, not Pocket Option screenshots, as its primary market data.
   - Market Scanner, Technical Analyst, AI Predictor, Bull Analyst, Bear Analyst, Risk Manager and Chief Trading Officer return structured, auditable reviews.
   - Risk Manager veto is final. Missing/stale market data, market closure, invalid symbol metadata, excessive spread, unknown margin, or a breached risk limit means NO TRADE.
   - The Chief Officer may issue an automatic intent only after all validation passes. Model output is never passed directly to an order function.

## Automatic mode and Live-account safeguards

Automatic mode means the user does not approve each individual order. It does not mean unlimited or unattended risk.

- New installations default to Demo, PAUSED.
- Demo and Live profiles are independent; switching profiles never silently changes the connected terminal account.
- Live mode requires a separate in-app deliberate enable action, a clear Live warning, confirmation of the displayed MT5 login/server, and explicit risk-limit configuration.
- Live mode remains disabled until the user completes that action. This is an account-level safety gate, not per-trade approval.
- Suggested initial limits (user configurable): risk per trade <= 0.5% equity, daily loss stop <= 2% equity, max 1 open position per symbol, max 3 concurrent positions, and no martingale/grid/averaging down.
- Any terminal disconnect, bridge heartbeat timeout, clock drift, stale quote, rejected SL/TP, or loss-limit breach pauses new entries. Emergency Stop disables new entries and requests EA-side management according to the user's configured safe-close policy; it must not blindly close positions on a network timeout.
- No profitability or win-rate claim is permitted without audited forward-test data.

## Implementation sequence

1. Confirm the always-on Windows MT5 host and broker/server support.
2. Implement the bridge API, authentication, durable command queue, audit log and kill switch.
3. Implement and compile the MQL5 EA; test account binding, demo-only operation, duplicate/replay rejection, lot sizing, SL/TP and disconnect behavior.
4. Add the Android pairing and account-control UI, encrypted pairing token storage and status dashboard.
5. Connect the seven-agent analysis pipeline to actual MT5 data, validate structured output and risk gates.
6. Run automated tests and a sustained Demo forward test. Only then expose Live profile controls behind the explicit enable gate.
7. Build the APK and verify the actual artifact. A source commit or successful compile alone is not proof that live MT5 execution works.

## Current verified repository state

The existing app is Kotlin/Jetpack Compose with a WebView pointed at Pocket Option Demo and an NVIDIA vision analysis service. It has no MT5 terminal bridge, EA, broker API client, account profile model, or order execution service. Existing seven-agent reviews are seven logical roles in one NVIDIA model response, not seven independent model instances.

## Required host decision / blocker

The user previously specified phone-only operation and no paid services. That setup cannot host the official MT5 desktop terminal and EA. Before implementing the live execution bridge, the project needs either:
- a Windows PC that can remain on with MT5 running; or
- an always-on Windows VPS (which may have a cost).

Do not substitute a simulated MT5 connection or claim the Android MT5 app can run an EA.
