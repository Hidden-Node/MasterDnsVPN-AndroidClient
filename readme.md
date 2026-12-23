<div align="center">
  <img src="assets/logo.png" alt="MasterDnsVPN MDV-HN Logo" width="112" height="112" />

  <h1>MasterDnsVPN Android Client</h1>
  <p><strong>MDV-HN Edition</strong> — Modern Kotlin &amp; Jetpack Compose Android client powered by the upstream Go MasterDnsVPN networking core and an in-process gVisor TUN bridge.</p>

  <p>
    <a href="https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/actions/workflows/android-ci.yml">
      <img src="https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/actions/workflows/android-ci.yml/badge.svg" alt="Android CI" />
    </a>
    <a href="https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/actions/workflows/go-test.yml">
      <img src="https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/actions/workflows/go-test.yml/badge.svg" alt="Go Tests" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="License: MIT" />
    </a>
    <img src="https://img.shields.io/badge/Android-5.0%2B%20(API%2021%E2%80%9336)-3DDC84?logo=android&logoColor=white" alt="Android 5.0+" />
    <img src="https://img.shields.io/badge/Go-1.25%2B-00ADD8?logo=go&logoColor=white" alt="Go 1.25+" />
    <img src="https://img.shields.io/badge/Engine-v2026.11.18.210322--7198b45-0EA5E9" alt="Upstream Engine Version" />
    <img src="https://img.shields.io/badge/Locales-EN%20%7C%20FA%20%7C%20ZH--CN%20%7C%20RU-6366F1" alt="Supported Languages" />
  </p>

  <p>
    <strong>English</strong> | <a href="readme_fa.md">فارسی</a> | <a href="readme_zh.md">简体中文</a> | <a href="readme_ru.md">Русский</a>
  </p>

  <p>
    <a href="#screenshots">Screenshots</a> •
    <a href="#features">Features</a> •
    <a href="#architecture">Architecture</a> •
    <a href="#download-and-install">Download</a> •
    <a href="#quick-start">Quick Start</a> •
    <a href="#configuration-reference">Configuration</a> •
    <a href="#build-from-source">Build</a> •
    <a href="#troubleshooting">Troubleshooting</a>
  </p>
</div>

---

## Overview

