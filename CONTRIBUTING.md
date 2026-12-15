# Contributing to Rina Route

Thanks for looking at the project. Short version: keep it offline-first,
on-device, and minimal.

## Ground rules

- **No telemetry, ever.** The app has no analytics and must not gain any
  network endpoint of its own. If a change needs the network, it better be
  the user's own traffic.
- **Dead-end TUN stays dead-end.** Packets captured in the tunnel are
  logged and dropped — never written back. Writing them back causes loops,
  CPU spin and overheating; don't reintroduce it.
- **Firewall logic and UI stay decoupled.** Screens talk to ViewModels;
  ViewModels talk to the data layer (`Room`, `DataStore`) and
  `VpnController`. The packet engine never touches Compose.

## Building

See the [README](README.md#building). In short: JDK 17, Android SDK 35,
`./gradlew :app:assembleDebug`.

## Testing changes

- Build and install the debug APK with `adb install -r`.
- Exercise both firewall modes (*Block Selected* and *Allow Selected*) —
  rule evaluation differs between them.
- Toggle IPv6 routing off and confirm no IPv6 entries leak into the logs.
- Check the app with the firewall both armed and paused; the paused state
  must never log or drop.

## Code style

- Kotlin, following the official [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html).
- Compose UI: single-column `Material 3` components, theme colors from
  `ui/theme/Color.kt` tokens (Obsidian / Emerald) — no hardcoded colors in
  screens.
- Keep commits focused; one logical change per commit.

## Submitting

Fork, branch, commit, open a pull request with a short description of what
changed and why. By contributing you agree your work is released under the
project's [MIT License](LICENSE).
