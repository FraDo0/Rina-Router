# Changelog

All notable changes to Rina Route are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and the project adheres to semantic versioning.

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
