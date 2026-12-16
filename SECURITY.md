# Security Policy

## Supported versions

| Version | Supported |
|---------|-----------|
| 1.0.x   | Yes      |
| < 1.0   | No       |

## Reporting a vulnerability

Please report security issues privately. **Do not open a public issue for a vulnerability.**

**Preferred — GitHub private vulnerability reporting:**
<https://github.com/FraDo0/Rina-Router/security/advisories/new>

**Email:** REPLACE_ME_SECURITY_EMAIL

If private reporting is not enabled on the repository yet, use the email address above.

### What to include

- The version of Rina Route and the Android build
- The steps to reproduce, and what you expected to happen
- The relevant lines from the Logs tab (they hold addresses, ports and app names only — never
  credentials)
- Whether the firewall was armed or paused, and which mode (*Block Selected* or *Allow
  Selected*) was active

### What to expect

| Stage | Target time |
|-------|-------------|
| Acknowledgement | 3 days |
| First assessment | 10 days |
| Fix or mitigation plan | 30 days |

I will keep you updated while the report is being worked on, and credit you in the release
notes unless you would rather stay anonymous. Please give me a reasonable amount of time to
release a fix before disclosing the issue publicly.

## Security model

Understanding what the app does and does not protect is part of using it safely.

- **The firewall is local.** Rina Route runs a `VpnService` on your device and makes no
  connection of its own — there is no server, no account and no endpoint. There is nothing
  remote to compromise.
- **Blocked traffic never leaves the device.** Captured packets are parsed, logged and dropped
  in the tunnel; they are never written back to the interface, so the app never forwards a
  packet on a blocked app's behalf.
- **Allowed traffic is not read any further.** A packet your rules allow is handed back to
  Android's networking stack. Rina Route does not open the payload of your traffic, decrypt
  anything or log content — only the header fields shown in the packet inspector.
- **Your rules are yours.** Allow/block rules live in a Room database in the app's private
  storage and settings in DataStore. Nothing is uploaded, and nothing is shared with other
  apps.
- **The log buffer** keeps the recent connection entries in memory only. It is cleared by
  *Clear Logs & Counters* in the Settings tab and is never written to disk.
- **The installed-app list** is read locally to map UIDs to app names and icons. The
  `QUERY_ALL_PACKAGES` permission is used for exactly that, and the list never leaves the
  device.
- **The signing key** is not part of the app. It lives on the maintainer's machine, is never
  committed and is excluded from the repository by `.gitignore`.
