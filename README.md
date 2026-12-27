# NoPairIP

**LSPosed module that bypasses Google Play's PairIP license check**
(`"Get this app from Play"` / `"Something went wrong"` / `com.pairip.licensecheck`)
**and GMS existence checks on vanilla / de-Googled ROMs.**

NoPairIP hooks **40+ methods across the entire PairIP stack** — not just the license
dialog. It covers signature verification, license client, response validation, content
provider, error activity, native VM launcher, and `System.exit`. Also includes GMS
existence spoofing so apps that only check for `com.google.android.gms` keep working
without Play Services.

> Tested on: Calimob (`com.dm_devs.calimob`, Flutter) and Fix Burn-in
> (`com.fixburnin.tool`, WebView). Both sideloaded / re-signed on a vanilla ROM
> with no GMS.

---

## What it bypasses

| Layer | Component | Methods hooked |
|---|---|---|
| **Signature** | `com.pairip.SignatureCheck` | `verifyIntegrity`, `verifySignatureMatches` |
| **License** | `com.pairip.licensecheck.LicenseClient` | `checkLicense`, `initializeLicenseCheck`, `bindToLicensingService`, `connectToLicensingService`, `retryOrThrow`, `handleError`, `processResponse`, `performLocalInstallerCheck`, `isLocalCheckPassed`, `isForeground`, `reportSuccessfulLicenseCheck`, `scheduleAppShutdown`, `startErrorDialogActivity`, `startPaywallActivity`, `scheduleRepeatedLicenseCheck`, `handleTrialEnd`, `unbindFromLicensingService` (+ v3 variant) |
| **License UI** | `com.pairip.licensecheck.LicenseActivity` | `showErrorDialog`, `showPaywallAndCloseApp`, `closeApp`, `exitApp`, `closeAllTasks`, `logAndShowErrorDialog` |
| **Response** | `LicenseResponseHelper` / `ResponseValidator` | `validateResponse`, `verifySignature`, `getRepeatedCheckMetadata`, `base64ToJson` |
| **Provider** | `LicenseContentProvider` | `onCreate` → `true` |
| **VM layer** | `StartupLauncher`, `VMRunner` | `launch`, `invoke`, `decrypt`, `createInvokeRunnable`, `getVmByteCode`, `readByteCode`, `setContext` |
| **Exit / native** | `System`, `Runtime` | `exit` blocked when stack contains `com.pairip.*`; `loadLibrary("pairipcore")` blocked |
| **GMS** | `GoogleApiAvailability`, `GooglePlayServicesUtil`, `ApplicationPackageManager` | `isGooglePlayServicesAvailable`, `getPackageInfoAsUser`, `getApplicationInfoAsUser`, etc. |

---

## Why it works

PairIP (Play Auto Integrity Protection) ships a Java wrapper (`com.pairip.*`) plus a native
library (`libpairipcore.so`). The Java side runs at `Application.attachBaseContext()` and
`LicenseContentProvider.onCreate()`:

1. `VMRunner.setContext(context)` — initializes native VM
2. `SignatureCheck.verifyIntegrity(context)` — rejects re-signed APKs
3. `LicenseClient.checkLicense(context)` — asks Play Store for license, shows dialog or exits

NoPairIP neutralizes **all three entry points**, plus every fallback path:

- no-op `LicenseClient.checkLicense` and `initializeLicenseCheck`
- force `performLocalInstallerCheck` / `isLocalCheckPassed` to `true`
- no-op `LicenseActivity` dialogs and exit
- no-op response signature validation
- block `System.exit` only when the stack is PairIP
- optionally disable `VMRunner` / `StartupLauncher` (set `HOOK_VM_LAYER = false` in `Hook.java`
  if a VM-heavy app crashes)

Because the module works at Java level, **no APK patching or re-signing is required**.
The APK can stay signed by you or by Google — PairIP hooks run at runtime via LSPosed.

---

## Compatibility

- **Android 11+ (API 30+)**
- LSPosed (Zygisk or Vector) required
- Root manager: Magisk / KernelSU / APatch
- Works on:
  - sideloaded APKs installed outside Play
  - re-signed APKs (your own keystore)
  - vanilla / de-Googled ROMs without GMS
- **Not** a Play Integrity / billing bypass
- Native `libpairipcore.so` anti-Frida / anti-debug checks are not removed; apps that
  crash in native code (e.g. DevCheck) still crash

---

## Installation

1. Install LSPosed (Zygisk / Vector)
2. Flash `NoPairIP-Module-v1.0.0.zip` in Magisk / KernelSU / APatch
3. Reboot — APK is installed automatically
4. Open LSPosed Manager → Modules → **NoPairIP** → enable
5. Select target apps in Scope
6. Force stop target app, then open it
7. Logs: `/data/local/tmp/nopairip.log` or LSPosed → Logs

---

## Build

```bash
keytool -genkey -v -keystore release.keystore -alias nopairip \
  -keyalg RSA -keysize 2048 -validity 10000

KEYSTORE_FILE=release.keystore \
KEYSTORE_PASSWORD=yourpass \
KEY_ALIAS=nopairip \
KEY_PASSWORD=yourpass \
gradle :app:assembleRelease
