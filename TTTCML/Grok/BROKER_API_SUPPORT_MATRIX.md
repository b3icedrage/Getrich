# GROK broker support matrix — PO Trade Ltd and Deriv

## User's available accounts
The user reports having accounts with PO Trade Ltd (Pocket Option) and Deriv. Treat these as separate broker integrations with separate credentials, account identifiers, permissions, execution adapters, and audit logs.

The user's Deriv portfolio screenshot shows CFDs | Standard (MT5), Options, and Deriv Exchange. Two separate CFDs | Standard MT5 account detail screens were provided:

### Deriv Real MT5 account
- Account name: CFDs | Standard
- Broker entity: Deriv (SVG) LLC
- MT5 server label: DerivSVG-Server
- Platform/product: Deriv MT5 Standard CFDs
- Displayed balance at screenshot time: 0.00 USD
- Mode: Real; GROK must keep this account locked and must not select it by default.

### Deriv Demo MT5 account
- Account name: CFDs | Standard
- Broker entity: Deriv.com Limited
- MT5 server label: Deriv-Demo
- Platform/product: Deriv MT5 Standard CFDs
- Displayed balance at screenshot time: 10,000.00 USD
- Mode: Demo; this is the default account for GROK's analysis and paper-testing workflow.

Do not store or repeat either account login ID from screenshots; they are not needed for this integration plan. Do not infer that knowing the server labels provides permission or an API for order execution.

## Verified public API position as of 2026-11-29

### Deriv MT5 / DMT5
Deriv's official legacy API documentation has a specific MT5 API section. It lists account-management operations such as account list, settings, account creation, password management, deposits, and withdrawals. Crucially, Deriv explicitly states that trading on MT5 is not supported via its APIs and directs users to the Deriv MT5 application for trading.

Therefore:
- The user's DerivSVG-Server and Deriv-Demo labels are useful MT5 account metadata, but they do not create an official order-execution API.
- Do not build or advertise direct automatic DMT5 order placement through Deriv's public API.
- Do not substitute private endpoints, reverse-engineered WebSockets, browser sessions, or credential scraping.
- GROK may continue screenshot/chart analysis and simulated paper trading for these MT5 accounts.
- MT5 Expert Advisor automation normally requires a supported desktop MT5 terminal environment; do not claim an Android-only MT5 EA is running.

Official MT5 API documentation:
- https://legacy-docs.deriv.com/docs/mt5

### Deriv Options / Deriv Trader
Deriv publishes official REST and WebSocket API documentation for its Options trading platform. Documented authenticated WebSocket operations include proposal, buy, sell, contract status, and contract updates. This is a distinct product integration and must not be labelled as MT5 execution.

Official references:
- https://developers.deriv.com/docs/
- https://developers.deriv.com/docs/intro/api-overview/
- https://developers.deriv.com/docs/intro/authentication/
- https://developers.deriv.com/docs/trading/
- https://developers.deriv.com/docs/best-practices/

Security requirements:
- Prefer OAuth 2.0 authorization with user consent where available.
- Request least-privilege scopes; never collect the user's Deriv password.
- Do not embed long-lived PATs in source code, APKs, public repositories, or logs.
- Use the documented one-time authenticated WebSocket URL flow and refresh URLs before reconnecting.
- Implement connection backoff, request correlation, error handling, fresh proposals, and duplicate-order safeguards.
- Keep Demo and Real endpoints/accounts isolated.

### PO Trade Ltd / Pocket Option
PO Trade Ltd's public offer describes trading through the company's Client Area / Trading Terminal. In the public official materials reviewed for this project, no public developer trading API or official API reference was identified. This is not proof that no private partner integration exists; ask broker support for written confirmation and official documentation.

Until an authorized API and its demo environment are documented:
- Do not integrate unofficial reverse-engineered WebSocket endpoints.
- Do not request or store browser session cookies, auth frames, or copied session IDs.
- Do not automate the website or submit broker clicks as a substitute for an API.
- Keep Pocket Option support in read-only analysis / simulated paper mode.

Official operator materials:
- https://pocketoption.com/
- https://pocketoption.com/pdf/po_trade/offer_en.pdf

## Implementation decision
1. Deriv MT5 Standard: record both server labels (Real: DerivSVG-Server; Demo: Deriv-Demo), default to Demo for analysis/paper testing, and keep Real locked. No direct order execution via Deriv's public MT5 API.
2. Deriv Options: a separate official API adapter is technically documented for Options contracts, subject to explicit user confirmation and secure OAuth setup.
3. Deriv Exchange: do not assume it shares the Options API or MT5 route; verify its own official API support before integration.
4. PO Trade Ltd / Pocket Option: analysis-only unless official API documentation and demo access are provided and verified.
5. Keep all real-money modes disabled until the relevant official execution route is established, demo-tested, and explicitly enabled by the user.

## Status
This is a documented integration decision, not an implemented API client. No broker is connected and no trades can be submitted by this build.
