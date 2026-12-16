<p align="center">
  <img src="design/Rina-Router.png" width="180" alt="Rina Route logo">
</p>

<h1 align="center">Rina Route</h1>

<p align="center">
  A local VPN app-level firewall for Android: decide, app by app, which software on your
  phone is allowed to reach the internet. Built with Kotlin, Jetpack Compose and Material 3.
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: MIT" src="https://img.shields.io/badge/License-MIT-yellow.svg"></a>
  <a href="https://github.com/FraDo0/Rina-Router/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/FraDo0/Rina-Router?label=Latest%20release&sort=semver"></a>
</p>

---

## What it is

Rina Route is an offline-first firewall that runs as a local VPN on your device. No root, no
cloud, no accounts, no telemetry — every packet is evaluated on-device and nothing about you
ever leaves the phone.

When the shield is armed, Android routes the traffic of **blocked** apps into a local TUN
interface instead of the real network. Rina Route inspects what arrives, attributes it to the
app that sent it, and drops it.

Because dropped packets are never answered, a blocked app doesn't get an error screen — it
simply finds no network.

## How it works

1. **Route** — apps marked *blocked* are steered into a local VPN tunnel (`TUN0`) using
   Android's `VpnService`. No root required.
2. **Inspect** — the packet engine parses every IPv4/IPv6 packet (TCP, UDP, ICMP), resolves the
   owning app by UID, and checks it against your allow/block rules (Room + DataStore).
3. **Drop** — intercepted packets are logged, then dropped. They are **never written back** to
   the tunnel.

## Features

- **Per-app firewall rules** — allow or block internet access for any installed app,
  individually or in bulk
- **Two firewall modes** — *Block Selected* (default-deny only the chosen apps) and *Allow
  Selected* (a strict whitelist)
- **Dead-end tunnel** — captured packets are parsed, attributed and dropped; they never get
  written back, so a blocked app finds no network instead of an error screen
- **Live dashboard** — shield orb to arm and pause the firewall, a rolling **MB/s** throughput
  badge, a 15-second KB/s sparkline and blocked / allowed / total counters
- **Connection logs** — a live packet stream with LIVE / PAUSED freeze and auto-scroll-to-live;
  tap any entry for the packet inspector (destination socket, transport stack, timestamp) and
  toggle that app's rule on the spot
- **IPv6 dual-stack filtering** — toggleable, with the matching entries in the log view
- **Auto-start on boot** — optional, off by default
- **Obsidian / Emerald themes** — dark and light, switchable in-app
- **Nothing leaves the device** — no analytics, no telemetry, no crash reporting, no server

## Screenshots

### Themes & firewall states

| Emerald Theme (Paused) | Emerald Theme (Armed) |
|:----------------------:|:---------------------:|
| ![Emerald Paused](docs/emerald1.jpg) | ![Emerald Armed](docs/emerald2.jpg) |

| Obsidian Theme (Paused) | Obsidian Theme (Armed) |
|:-----------------------:|:----------------------:|
| ![Obsidian Paused](docs/obsidian1.jpg) | ![Obsidian Armed](docs/obsidian2.jpg) |

## Downloads

- **GitHub Releases** — <https://github.com/FraDo0/Rina-Router/releases/latest>
  Each release contains the signed APK and a `SHA256SUMS.txt` checksum file.

## Requirements

- Android 8.0 (API 26) or newer
- A device that supports VPN clients (`VpnService`)
- For development: JDK 17, Android SDK with platform 35

## Building

```bash
# Clone the repository
git clone https://github.com/FraDo0/Rina-Router.git
cd Rina-Router

# Point the SDK at your installation (the Gradle project lives in "Rina Route/")
echo "sdk.dir=/path/to/Android/Sdk" > "Rina Route/local.properties"

# Build the debug APK
cd "Rina Route" && ./gradlew :app:assembleDebug
```

The APK lands in `Rina Route/app/build/outputs/apk/debug/app-debug.apk`. Install it on a
connected device with:

```bash
adb install -r "Rina Route/app/build/outputs/apk/debug/app-debug.apk"
```

### Signing a release build

The release variant reads its signing key from `Rina Route/keystore.properties`, which is
git-ignored. See [CONTRIBUTING.md](CONTRIBUTING.md#signing-a-release-build) for the setup and
for how a release is cut.

## Architecture

```
.
├── Rina Route/                        # Android Studio / Gradle project
│   └── app/src/main/java/com/rinaroute/firewall/
│       ├── apps/                      # installed-app scanning and per-app icons
│       ├── data/                      # Room database, DAOs, DataStore settings
│       ├── firewall/                  # PacketEngine, AppRuleManager, ConnectionLogger
│       ├── ui/                        # Compose screens: dashboard, apps, logs, settings
│       └── vpn/                       # FirewallVpnService (TUN), BootReceiver, VpnController
├── design/                            # source artwork (Rina-Router.png)
├── docs/                              # screenshots used in this README
└── tools/                             # icon generator and release scripts
```

## Key components

### VPN service (`FirewallVpnService`)

Establishes the local TUN interface, reads packets from it, hands them to the packet engine and
keeps the foreground notification alive while the firewall is armed.

### Packet engine (`PacketEngine`)

Parses IPv4/IPv6 packets (TCP, UDP, ICMP), resolves the owning app by UID and asks the rule
manager whether the packet may pass. Blocked packets are logged and dropped — never written
back to the tunnel.

### Rule manager (`AppRuleManager`)

Holds the allow/block decision for a UID in the active mode (*Block Selected* or *Allow
Selected*) and hands it to the engine.

### Connection logger (`ConnectionLogger`)

Keeps the live buffer of connection entries that the Logs tab renders, together with the
counters on the dashboard.

## Tech stack

| Layer | Choice |
|-------|--------|
| Language | Kotlin 2.0, JDK 17 |
| UI | Jetpack Compose (BOM 2024.08.00), Material 3, Navigation Compose |
| Architecture | MVVM (ViewModel + StateFlow), single activity |
| Persistence | Room 2.6.1 (KSP) for rules, DataStore Preferences for settings |
| Async | Kotlin Coroutines |
| Build | Gradle 9.6.0, AGP 8.5.2 |

## Security

- The firewall is local: Rina Route makes no connection of its own, so there is no server and
  no account to compromise.
- Blocked traffic never leaves the device — it is dropped in the tunnel, never forwarded.
- The app collects nothing: no analytics, no telemetry, no crash reporting.

See [SECURITY.md](SECURITY.md) for the security model and how to report a vulnerability, and
[PRIVACY.md](PRIVACY.md) for what is stored and what leaves your device.

## Testing

```bash
cd "Rina Route"

# Run unit tests
./gradlew test

# Run instrumented tests (requires device/emulator)
./gradlew connectedAndroidTest
```

The project does not ship automated tests yet — the commands are here for the ones that follow.

## Contributing

Pull requests are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md) and the
[Code of Conduct](CODE_OF_CONDUCT.md).

## License

MIT License — see [LICENSE](LICENSE) for details.

## Developer

**Francis Bayanado**
GitHub: [@FraDo0](https://github.com/FraDo0)

## Acknowledgments

- Android `VpnService` API documentation
- Kotlin Coroutines for async flow control
- Jetpack Compose & Material 3 for the UI
- Room and DataStore for local persistence
