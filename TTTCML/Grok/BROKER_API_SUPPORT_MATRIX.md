# GROK broker support matrix — PO Trade Ltd and Deriv

## User's available accounts
The user reports having accounts with PO Trade Ltd (Pocket Option) and Deriv. Treat these as two separate broker integrations with separate credentials, account identifiers, permissions, execution adapters, and audit logs.

## Verified public API position as of 2026-11-29

### Deriv
Deriv publishes official REST and WebSocket API documentation. The documented WebSocket API includes authenticated trading operations such as proposal, buy, sell, contract status, and contract updates. The current API overview describes these as Options-platform trading operations, with separate authenticated demo and real WebSocket endpoints. OAuth 2.0 and Personal Access Token authentication are documented.

Important scope distinction: the public API documentation reviewed here describes Deriv Options contract trading. It does not establish that this same API can place trades in a Deriv MT5 (DMT5) account. Do not label the Deriv Options API as an MT5 API. Verify the user's exact account type before choosing the adapter.

Official references:
- https://developers.deriv.com/docs/
- https://developers.deriv.com/docs/intro/api-overview/
- https://developers.deriv.com/docs/intro/authentication/
- https://developers.deriv.com/docs/trading/
- https://developers.deriv.com/docs/best-practices/

Security requirements from Deriv's documentation:
- Prefer OAuth 2.0 authorization with user consent where available.
- Request least-privilege scopes; never collect the user's Deriv password.
- Do not embed long-lived PATs in source code, APKs, public repositories, or logs.
- Deriv documents one-time authenticated WebSocket URLs obtained from an OTP endpoint; refresh them before reconnecting.
- Implement connection backoff, request correlation, error handling, fresh proposals, and duplicate-order safeguards.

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

## Required user clarification
Ask which Deriv product/account the user intends GROK to trade:
1. Deriv Options / Deriv Trader account (official documented API route appears applicable); or
2. Deriv MT5 / DMT5 account (requires separate confirmation of an authorized MT5 execution interface).

Also request only the non-secret server/platform label shown in the Deriv account details if DMT5 is selected. Never request account passwords, PATs, OAuth codes, tokens, or session data in chat.

## Implementation order
1. Build a Deriv Options adapter only if the user confirms that is the intended Deriv account.
2. Keep Deriv Demo and Real separate; Demo selected and execution disarmed by default.
3. Implement quote/proposal preview, risk validation, order placement, contract monitoring, and audit logging against official documented endpoints.
4. Use a secure authorization flow; do not put long-lived tokens in the APK.
5. Do not enable Live trading until separate explicit activation and a successful demo test.
6. Keep PO Trade Ltd / Pocket Option as analysis-only unless official API documentation is provided and verified.

## Status
This is a documented integration decision, not an implemented API client. No broker is connected and no trades can be submitted by this build.
