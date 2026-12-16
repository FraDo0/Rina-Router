# Privacy Policy

**Rina Route collects nothing. There is no analytics, no telemetry, no crash reporting and no
advertising.**

Last updated: 2026-12-16

## What the app does with your data

| Data | Where it goes |
|------|---------------|
| Firewall rules (app, allow/block) | Stored only on your device, in the app's private storage (Room database) |
| Settings (mode, IPv6 toggle, auto-start) | Stored only on your device (DataStore) |
| Traffic you allow through the app | Goes straight to the network, exactly as it would without Rina Route — the app operates no server and never sees it |
| Traffic you block | Parsed on the device, logged, then dropped. It never leaves the device |
| Log entries (addresses, ports, app, timestamps) | Held in memory only, never written to disk, cleared by *Clear Logs & Counters* in the Settings tab |

## What the app never does

- It never sends your data to the developer or to any third party.
- It never uploads your rules, settings or logs anywhere.
- It never includes a crash reporter, an analytics SDK or an advertising SDK.
- It never asks for the "installed apps" permission for anything other than listing the apps
  you can set a rule for.

## Permissions and why they are needed

| Permission | Why |
|------------|-----|
| `BIND_VPN_SERVICE` | Runs the local filtering tunnel |
| `QUERY_ALL_PACKAGES` | Lists installed apps so you can set rules per app |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps the firewall alive while it is armed (Android's requirement for VPN apps) |
| `POST_NOTIFICATIONS` | To show the "shield armed" status notification |
| `RECEIVE_BOOT_COMPLETED` | Only if you enable auto-start on boot |

## Backups

Your rules and settings live in the app's private storage and follow the system backup
settings of your device. They contain no credentials and no data about you.

## Children

Rina Route is not directed at children and collects no personal information from anyone.

## Changes to this policy

Material changes will be published in the repository and in the release notes of the version
that introduces them.

## Contact

Questions about this policy: REPLACE_ME_PRIVACY_EMAIL

The published version of this policy lives at: REPLACE_ME_PRIVACY_URL

<!--
For Google Play and F-Droid this file has to be reachable at a public URL.
Either publish this file as a GitHub Pages site, or point the links above at an existing
page that hosts the same text.
-->
