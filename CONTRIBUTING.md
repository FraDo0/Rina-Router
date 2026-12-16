# Contributing to Rina Route

Thanks for taking the time to help. Bug reports, ideas and pull requests are all welcome.

## Before you start

- Search the existing issues first — the problem may already be known or fixed.
- For a bigger idea, open a feature request before writing code, so the design can be
  discussed before the work.
- Security issues must **not** go through the issue tracker. See [SECURITY.md](SECURITY.md).

## Setting up

Requirements: **JDK 17** and the **Android SDK with platform 35** (Android Gradle Plugin 8.5.2,
Gradle 9.6.0, Kotlin 2.0).

```bash
git clone https://github.com/FraDo0/Rina-Router.git
cd Rina-Router

# Point the SDK at your installation (the Gradle project lives in "Rina Route/")
echo "sdk.dir=/path/to/Android/Sdk" > "Rina Route/local.properties"

cd "Rina Route" && ./gradlew :app:assembleDebug
```

`local.properties` is machine-specific and is never committed. The same is true for
`keystore.properties` and any `*.jks` file — see [Signing](#signing-a-release-build).

## Project layout

```
Rina Route/app/src/main/java/com/rinaroute/firewall/
├── apps/       installed-app scanning and per-app icons
├── data/       the Room rules database and the DataStore-backed settings
├── firewall/   the packet engine, the rule manager and the connection logger
├── ui/         Compose screens, components and the theme
└── vpn/        the VpnService, the boot receiver and the VPN state
```

The repository root also holds `design/` (the source artwork), `docs/` (the screenshots used in
the README) and `tools/` (the icon generator and the release scripts).

## Ground rules

- **No telemetry, ever.** The app has no analytics and must not gain any network endpoint of
  its own. If a change needs the network, it better be the user's own traffic.
- **Dead-end TUN stays dead-end.** Packets captured in the tunnel are logged and dropped —
  never written back. Writing them back causes loops, CPU spin and overheating; don't
  reintroduce it.
- **Firewall logic and UI stay decoupled.** Screens talk to ViewModels; ViewModels talk to the
  data layer (`Room`, `DataStore`) and `VpnController`. The packet engine never touches
  Compose.

## Code style

- Kotlin, no wildcards in imports, 4-space indentation.
- Compose first: screens in `ui/`, reusable pieces in `ui/components`.
- Follow the naming already in the file you are editing — private helpers live at the bottom
  of the file.
- Keep the comments about *why* something is done, not about what the next line says.
- Theme colours come from `ui/theme/Color.kt` (Obsidian / Emerald) — no hardcoded colours in
  screens.
- Room entities need a schema version bump and a migration when you change the shape of the
  stored rules.
- Keep commits focused; one logical change per commit.

## Tests

```bash
cd "Rina Route"

./gradlew test                 # unit tests
./gradlew connectedAndroidTest # instrumented tests (needs a device)
```

New logic in the packet engine or the rule manager should come with a unit test. UI-only
changes can be verified on a device; please say in the pull request what you tried.

## Pull requests

1. Branch off `main`.
2. Keep the change focused — one topic per pull request.
3. Fill in the pull request template.
4. Update `CHANGELOG.md` if the change is user-facing.
5. Make sure `./gradlew :app:assembleDebug` succeeds.

## Signing a release build

The release variant reads its signing key from `keystore.properties` in the Gradle project
root (`Rina Route/keystore.properties`):

```properties
storeFile=rina-route-release.jks
storePassword=
keyAlias=rina-route
keyPassword=
```

Copy `keystore.properties.example` to get started. **Never commit the key, the passwords or
`keystore.properties`** — they are already in `.gitignore`. If you need a key of your own:

```bash
keytool -genkeypair -v -keystore rina-route-release.jks -alias rina-route \
        -keyalg RSA -keysize 4096 -validity 10000
```

`tools/create-keystore.sh` (and `tools/create-keystore-from-properties.sh`) do the same thing
interactively and never echo a password.

If `keystore.properties` is missing or points at a keystore that is not there, the release
variant still builds — but the APK is **unsigned**, and the build says so. Never publish an
unsigned build.

## Cutting a release

1. Update `CHANGELOG.md`: rename `[Unreleased]` to the version you are releasing and add an
   empty `[Unreleased]` heading above it.
2. Update `versionName` (and `versionCode`) in `Rina Route/app/build.gradle.kts`.
3. Merge to `main`, then tag: `git tag v1.0.4 && git push origin main --tags`.
4. Run `./tools/build-release.sh` — it builds the signed APK, verifies it and stages
   `release/Rina-Route-v<version>.apk`, `release/SHA256SUMS.txt` and `release/RELEASE_NOTES.md`.
5. Upload the APK and the checksum as assets on the
   [GitHub Releases page](https://github.com/FraDo0/Rina-Router/releases).

> The keystore is the only key that can sign this app. Keep it backed up outside the
> repository — losing it means you can never update the app on a device that already has it
> installed.

## Code of conduct

By participating you agree to abide by the [Code of Conduct](CODE_OF_CONDUCT.md).

## Questions

REPLACE_ME_CONTACT_EMAIL
