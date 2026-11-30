# Security Policy

## Supported Versions

Security fixes are released for the latest stable version of **AdDroid Home**:

| Version | Supported |
| ------- | --------- |
| Latest (`1.x`) | Yes |
| Older releases | No |

## Reporting a Vulnerability

Please **do not** report security vulnerabilities through public GitHub Issues.

Instead, use GitHub's private vulnerability reporting channel:
- Open the [Security Advisories](https://github.com/Syxhen/AdDroidHome/security/advisories/new) page on this repository to submit a private report.

Include as much detail as possible so the issue can be reproduced and fixed promptly:
- Affected app version and Android version
- Steps to reproduce or proof-of-concept
- Potential impact (e.g., credential exposure, TLS validation bypass, cleartext traffic leak)

## Security Model & Scope

AdDroid Home is a client-only app that communicates directly with your self-hosted AdGuard Home server without third-party telemetry or cloud relays. Key security guarantees include:

- **Encrypted local credentials:** Server profiles and credentials are encrypted at rest with AES-256-GCM using Android Keystore (`addroid_home_secure_prefs.xml`) and excluded from Android cloud backups and device transfers.
- **Cleartext HTTP restrictions:** Plain HTTP is blocked by default for public hostnames and restricted at the OkHttp layer to private/LAN targets (`RFC 1918`, link-local, loopback, and `.local` hosts).
- **TLS validation:** Standard system and user-installed root CAs are validated by default; trusting self-signed certificates is strictly opt-in per server profile.
- **Local network access:** Requests `ACCESS_LOCAL_NETWORK` at runtime on Android 17 (API 37+) when connecting to LAN hosts.
- **Verifiable builds:** Release workflows publish `SHA256SUMS.txt` alongside release APKs and disable the AGP `dependenciesInfo` block.

Reports that demonstrate a bypass of any of the guarantees above are especially welcome.
