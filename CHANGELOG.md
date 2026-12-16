# Changelog

All notable changes to Rina Route are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and the project adheres to semantic versioning.

<!--
To cut the next release: rename the heading below to "## [x.y.z] — YYYY-MM-DD" and add an
empty "## [Unreleased]" heading above it with nothing under it.
-->

## [Unreleased]

## [1.0.4] — 2026-12-16

### Changed
- **Release documentation restyled** — the README, Code of Conduct, Contributing,
  Security and Privacy guides now follow the Rina Proxy house style, and the
  contact address is filled in for contributions and security reports.
- **Play Store icon regenerated** — `play-store-icon-512.png` is now produced
  from the current logo artwork by `tools/generate_launcher_icons.py`, so the
  listing icon and the in-app logo can no longer drift apart.
- Version card reads *Rina Route v1.0.4 · Developed By: FraDo*
  (`versionName` 1.0.4, `versionCode` 5).

### Internal
- Local prototype files moved into the git-ignored `local/` folder so the
  tracked tree only holds what the project actually ships.

## [1.0.3] — 2026-12-16

### Changed
- **The new logo now appears inside the app** — the header emblem next to the
  app name and the icon in the settings version card both use the Rina Route
  logo tile instead of the old shield / info glyphs.
- Version card reads *Rina Route v1.0.3 · Developed By: FraDo*
  (`versionName` 1.0.3, `versionCode` 4).

## [1.0.2] — 2026-12-16

### Added
- **New app logo** — the launcher icon was redesigned as a dedicated
  Rina Route mark (rounded-square tile, transparent PNG) and shipped for every
  density: adaptive icon (Android 8+) with a themed-icon (monochrome) layer,
  plus legacy square and round icons for older launchers.
- **Signed release builds** — release APKs are now signed with a project
  keystore and published on GitHub Releases with a SHA-256 checksum file.

### Changed
- Release builds now run R8 code shrinking and resource shrinking.
- Version card reads *Rina Route v1.0.2 · Developed By: FraDo*
  (`versionName` 1.0.2, `versionCode` 3).

## [1.0.1] — 2026-12-15

### Added
- **MB/s throughput metric** on the dashboard — a rolling 3-second byte total,
  with the sparkline now plotting KB/s per second (per-packet byte sizes are
  captured by the packet engine).
- **Auto-scroll-to-live** in the Logs tab — while the LIVE toggle is on, the
  list stays pinned to the newest entry; pausing freezes it wherever you
  scrolled.
- Packet detail bottom sheet with destination socket, transport/stack and
  intercept timestamp, plus in-place per-app rule toggle.
- Obsidian / Emerald dual-theme UI reskin across all screens (dark + light),
  with tactile press feedback, sonar/orb shield animation and a glass bottom
  dock.
- Bulk allow/block actions and counted filter pills in the Apps tab.

### Changed
- Version card reads *Rina Route v1.0.1 · Developed By: FraDo*
  (`versionName` 1.0.1, `versionCode` 2).

## [1.0.0] — 2026-11-01

### Added
- Initial release.
- Dead-end TUN firewall engine: blocked apps are routed into a local VPN
  tunnel, their IPv4/IPv6 packets parsed and attributed per-UID, then logged
  and dropped (never written back).
- Per-app allow/block rules with two firewall modes: *Block Selected*
  (blacklist) and *Allow Selected* (whitelist).
- Live connection log with searchable, filterable history.
- Dashboard counters (total / allowed / blocked) and mode switch.
- IPv6 dual-stack routing toggle and auto-start on boot.
- Room-backed rules, DataStore-backed preferences.