**MasterDnsVPN Android Client (MDV-HN Edition)** brings the [MasterDnsVPN](https://github.com/masterking32/MasterDnsVPN) DNS tunneling ecosystem to Android with a responsive, accessible **Material 3 / Jetpack Compose** interface, real-time runtime telemetry straight from the Go engine, multi-profile and subscription management, QR/TOML workflows, LAN internet sharing, and full localization across four languages (including native Persian RTL).

### Upstream & Repository Scope

| Component | Details |
| :--- | :--- |
| **Upstream Core** | [`masterking32/MasterDnsVPN`](https://github.com/masterking32/MasterDnsVPN) (bundled engine `v2026.11.18.210322-7198b45`) |
| **Android Client Repo** | [`Hidden-Node/MasterDnsVPN-AndroidClient`](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient) |
| **Community Channel** | [`t.me/masterdnsvpn`](https://t.me/masterdnsvpn) |
| **Bridge Integration** | Go core + `gVisor` netstack compiled via `gomobile` into `android/app/libs/masterdnsvpn.aar` |
| **Application ID** | `com.masterdns.vpn` |

> **Note:** This repository focuses on the Android application (`android/`) and the `gomobile` bridge (`mobile/`). The upstream Go core (`cmd/`, `internal/`) is kept synchronized with upstream releases, and `go.mod` / `go.sum` are protected against modification by Android build scripts.

---

## Screenshots

### Home — Connection Lifecycle

| Disconnected | Connecting (DNS Scan) | Connected (Live Telemetry) | Error State |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/en/01_home_disconnected.png" width="210" alt="Home Disconnected" /> | <img src="screenshots/en/02_home_connecting.png" width="210" alt="Home Connecting with DNS Scan" /> | <img src="screenshots/en/03_home_connected.png" width="210" alt="Home Connected with Live Telemetry" /> | <img src="screenshots/en/04_home_error.png" width="210" alt="Home Error State" /> |

### Core Screens

| Profiles | Resolvers (Live Runtime) | Structured Logs | Global Settings |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/en/05_profiles_list.png" width="210" alt="Profiles List" /> | <img src="screenshots/en/07_resolvers_active.png" width="210" alt="Live Resolvers Monitor" /> | <img src="screenshots/en/09_logs_populated.png" width="210" alt="Populated Logs Timeline" /> | <img src="screenshots/en/11_global_settings.png" width="210" alt="Global Settings" /> |

<details>
  <summary><strong>More screens (Profile Settings, Info &amp; Empty States)</strong></summary>
  <br />

| Profile Settings | Info | Profiles (Empty) | Resolvers (Idle) | Logs (Empty) |
| :---: | :---: | :---: | :---: | :---: |
| <img src="screenshots/en/12_profile_settings.png" width="170" alt="Profile Settings" /> | <img src="screenshots/en/13_info_screen.png" width="170" alt="Info Screen" /> | <img src="screenshots/en/06_profiles_empty.png" width="170" alt="Profiles Empty State" /> | <img src="screenshots/en/08_resolvers_idle.png" width="170" alt="Resolvers Idle State" /> | <img src="screenshots/en/10_logs_empty.png" width="170" alt="Logs Empty State" /> |

</details>

<details>
  <summary><strong>Native RTL Preview (Persian / فارسی)</strong></summary>
  <br />

| Home (Connected) | Profiles | Resolvers (Live) | Global Settings |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/fa/fa_01_home_connected.png" width="200" alt="Persian Home Connected" /> | <img src="screenshots/fa/fa_02_profiles_list.png" width="200" alt="Persian Profiles List" /> | <img src="screenshots/fa/fa_03_resolvers_active.png" width="200" alt="Persian Resolvers Monitor" /> | <img src="screenshots/fa/fa_04_global_settings.png" width="200" alt="Persian Global Settings" /> |

</details>

---

## Features

### Connectivity & Routing
- **Dual Connection Modes:** Full-device **VPN Mode** (via Android `VpnService` + gVisor netstack) or **Proxy Mode** (SOCKS5-only listener with live bandwidth tracking via `TrafficStats`).
- **gVisor TUN Engine:** Pure Go userspace TCP/IP stack (`mobile/tun/gvisor_bridge.go`) — the legacy `tun2socks` / FakeDNS stack has been completely removed. DNS (UDP/53) is resolved **in-process**, TCP flows forward over loopback SOCKS5, and non-DNS UDP receives ICMP Port Unreachable so apps fall back cleanly to TCP.
- **Per-App Split Tunneling:** Route **only selected apps** (`INCLUDE`) or **all except selected apps** (`EXCLUDE`) through the tunnel.
- **LAN Internet Sharing:** Built-in local **SOCKS5** (default port `8090`) and **HTTP** (default port `8091`) proxy servers for sharing the tunnel across your local network, with optional Username/Password authentication (RFC 1929 / HTTP Basic with constant-time credential verification).
- **Quick Settings Tile:** Connect or disconnect directly from the Android notification shade (`VpnTileService`).
- **Persistent Foreground Notification:** Optional real-time upload/download speed display right in the notification bar.

### Profiles, Subscriptions & Import/Export
- **Multi-Profile Management:** Create, select, edit, duplicate/share, and delete profiles stored in **Room Database v3** with automated migrations.
- **Subscription Groups:** Import HTTP/HTTPS subscription URLs, filter profiles by subscription chips, and refresh feeds with one tap.
- **Shareable Deep Links:** Import and export profiles via `masterdns://`, `stormdns://`, and `cottendns://` base64-encoded JSON links.
- **QR Code Workflows:** Generate profile QR codes (ZXing) and scan them in real time using the built-in CameraX scanner (`ScannerActivity`).
- **TOML &amp; Resolver File Tools:** Full `client_config.toml` import/export (including system `ACTION_VIEW` file association for `.toml` files), `client_resolvers.txt` bulk import, and custom MTU export destination selection.

### Live Telemetry & Resolver Intelligence
- **Real-Time DNS Scan Progress:** During handshake, the Home screen tracks tested paths, valid vs. rejected resolvers, and the current resolver under test.
- **Zero-Scraping Runtime Stats Bridge:** Live resolver data is queried directly from the running Go client via `mobile.GetRuntimeStatsJSON()`.
- **Dedicated Resolvers Dashboard:** Monitor Active / Standby counts, total active streams, aggregate loss %, and per-resolver cards showing **Throughput**, **Composite Score**, **Avg RTT**, **Loss %**, **Sent / Ack**, **Streams**, and **Quality Tier** (`Excellent`, `Good`, etc.), plus one-tap Copy &amp; Share export.
- **FastStart &amp; Micro-Burst Qualification:** Auto-save ranked resolvers, recheck inactive servers, prune low-MTU / timed-out resolvers, and balance traffic across 9 configurable strategies.

### Diagnostics, Localization & Accessibility
- **Structured Log Viewer:** Unified `Core` (Go engine + gVisor bridge) and `Android` event streams with live `Entries`, `Errors`, and `Warnings` counters, severity badges (`INFO`, `WARN`, `ERROR`), auto-scroll toggle, Share, and Clear.
- **4-Language Localization:** English (`en`), Persian (`fa`, full RTL), Simplified Chinese (`zh-CN`), and Russian (`ru`) with in-app per-app language switching (`AppLocalesMetadataHolderService` + `locales_config.xml`).
- **TalkBack Accessibility:** Semantic headings, roles, labels, and localized accessibility descriptions across Compose screens.
- **Responsive Design System:** Custom `MdvTokens` dark-first Material 3 design system supporting both compact portrait and wide screen layouts.
- **Wide Android Compatibility:** Supports **Android 5.0+ (API 21)** through **Android 16 (compileSdk/targetSdk 36)** across `arm64-v8a`, `armeabi-v7a`, `x86_64`, and `x86`.

---

## Architecture

```mermaid
flowchart TB
    subgraph UI["Android App (Kotlin · Jetpack Compose · Material 3 · Hilt)"]
        Screens["Home · Profiles · Resolvers · Logs · Settings · Info"]
        QR["ScannerActivity (CameraX + ZXing)"]
        Tile["Quick Settings Tile (VpnTileService)"]
        DB["Room DB v3 (Profiles & Subscriptions) + DataStore"]
    end

    subgraph SVC["Android Services"]
        VpnSvc["MasterDnsVpnService (VpnService · Foreground SpecialUse)"]
        ShareSrv["SharingServer (LAN SOCKS5 :8090 / HTTP :8091)"]
    end

    subgraph BRIDGE["Go Mobile Bridge (masterdnsvpn.aar via gomobile)"]
        MobAPI["mobile/mobile.go (StartClient · StopClient · GetRuntimeStatsJSON)"]
        Tun["mobile/tun/gvisor_bridge.go (gVisor Userspace TCP/IP Stack)"]
    end

    subgraph CORE["Upstream MasterDnsVPN Go Core (internal/)"]
        Client["Client Session · ARQ · Compression · Encryption · FastStart"]
        Balancer["Resolver Pool & 9 Balancing Strategies"]
    end

    Screens --> DB
    Screens --> VpnSvc
    QR --> DB
    Tile --> VpnSvc
    VpnSvc --> ShareSrv
    VpnSvc -->|"TUN FD + Config"| MobAPI
    MobAPI --> Tun
    Tun -->|"DNS (UDP/53) In-Process"| Client
    Tun -->|"TCP via Loopback SOCKS5"| Client
    ShareSrv -->|"SOCKS5 Tunnel"| Client
    MobAPI --> Client
    Client --> Balancer
    Balancer -->|"Encrypted DNS Queries"| Resolvers["DNS Resolvers → MasterDnsVPN Server"]
```

---

## Screens &amp; Components

| Screen / Component | Route / Class | Purpose |
| :--- | :--- | :--- |
| **Home** | `home` | Connection toggle, DNS scan progress, live speed/volume telemetry, session timer, active resolvers, synced MTU (Up/Down), SOCKS5 address, and quick guide |
| **Profiles** | `profiles` | Profile list &amp; CRUD, subscription filter chips &amp; refresh, share/QR export, quick edit, settings shortcut, and empty state |
| **Resolvers** | `resolvers` | Live Active/Standby/All resolver monitor with score, RTT, throughput, loss %, sent/ack counts, active streams, and copy/share actions |
| **Logs** | `logs` | Source-filtered (`All` / `Core` / `Android`) structured log timeline with counters, auto-scroll toggle, share, and clear |
| **Global Settings** | `settings` | Language, Connection Mode (VPN / Proxy), Split Tunneling, speed notification toggle, and LAN Internet Sharing configuration |
| **Profile Settings** | `profile_settings/{profileId}` | TOML import/export, resolver list import, MTU export picker, and 11 collapsible engine configuration sections |
| **Info** | `info` | Project overview, upstream GitHub/Telegram links, app version, and bundled Go engine version |
| **QR Scanner** | `ScannerActivity` | Real-time portrait QR code scanner powered by CameraX + ZXing |
| **QS Tile** | `VpnTileService` | Notification-shade Quick Settings toggle for VPN connect/disconnect |

---

## Download and Install

1. Open the repository [**Releases**](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/releases) page.
2. Download the appropriate signed release APK (`masterdnsvpn-HN-<version>-<abi>-release.apk`):

| APK Variant | Best For |
| :--- | :--- |
| **`universal`** | **Recommended** for most users — works on all supported Android devices |
| `arm64-v8a` | Modern 64-bit ARM phones and tablets (smaller download) |
| `armeabi-v7a` | Older 32-bit ARM devices |
| `x86_64` | 64-bit emulators and x86_64 Chromebooks/tablets |
| `x86` | Legacy 32-bit emulators |

3. Install the APK on your device. If prompted, enable **Install unknown apps** for your browser or file manager.

> Release builds are also shipped alongside the compiled `masterdnsvpn-HN-<version>-release.aar` library for integrators.

---

## Quick Start

> You need a running **MasterDnsVPN server** configured via the [upstream project](https://github.com/masterking32/MasterDnsVPN) before connecting.

### Option A — Create a Profile Manually
1. Open the **Profiles** tab and tap **`+`** to create a new profile.
2. Enter your server **DOMAINS** (comma-separated) and shared **ENCRYPTION_KEY**.
3. Paste your **DNS Resolvers** (one per line, as `IP` or `IP:PORT`), or import a `client_resolvers.txt` file in Profile Settings.
4. Save and select the profile.
5. Return to **Home** and tap the power button to **Connect**.

### Option B — Import via Link, QR Code, TOML, or Subscription
- **Deep Link / Subscription:** Tap a `masterdns://`, `stormdns://`, or `cottendns://` link, paste one or more links in **Profiles**, or add an `http://` / `https://` subscription URL to sync multiple profiles.
- **QR Code:** Use the in-app CameraX scanner to scan a shared profile QR code.
- **TOML File:** Open any `.toml` file directly with MDV-HN, or use **Import TOML** inside **Profile Settings**.

---

## Configuration Reference

### Encryption Methods (`DATA_ENCRYPTION_METHOD`)

| Value | Algorithm | Value | Algorithm |
| :---: | :--- | :---: | :--- |
| `0` | None | `3` | AES-128-GCM |
| `1` | XOR | `4` | AES-192-GCM |
| `2` | ChaCha20 | `5` | AES-256-GCM |

### Compression Types (`UPLOAD_COMPRESSION_TYPE` / `DOWNLOAD_COMPRESSION_TYPE`)

| Value | Algorithm | Value | Algorithm |
| :---: | :--- | :---: | :--- |
| `0` | Off | `3` | ZSTD |
| `1` | Snappy | `4` | Gzip |
| `2` | LZ4 | `5` | Zlib |

### Resolver Balancing Strategies (`RESOLVER_BALANCING_STRATEGY`)

| Value | Strategy | Value | Strategy |
| :---: | :--- | :---: | :--- |
| `1` | Random | `6` | Loss Then Latency |
| `2` | Round Robin | `7` | Least Loss Top Random |
| `3` | Least Loss | `8` | Least Loss Top Round Robin |
| `4` | Lowest Latency | `9` | **Common Score Ranking (Default)** |
| `5` | Hybrid Score | | |

### Profile Settings Sections
Profile Settings mirrors the upstream `client_config.toml` layout across **11 collapsible sections**:

`Identity` • `Security` • `Proxy` • `DNS` • `Resolver` • `Compression` • `MTU` • `Micro-Burst` • `Runtime` • `ARQ` • `Logging`

### Global Settings Defaults

| Setting | Default | Notes |
| :--- | :--- | :--- |
| **Connection Mode** | `VPN` | `VPN` (gVisor TUN) or `Proxy` (SOCKS-only) |
| **Split Tunneling** | Off | Modes: `Only these apps` (`INCLUDE`) / `All except these` (`EXCLUDE`) |
| **Notification Speed** | On | Shows live upload/download speed in the foreground notification |
| **LAN Sharing SOCKS5 Port** | `8090` | Enforced range `1025–65535` (non-root Android limit) |
| **LAN Sharing HTTP Port** | `8091` | Enforced range `1025–65535` (non-root Android limit) |
| **LAN Sharing Auth** | Optional | Both Username &amp; Password required when enabled |

### Supported Import Formats &amp; Schemes
- **Profile URI schemes:** `masterdns://`, `stormdns://`, `cottendns://` (URL-safe or standard Base64 JSON payload)
- **Subscriptions:** `http://` and `https://` URLs returning profile links
- **Config files:** `client_config.toml` (`.toml` MIME / `ACTION_VIEW` intent) and `client_resolvers.txt`

---

## Build From Source

### Prerequisites
- **JDK 17**
- **Android SDK** compatible with `compileSdk 36` &amp; **Android NDK** (`ANDROID_HOME`, `ANDROID_NDK_HOME`)
- **Go 1.25+**
- **`gomobile` &amp; `gobind`** (automatically installed at the pinned version in `android/gomobile.version` by the build scripts)

### 1. Build the Go Mobile AAR

Both build scripts run inside an isolated temporary directory, install the pinned `gomobile`/`gobind` version (`android/gomobile.version`), and **abort if `go.mod` or `go.sum` are modified**. See [android/BUILDING.md](android/BUILDING.md) for details.

**Linux / macOS (Bash):**
```bash
bash ./android/build_go_mobile.sh
```
> **Important:** `android/build_go_mobile.sh` packages source using `git archive HEAD`. Commit any changes under `mobile/` **before** running it, or those changes will not be included in the AAR.

**Windows (CMD / PowerShell):**
```bat
android\build_go_mobile.bat
```
> Copies the working tree into a temporary directory via `robocopy` and outputs `android/app/libs/masterdnsvpn.aar`.

> **AAR Verification Guard:** Every Gradle build runs `:app:verifyMobileAar` before `preBuild`, failing immediately if `android/app/libs/masterdnsvpn.aar` is missing, unreadable, or still contains removed legacy markers (`tun2socks`, `FakeDNS`, `startTunBridge`, `stopTunBridge`, `getTunBandwidth`).

### 2. Build the Debug APK

```bash
cd android
./gradlew :app:assembleDebug
```

Output APKs (split ABIs + universal) are generated under `android/app/build/outputs/apk/debug/`.

### 3. Build a Signed Release APK (Local)

Release tasks require `ANDROID_SIGNING_ENABLED=true` and all four signing environment variables (builds fail fast otherwise):

| Variable | Required | Description |
| :--- | :---: | :--- |
| `ANDROID_SIGNING_ENABLED` | Yes | Must be `true` for any `*Release` Gradle task |
| `ANDROID_KEYSTORE_PATH` | Yes | Absolute path to your `.jks` / keystore file |
| `ANDROID_KEYSTORE_PASSWORD` | Yes | Keystore password |
| `ANDROID_KEY_ALIAS` | Yes | Signing key alias |
| `ANDROID_KEY_PASSWORD` | Yes | Key password |
| `ANDROID_VERSION_NAME` | No | Version name (defaults to `1.0.0`) |
| `ANDROID_VERSION_CODE` | No | Integer version code (defaults to `1`) |

```bash
cd android
./gradlew :app:assembleRelease
```

---

## Testing &amp; Verification

Run the same test suites enforced by CI:

```bash
# Android JVM & Robolectric unit tests (39 test files)
cd android && ./gradlew :app:testDebugUnitTest

# Go core tests (excluding root and top-level gomobile bridge package)
go test $(go list ./... | grep -v -e '^masterdnsvpn-go$' -e '^masterdnsvpn-go/mobile$')

# gVisor TUN bridge tests (explicitly executed in CI)
go test ./mobile/tun/... -v
```

Test coverage includes:
- **Android / Kotlin:** Room DB migrations (`v1 → v2 → v3`) and selection transactions (Robolectric), TOML config generation &amp; import, `ProfileUrlCodec` &amp; `QrCodeUtil`, `SharingServer` / HTTP Basic / SOCKS5 tunnel protocol, `ResolverAnalyzer`, `RuntimeStatsParser`, `ScanStateReducer`, `SubscriptionFetcher`, `GlobalSettingsStore`, `TrafficMonitor`, and localization resource parity across `en`, `fa`, `zh-CN`, and `ru`.
- **Go:** Core protocol, ARQ, compression, encryption, codec, DNS cache/parser, resolver pool/discovery/scoring, and `mobile/tun` gVisor bridge unit &amp; target-guard tests.

---

## CI/CD Workflows

| Workflow | Trigger | Actions &amp; Artifacts |
| :--- | :--- | :--- |
| [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml) | Push / PR to `main`, `master` | Builds Go AAR, builds Debug APK, runs `:app:testDebugUnitTest`, uploads `masterdns-android-debug-universal-apk` and `masterdnsvpn-aar` |
| [`.github/workflows/go-test.yml`](.github/workflows/go-test.yml) | Push / PR to `main`, `master` | Runs upstream Go tests and `go test ./mobile/tun/... -v` |
| [`.github/workflows/release-manual.yml`](.github/workflows/release-manual.yml) | Manual `workflow_dispatch` | Validates SemVer tag, decodes `ANDROID_KEYSTORE_BASE64`, builds AAR + signed split/universal APKs (`masterdnsvpn-HN-<ver>-<abi>-release.apk`), publishes GitHub Release |

---

## Repository Structure

```text
masterdns/
├── android/                     # Gradle Android app (Kotlin, Compose, Hilt, Room v3, DataStore)
│   ├── app/src/main/java/       # UI screens, navigation, services, repositories, utilities
│   ├── app/src/main/res/        # Localized resources (en, fa, zh-CN, ru) & XML configs
│   ├── app/src/test/            # 39 JVM & Robolectric unit test files
│   ├── build_go_mobile.sh       # Linux/macOS isolated gomobile AAR builder
│   ├── build_go_mobile.bat      # Windows isolated gomobile AAR builder
│   ├── gomobile.version         # Pinned gomobile/gobind version
│   └── BUILDING.md              # AAR build notes & verification guard docs
├── mobile/                      # Go gomobile bridge package
│   ├── mobile.go                # Exported Mobile.* API (lifecycle, bandwidth, runtime JSON stats)
│   └── tun/                     # gVisor userspace TUN bridge & Go tests
├── cmd/ & internal/             # Upstream MasterDnsVPN Go core (keep clean from Android edits)
├── docker/ & scripts/           # Upstream server/deployment tooling
├── assets/                      # Project branding (logo.png, masterdnsvpn.png)
├── screenshots/                 # App screenshots (en/, fa/)
├── .github/workflows/           # CI/CD workflows (android-ci, go-test, release-manual)
├── AGENTS.md                    # Repository conventions & contributor invariants
├── LICENSE                      # MIT License
├── readme.md                    # English documentation
├── readme_fa.md                 # Persian (RTL) documentation
├── readme_zh.md                 # Simplified Chinese documentation
└── readme_ru.md                 # Russian documentation
```

---

## Android Permissions

| Permission | Why It Is Needed |
| :--- | :--- |
| `INTERNET` | Establishes encrypted DNS tunnel connections to resolvers and fetches subscriptions |
| `ACCESS_NETWORK_STATE` | Monitors connectivity changes and network availability |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps the VPN tunnel active reliably in the background (Android 14+ compliant subtype declared) |
| `POST_NOTIFICATIONS` | Displays connection status and optional live speed notification |
| `WAKE_LOCK` | Prevents active tunnel traffic from stalling while the device sleeps |
| `CAMERA` *(optional)* | Used exclusively for in-app QR code scanning; devices without cameras are still supported |

`android:allowBackup="false"` is enabled so sensitive profile keys and tunnel configurations are excluded from automatic cloud backups.

---

## Security &amp; Privacy Notes

- Download APK files only from official [GitHub Releases](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/releases) or build them yourself from source.
- Never share your `ENCRYPTION_KEY`, proxy credentials, or raw `client_config.toml` files publicly.
- Redact domains, keys, and sensitive IP details before sharing logs or screenshots in bug reports.
- When enabling **LAN Internet Sharing** on untrusted Wi-Fi networks, always set a strong **Username** and **Password**.
- Note: [SECURITY.md](SECURITY.md) currently uses the default template; until updated, please avoid posting live credentials or exploitable details in public issues.

---

## Troubleshooting

| Issue | Solution |
| :--- | :--- |
| **App not installed / update failed** | Uninstall any older build signed with a different key (e.g., switching between debug and release APKs), then reinstall. |
| **Connected, but no internet** | Check `DOMAINS`, `ENCRYPTION_KEY`, and `DATA_ENCRYPTION_METHOD` match your server. Inspect the **Resolvers** tab to verify active healthy resolvers and **Logs** for handshake errors. |
| **VPN disconnects immediately** | Confirm VPN permission is granted, disable aggressive battery optimization for MDV-HN, and review **Logs** (`Core` + `Android`). |
| **No logs or resolvers appearing** | Ensure a profile is selected and a connection attempt has been started; runtime resolver stats populate once the Go client is running. |
| **TOML / QR / link import fails** | Verify the file uses valid TOML syntax, or the link starts with `masterdns://`, `stormdns://`, or `cottendns://` with valid Base64 JSON. |
| **LAN Sharing port error or 407** | Use ports in `1025–65535` (Android blocks privileged ports `< 1025`). Ensure SOCKS5 and HTTP ports differ and credentials match if auth is enabled. |
| **Build fails: `verifyMobileAar`** | Run `bash ./android/build_go_mobile.sh` (Linux/macOS) or `android\build_go_mobile.bat` (Windows) to generate a fresh `android/app/libs/masterdnsvpn.aar`. |

---

## Contributing

Contributions are welcome! Please follow the repository conventions documented in [AGENTS.md](AGENTS.md):
- Use **conventional commits** (`feat(ui):`, `fix(vpn):`, `chore:`, `docs:`).
- Keep `go.mod` and `go.sum` untouched in Android-side changes.
- Run `./gradlew :app:assembleDebug :app:testDebugUnitTest` and relevant Go tests before opening a PR.
- Reuse the `MdvTokens` design system and `ui/components/mdv/` primitives for UI changes, and keep localization strings updated across supported locales.

---

## Disclaimer

This software is provided for legitimate privacy, research, and network-routing use cases. Users are solely responsible for complying with applicable local laws, network terms of service, and organizational policies.

## License

Released under the **MIT License**. See [LICENSE](LICENSE) for full terms.

## Credits

- **Upstream Core:** [MasterDnsVPN](https://github.com/masterking32/MasterDnsVPN) by [masterking32](https://github.com/masterking32) and contributors
- **Android Client:** [Hidden-Node/MasterDnsVPN-AndroidClient](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient) maintainers and community testers
- **Key Open-Source Libraries:** gVisor, Jetpack Compose, Material 3, Hilt, Room, DataStore, CameraX, ZXing, Gson, and `gomobile`
