# GROK for Android

GROK is a desktop-style Android browser with a read-only, seven-role chart review dashboard for Pocket Option Demo.

## Broker profile update (1.3.0)\n- Deriv MT5 Demo profile is selected by default and displays server `Deriv-Demo`.\n- Deriv MT5 Real profile is displayed separately as locked and displays server `DerivSVG-Server`.\n- The profile selector is informational only: this build does not connect to MT5, read account balances, or submit MT5 orders.\n- Deriv Options and Pocket Option remain separate products and are not connected by the MT5 profile selector.\n\n## Current implementation
- Android-native Kotlin + Jetpack Compose + WebView.
- Default destination: Pocket Option Demo; login, 2FA and CAPTCHA are user-only.
- NVIDIA NIM vision model: `nvidia/nemotron-3.5-super-vl-120b-a12b`.
- Seven role-based reviews: Market Scanner, Technical Analyst, AI Predictor, Bull Analyst, Bear Analyst, Risk Manager and Chief Trading Officer.
- The seven roles are produced by one model response; they are not seven independent model calls.
- Manual Scan Now and optional 5/15-minute read-only scans.
- Responsive vertically scrolling dashboard with chart workspace, bull/bear panel, decision review and audit timeline.
- NVIDIA API key stored with Android EncryptedSharedPreferences.

## Safety
- DEMO-first research tool. It is not a broker-certified trading client.
- AI analysis is read-only: the model cannot click, type, or interact with the broker website.
- No broker order API or automated order submission exists in the analysis flow.
- Acknowledge Proposal only records that the user reviewed the analysis; it does not execute any action.
- Keep use to Pocket Option Demo. Do not use a real-money account.
- Risk Manager veto is final. Missing/unclear chart evidence, unknown/closed market state, stale data, missing balance or stake context forces WAIT.
- Proposed stake is capped at 3% of the visible demo balance. No balance means no proposal.
- Model outputs can be wrong. Verify all evidence yourself; never treat scenarios as guarantees.
- NVIDIA API access, model availability and free-tier limits depend on NVIDIA account access.

## Build
The GitHub Actions workflow `.github/workflows/grok-android.yml` builds a debug APK on pushes to this folder and uploads the artifact as `GROK-Android-APK`. The app ID is `com.getrich.grokdesk` to avoid package conflicts with the older GROK build.

For a local build, use JDK 17, Android SDK 34 and Gradle 8.7:
```sh
cd TTTCML/Grok
gradle assembleDebug
```
APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## First run
1. Install GROK and keep it in Manual Mode.
2. Open Pocket Option Demo and sign in yourself.
3. Enter your NVIDIA API key in the masked field and save it securely.
4. Tap Scan Now. The app must remain in the foreground while capturing the chart.
5. Review all seven role findings, the Risk Manager status and the Chief Officer decision. Any acknowledgement is review-only; place any demo trade manually yourself, if at all.
