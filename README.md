# NeoticaSetup

First-boot **Setup Wizard** and **Neotica Account** onboarding app for **[NeoticaOS](https://github.com/neotica-systems/NeoticaOS)** (Android 1.5+ / `minSdkVersion 3`).

Developed by **Neotica Systems** — the operating system, firmware, and low-level R&D division of **Neotica**.

---

## Features

- **Welcome Screen:** Displays the NeoticaOS emblem, wordmark, live firmware version (`ro.neotica.version`), and Neotica Systems attribution.
- **Neotica Account Sign-In:** Authenticates against the Neotica Auth API (`GET <AUTH_BASE_URL>/auth/login` & `GET <AUTH_BASE_URL>/auth/user/username`, matching [HoloMarket](https://github.com/neotica/HoloMarket)), with password show/hide toggle and a **Skip for now** option for offline devices.
- **First-Boot Provisioning:** Runs as a priority-2 `CATEGORY_HOME` system app (`/system/app/NeoticaSetup.apk`). On completion, writes `DEVICE_PROVISIONED=1`, `INSTALL_NON_MARKET_APPS=1`, and `LOCATION_PROVIDERS_ALLOWED=gps`, disables its own `HOME` activity so it only runs once, and launches the NeoticaOS homescreen.
- **OS-Wide Account Provider (`content://id.neotica.setup.account`):** Exposes signed-in account profile/session to privileged Neotica ecosystem apps (protected by `id.neotica.permission.READ_NEOTICA_ACCOUNT`, compatible with Android 1.5/1.6 prior to `AccountManager`).

---

## Repository Secrets (for Releases)

Configure these GitHub Actions secrets in `neotica-systems/NeoticaSetup`:

- `AUTH_BASE_URL` — Base URL of the Neotica Auth API (same value used by `neotica/HoloMarket`).
- `KEYSTORE_BASE64` *(optional, recommended for releases)* — Base64-encoded persistent Android signing keystore.

---

## Building Locally

Requires **JDK 8** and **Android SDK Platform 21** + **Build-Tools 25.0.0**:

```bash
printf 'AUTH_BASE_URL="https://your-auth-host"\n' > local.properties
./gradlew test assembleRelease
```

### Testing via ADB on MiniDroid / Emulator

```bash
adb install -r app/build/outputs/apk/app-debug.apk
adb shell pm enable id.neotica.setup/.ui.SetupWizardActivity
adb shell am start -n id.neotica.setup/.ui.SetupWizardActivity
```

*(When sideloaded outside `/system/app/`, `WRITE_SECURE_SETTINGS` is gracefully skipped so you can test the entire UI and login flow without root.)*

---

## Consuming Releases in `NeoticaOS`

Each GitHub Release (`v*`) publishes:
- `NeoticaSetup-v<version>.apk` (JAR v1 signed, `dex 035`, `minSdkVersion 3`)
- `SHA256SUMS.txt`

`neotica-systems/NeoticaOS` pulls this release APK into `/system/app/NeoticaSetup.apk` via `scripts/fetch-prebuilt-apps.sh` and replaces AOSP's silent `SdkSetup`.
