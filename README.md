# NoPairIP

LSPosed module for Android 11+ that bypasses Google Play PairIP license checks and GMS existence checks on ROMs without Play Services.

Tested on two apps:
- Calimob (`com.dm_devs.calimob`), Flutter app
- Fix Burn-in (`com.fixburnin.tool`), WebView app

Both apps were installed without Play Store on a ROM without GMS.

### Apps reported to use PairIP

Compiled from community reports, issue trackers, and patch repositories. Not official and not exhaustive. Apps can add or remove PairIP at any time.

| App | Package | Source |
|---|---|---|
| Calimob | `com.dm_devs.calimob` | tested on this module |
| Fix Burn-in | `com.fixburnin.tool` | tested on this module |
| ChatGPT | `com.openai.chatgpt` | pairipfix issue, pairipfix-up fork |
| Perplexity | `ai.perplexity.app.android` | APKiD issue |
| Polybuzz | `ai.socialapps.speakmaster` | APKiD issue |
| Chessbar | `com.chessbar` | APKiD issue |
| Burger King | `air.com.unit9.bkFrApp` | APKiD issue |
| CarX Street | `com.carxtech.sr` | microG issue |
| Route Optimiser | `com.underwood.route_optimiser` | community report |
| Infinity AIO Wallpaper | `com.swautoma.wallpaper.infinityaio` | pairipfix issue |
| DroidCam | `com.dev47apps.obsdroidcam` | RePairip log |

> Some apps (for example X/Twitter and certain banking apps) are reported to crash when the module is enabled. Test one app at a time and check LSPosed logs.

## What it hooks

NoPairIP works at Java runtime through LSPosed. It does not patch APKs and does not require re-signing.

| Layer | Class | Methods hooked |
|---|---|---|
| Signature | `com.pairip.SignatureCheck` | `verifyIntegrity`, `verifySignatureMatches` |
| License client | `com.pairip.licensecheck.LicenseClient` | `checkLicense`, `initializeLicenseCheck`, `bindToLicensingService`, `connectToLicensingService`, `retryOrThrow`, `handleError`, `processResponse`, `performLocalInstallerCheck`, `isLocalCheckPassed`, `isForeground`, `reportSuccessfulLicenseCheck`, `scheduleAppShutdown`, `startErrorDialogActivity`, `startPaywallActivity`, `scheduleRepeatedLicenseCheck`, `handleTrialEnd`, `unbindFromLicensingService` |
| License client v3 | `com.pairip.licensecheck3.LicenseClientV3` | same hook set as v1 when the class exists |
| License activity | `com.pairip.licensecheck.LicenseActivity` | `showErrorDialog`, `showPaywallAndCloseApp`, `closeApp`, `exitApp`, `closeAllTasks`, `logAndShowErrorDialog` |
| Response helper | `LicenseResponseHelper` and `ResponseValidator` | `validateResponse`, `verifySignature`, `getRepeatedCheckMetadata`, `base64ToJson` |
| Provider | `com.pairip.licensecheck.LicenseContentProvider` | `onCreate` returns true |
| VM layer | `StartupLauncher` and `VMRunner` | `launch`, `invoke`, `decrypt`, `createInvokeRunnable`, `getVmByteCode`, `readByteCode`, `setContext` |
| Exit and native load | `System` and `Runtime` | `exit` blocked only when stack contains `com.pairip.*`; `loadLibrary("pairipcore")` and `load("...libpairipcore.so")` blocked |
| GMS checks | `GoogleApiAvailability`, `GooglePlayServicesUtil`, `ApplicationPackageManager` | `isGooglePlayServicesAvailable`, `getPackageInfoAsUser`, `getApplicationInfoAsUser`, `getApplicationEnabledSetting` |

## Why it works

PairIP ships a Java wrapper (`com.pairip.*`) and a native library (`libpairipcore.so`). The Java side runs at `Application.attachBaseContext()` and `LicenseContentProvider.onCreate()`.

NoPairIP neutralizes the Java entry points and fallback paths:
- `LicenseClient.checkLicense` and `initializeLicenseCheck` return without calling Play Store.
- `performLocalInstallerCheck` and `isLocalCheckPassed` return true.
- `LicenseActivity` dialogs and exit paths are no-ops.
- Response signature validation is skipped.
- `System.exit` is blocked only when the caller stack contains `com.pairip.*`.

The module also keeps the GMS existence hooks so apps that only check for `com.google.android.gms` can run without Play Services.

## Requirements

- Android 11 or newer (API 30+)
- Root manager: Magisk, KernelSU, or APatch
- LSPosed (Zygisk or Vector)

## Install

1. Install LSPosed (Zygisk or Vector).
2. Flash `NoPairIP-Module-v1.0.0.zip` in Magisk, KernelSU, or APatch.
3. Reboot. The module installs `nopairip.apk` automatically.
4. Open LSPosed Manager, Modules, NoPairIP, enable the module.
5. Select target apps in Scope.
6. Force stop each target app, then open it.
7. Logs: `/data/local/tmp/nopairip.log` or LSPosed Logs.

## Verify

Open LSPosed Manager, Logs, and filter for the target package. Example lines:
NoPairIP[com.dm_devs.calimob] loaded
NoPairIP[com.dm_devs.calimob] hooked LicenseClient.checkLicense
NoPairIP[com.dm_devs.calimob] bypass LicenseClient.checkLicense


If the dialog still appears, confirm the app is in Scope and force stop the app before opening it again.

## Releases

Each push to `main` publishes the next minor version and refreshes `latest`. See [docs/RELEASING.md](docs/RELEASING.md).

## Intended use

NoPairIP is built for users who own the apps and want to run them on their own rooted devices and ROMs. It works on sideloaded APKs, re-signed APKs, and ROMs without Play Services. It is not intended to unlock paid apps you do not own.

---

*I really hooked half of PairIP just to open an EPUB reader and read Re:Zero. lmao.*
