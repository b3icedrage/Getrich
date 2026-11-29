# GROK Android-only MT5 API feasibility

## User-selected constraints
- Android phone only.
- Free hosting only; no paid VPS, cloud plan, API plan, or subscription without separate approval.
- Prefer an official broker API over browser/session automation.
- Demo and Live profiles must be isolated.
- Automatic execution is allowed only after a supported API has been verified and the user deliberately arms the selected account profile.
- Broker passwords, API secrets, session cookies, and tokens must never be pasted into ChatGPT or committed to Git.

## Verified technical boundary
MetaQuotes' official Python integration communicates with a MetaTrader 5 desktop terminal through local inter-process communication. The documented API includes account information, quotes, positions, order checks, and order submission, but it is not a hosted REST endpoint that an Android app can call directly. The normal official Python integration workflow requires a desktop terminal and Windows Python.

Therefore, installing the MT5 Android mobile app does not by itself give GROK an order API. An Android-only implementation is viable only if the actual broker provides a documented, authorized remote trading API for this account, or if the broker supplies another supported mobile-compatible execution interface.

## Provider policy
1. Do not reverse-engineer private broker WebSocket calls, copy browser session IDs/SSIDs, automate hidden endpoints, or ask the user to share login cookies.
2. Do not treat a third-party market-data API as an order-execution API.
3. Do not assume that an MT5 server name implies the broker offers a REST/FIX API.
4. Do not implement or enable order submission until official documentation confirms authentication, demo/sandbox support, order endpoints, symbol mapping, sizing, stop-loss/take-profit semantics, rate limits, and permission scopes.
5. If the broker has no supported remote API, keep GROK in analysis-only / paper-trading mode. Explain that reliable MT5 automation needs a supported terminal host; do not claim phone-only execution works.

## Free Android-first architecture, conditional on broker API support
- GROK Android app is the client and primary control surface.
- Broker API requests originate from the phone over HTTPS; no cloud execution server is required if the broker permits direct mobile API access.
- Android Keystore-backed encryption protects locally stored API tokens. Secrets are never logged, exported, or included in crash reports.
- Demo and Live use separate credential records, account identifiers, order histories, and enable states.
- New installation defaults: Demo selected, execution disarmed, Live locked.
- Live requires a separate explicit activation, an account identity check, and configured risk limits.
- Every order intent is validated locally and server-side where supported; use a unique idempotency key, reject stale quotes, enforce max risk and daily loss limits, and log request/result metadata without secrets.
- A persistent Android foreground service may be used for monitoring only where Android permits it; Android background execution and battery management mean a phone is not guaranteed to be an always-on, broker-grade host. The user must be warned if monitoring is paused or connectivity is lost.

## Required provider verification before implementation
The user must identify the exact broker legal name and MT5 server label shown in the MT5 account details. We then need the broker's official API documentation or confirmation from broker support that a documented trading API exists for that account, including demo access. Only public documentation or non-secret account metadata is needed at this stage. Never request the trading password, API secret, access token, or session cookie in chat.

## Current implementation status
- Existing GROK app: Android Compose + WebView, NVIDIA screenshot analysis, seven role-based reviews in one model response, encrypted NVIDIA key storage.
- Existing app has no MT5 connection, no broker API client, no MT5 account profiles, and no order submission.
- This document is a feasibility/guardrail update, not a working broker integration. No trades can be placed by this build.
