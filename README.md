# Rina Route

**Local VPN app-level firewall for Android** — decide, app by app, which software on your phone is allowed to reach the internet.

v1.0.2 · Developed By: FraDo

---

## What it is

Rina Route is an offline-first firewall that runs as a local VPN on your device. No root, no cloud, no accounts, no telemetry — every packet is evaluated on-device and nothing about you ever leaves the phone.

When the shield is armed, Android routes the traffic of **blocked** apps into a local TUN interface instead of the real network. Rina Route inspects what arrives, attributes it to the app that sent it, and drops it.

## How it works

1. **Route** — Apps marked *blocked* are steered into a local VPN tunnel (`TUN0`) using Android's `VpnService`. No root required.
2. **Inspect** — The packet engine parses every IPv4/IPv6 packet (TCP, UDP, ICMP), resolves the owning app by UID, and checks it against your allow/block rules (Room + DataStore).
3. **Drop** — Intercepted packets are logged, then dropped. They are **never written back** to the tunnel.

Because dropped packets are never answered, a blocked app doesn't get an error screen — it simply finds no network.

## Features

- **Per-app firewall rules** — allow or block internet access for any installed app, individually or in bulk
- **Two firewall modes** — *Block Selected* (default-deny only the chosen) and *Allow Selected* (strict whitelist)
- **Live dashboard** — shield orb to arm/pause, rolling **MB/s throughput** badge, 15-second KB/s sparkline, blocked/allowed/total counters
- **Connection logs** — live packet stream with LIVE/PAUSED freeze and auto-scroll-to-live; tap any entry for the packet inspector (destination socket, transport stack, timestamp) and toggle its app's rule on the spot
- **IPv6 dual-stack** filtering (toggleable)
- **Auto-start on boot** (toggleable)
- **Obsidian / Emerald themes** — dark and light, switchable in-app
- **No internet permission abuse** — the app itself collects nothing and phones home nowhere

## App showcase

| Theme | Not connected | Connected |
| --- | --- | --- |
| **Emerald** | <img src="docs/emerald1.jpg" width="250" alt="Emerald theme, firewall paused"> | <img src="docs/emerald2.jpg" width="250" alt="Emerald theme, shield armed"> |
| **Obsidian** | <img src="docs/obsidian1.jpg" width="250" alt="Obsidian theme, firewall paused"> | <img src="docs/obsidian2.jpg" width="250" alt="Obsidian theme, shield armed"> |

## Tech stack

| Layer | Choice |
| --- | --- |
| Language | Kotlin 2.0, JDK 17 |
| UI | Jetpack Compose (BOM 2024.08.00), Material 3, Navigation Compose |
| Architecture | MVVM (ViewModel + StateFlow), single-activity |
| Persistence | Room 2.6.1 (KSP) for rules, DataStore Preferences for settings |
| Async | Kotlin Coroutines |
| Images | Coil 2.7 |
| Build | Gradle 9.6.0, AGP 8.5.2 |

## Project structure

```
.
├── Rina Route/                       # Android Studio project
│   └── app/src/main/java/com/rinaroute/firewall/
│       ├── apps/                     # installed-app scanning
│       ├── data/                     # Room database, DAOs, DataStore
│       ├── firewall/                 # PacketEngine, AppRuleManager, ConnectionLogger
│       ├── ui/                       # Compose screens: dashboard, apps, logs, settings
│       └── vpn/                      # FirewallVpnService (TUN), BootReceiver
├── design/                           # source artwork (Rina-Router.png)
├── docs/                             # screenshots used in this README
└── tools/                            # icon generator + release scripts
```

## Building

Requirements: JDK 17 and the Android SDK (API 35).

```bash
# point local.properties at your SDK (or set ANDROID_HOME)
echo "sdk.dir=/path/to/Android/Sdk" > local.properties

# debug build
./gradlew :app:assembleDebug

# APK lands here
Rina Route/app/build/outputs/apk/debug/app-debug.apk
```

Install on a connected device:

```bash
adb install -r "Rina Route/app/build/outputs/apk/debug/app-debug.apk"
```

## Release build (signed APK)

Release APKs are signed with a keystore you own. The credentials never enter
git — they live in `Rina Route/keystore.properties`, which is git-ignored.

**1. Create the keystore + signing config** (one command; you type the
passwords, they are never echoed or written to your shell history):

```bash
./tools/create-keystore.sh          # Linux / macOS
# or: powershell -ExecutionPolicy Bypass -File tools\create-keystore.ps1
```

It writes two git-ignored files next to the Gradle build files:

| File | What |
| --- | --- |
| `Rina Route/rina-route-release.jks` | the keystore (4096-bit RSA, 27-year validity) |
| `Rina Route/keystore.properties` | `storeFile` / `storePassword` / `keyAlias` / `keyPassword` |

Do it by hand instead? Copy `keystore.properties.example` → `keystore.properties`
and fill in the four values, then create the keystore with `keytool`:

```bash
keytool -genkeypair -v \
  -keystore "Rina Route/rina-route-release.jks" \
  -alias rina-route \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -storetype JKS
```

**2. Build and stage:**

```bash
./tools/build-release.sh          # Linux / macOS
# or: powershell -ExecutionPolicy Bypass -File tools\build-release.ps1
```

This produces:

| File | Purpose |
| --- | --- |
| `release/Rina-Route-v1.0.2.apk` | the signed, installable APK |
| `release/SHA256SUMS.txt` | checksum for users to verify the download |
| `release/RELEASE_NOTES.md` | the CHANGELOG section for this version |

If `keystore.properties` is missing or points at a keystore that isn't there,
the build still succeeds but the APK is **unsigned** — the build prints a
warning and names the file `app-release-unsigned.apk`.

**3. Publish:** commit the source changes, tag the version, push, then upload
the APK and `SHA256SUMS.txt` as assets on the
[GitHub Releases page](https://github.com/FraDo0/Rina-Router/releases).

> `keystore.properties`, `*.jks`, `*.keystore` and `release/` are git-ignored.
> Keep the keystore backed up outside the repository — losing it means you can
> never update the app on a device that already has it installed.

## Usage

1. Launch **Rina Route** and grant the VPN permission when prompted.
2. Tap the shield orb to arm the firewall.
3. Open the **Apps** tab and mark which apps get internet (or don't, depending on mode).
4. Pick the mode in **Settings** — *Block Selected* (default) or *Allow Selected* (strict).
5. Watch live traffic in **Dashboard** and drill into individual connections in **Logs**.

## Permissions & privacy

| Permission | Why |
| --- | --- |
| `BIND_VPN_SERVICE` | Runs the local filtering tunnel |
| `QUERY_ALL_PACKAGES` | Lists installed apps so you can set rules per app |
| `FOREGROUND_SERVICE` (+ special use) | Keeps the firewall alive while armed |
| `POST_NOTIFICATIONS` | Shows the persistent "shield armed" notification |
| `RECEIVE_BOOT_COMPLETED` | Optional auto-start on boot |

Rina Route has no analytics, no ads, no network endpoints of its own. Rules, logs and counters live only on your device.

## License

Released under the [MIT License](LICENSE) · © 2026 FraDo
