# Deriv Android APK build

This build packages the current Android foundation (package `com.getrich.deriv`). It provides the Deriv account connection scaffold and local encrypted credential storage. It does not yet implement digit-contract scanning, automated contract selection, or trade execution. Demo/Live separation and Live lock remain the intended safety baseline. The App ID supplied by the owner is an application identifier only; do not embed account tokens or client secrets in the APK.
