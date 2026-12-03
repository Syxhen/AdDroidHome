# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added
- **Session Restore Screen:**
  - Displays a dedicated branded startup screen while reconnecting to a saved AdGuard Home server so the connection form no longer flashes on cold launch, with a delayed **Change server** button if reconnection stalls.
- **Check Host:**
  - Test any domain or pasted URL directly in **Filters** (`GET /control/filtering/check_host`) to see whether it is blocked, allowed, or rewritten.
  - Displays the verdict badge, matched rules with resolved blocklist, allowlist, or custom rule names, plus CNAME and IP answers when rewritten.
- **Quick Settings Tile:**
  - Toggle or pause AdGuard Home DNS protection directly from Android's Quick Settings shade (`AdGuard DNS`), showing live protection status, pause countdown, and active server label.
  - Configurable tap action in **Settings → Quick Settings Tile** (`Pause 5 min`, `Pause 15 min`, `Pause 1 hour`, or `Toggle off`) with one-tap tile addition on Android 13+ (`StatusBarManager.requestAddTileService`), lock-screen unlock gating, and long-press deep-linking into Settings.

### Changed
- **Material 3 1.5.0 & Expressive UI:**
  - Upgraded Jetpack Compose BOM to `2026.12.00` (Material 3 `1.5.0`) and `compileSdk` to Android `37.1`, adopting `MaterialExpressiveTheme` with `MotionScheme.expressive()`.
  - Replaced single-select `FilterChip` rows with connected `FilledTonalToggleButton` groups across Dashboard, Query Log, Filters, and Settings.
  - Migrated list stacks in Query Log, Filters, Blocked Services, Saved Servers, and the server switcher sheet to `SegmentedListItem` groups, and upgraded screen-level loading spinners to `CircularWavyProgressIndicator`.
  - Removed obsolete `ExperimentalMaterial3Api` and `ExperimentalLayoutApi` opt-ins and replaced deprecated `rememberModalBottomSheetState` calls with `rememberBottomSheetState`.

## [1.1.0] - 2026-11-30

Adds multi-server profile management so users can save, label, edit, remove, and switch between multiple AdGuard Home instances without re-entering credentials.

### Added
- **Multi-Server Profiles:**
  - Save, label, edit, and remove multiple AdGuard Home server profiles in Android Keystore–encrypted storage with automatic migration from single-server configs.
  - Switch between saved servers from a top-bar bottom sheet without re-entering credentials, preserving saved profiles on disconnect and checking Android 17 `ACCESS_LOCAL_NETWORK` permission when switching to LAN nodes.
- **Clear DNS Cache:**
  - One-tap **Clear DNS Cache** (`POST /control/cache_clear`) action in Settings → Server Maintenance.

## [1.0.0] - 2026-11-27

First public release of **AdDroid Home**.

### Added
- **Server Connection & Security:**
  - Connect to self-hosted AdGuard Home instances over HTTPS or private-LAN HTTP (`RFC 1918` / link-local / `.local` enforced at the OkHttp layer).
  - Opt-in trust for self-signed homelab TLS certificates plus user-installed root CAs.
  - On-device AES-256-GCM credential encryption backed by Android Keystore.
  - Runtime **Local Network** (`ACCESS_LOCAL_NETWORK`) permission handling for Android 17 (API 37).
- **Interactive Dashboard & Charts:**
  - Live DNS protection master toggle and quick pause actions (`5 min`, `15 min`, `1 hour`) with countdown display.
  - Stats time-range selector (`Default`, `1h`, `6h`, `12h`, `24h`, `7d` capped to the server's configured retention window).
  - Clickable metric cards (**DNS Queries**, **Blocked**, **Avg Latency**, **Safe & Parental**) and clickable **Top Activity** lists (**Blocked**, **Queried**, **Clients**) that drill straight into the filtered Query Log.
  - Touch-interactive **Query Activity** chart with tap/drag scrubbing and **Upstreams** share & latency breakdown.
- **Query Log:**
  - Version-aware status filtering (`reason` / `response_status`), search, cursor-based pagination, query detail bottom sheet, and one-tap **Block / Unblock** rule creation.
- **Filters & Custom Rules:**
  - Global DNS filtering switch, blocklist & allowlist toggle/add/remove, upstream list refresh, and monospace custom filtering rules editor.
- **Blocked Services:**
  - Searchable service catalog with category chips, `Blocked` filter toggle, staged batch updates, and schedule-preserving `PUT /control/blocked_services/update`.
- **Settings & DNS Rewrites:**
  - Toggle **Safe Browsing**, **Parental Control**, and **Safe Search** (master switch plus individual engine chips for Google, Bing, YouTube, DuckDuckGo, Ecosia, Pixabay, and Yandex).
  - Full **DNS Rewrites** CRUD (add, edit, toggle, delete) with backward-compatible support for pre-schema-v31 servers.
  - Confirmation-guarded **Clear Query Log** and **Reset Statistics** maintenance actions.
- **Material 3 Design & Tooling:**
  - Flat Material 3 adaptive launcher icon with Android 13+ monochrome themed icon layer and dynamic color support.
  - Unit test suite covering DTO serialization, repository calls, ViewModel flows, custom rule updates, and LAN security policy.
  - GitHub Actions CI and tag-driven dual-APK release workflow (`addroidhome.apk`, `addroidhome-debug.apk`, `SHA256SUMS.txt`).

[Unreleased]: https://github.com/Syxhen/AdDroidHome/compare/v1.1.0...HEAD
[1.1.0]: https://github.com/Syxhen/AdDroidHome/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/Syxhen/AdDroidHome/releases/tag/v1.0.0
