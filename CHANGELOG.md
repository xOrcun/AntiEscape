# Changelog

All notable changes to AntiEscape. Versions follow [Semantic Versioning](https://semver.org/).
The release workflow uses the section of the tagged version as the release notes.

## [2.0.0]

The biggest update so far. Your `config.yml`, language files and `webhook.yml` are updated automatically on first start: new settings are added and your own values are kept.

### Requirements
- Spigot, Paper or Purpur **1.16.5 – 26.x**, and **Folia**.
- Java 8 or newer (whatever your server version needs).
- The SQLite and MySQL drivers are no longer inside the jar. The server downloads them once on first start, so it needs internet access the first time.

### New
- **Folia support.** Teleports, timers, freezes and GUIs run on the right region thread.
- **Anti-cheat alerts.** Grim and Vulcan flags show up for staff with clickable [Take into control] and [Teleport] buttons. Players can be flagged automatically after a threshold.
- **Ban evasion checks** against LiteBans and AdvancedBan, in addition to AntiEscape's own records.
- **Player reports.** `/report <player> <reason>` with a cooldown and duplicate checks, a staff queue GUI (`/control reports`) and Discord notifications. A player's open reports are resolved when their control ends.
- **Staff menu.** `/control menu` (or just `/control`) opens one GUI for controls, reports, flagged and suspicious players.
- **Control transcripts.** Every control session's chat and actions are saved to `transcripts/` and can be posted to Discord as a file.
- **Client detection.** Shows each player's client brand (Fabric, Forge, Lunar…) and alerts staff about blocked brands or mod channels.
- **Developer API.** `AntiEscapeAPI` plus `ControlStartEvent`, `ControlEndEvent`, `PlayerFlaggedEvent` and `PlayerReportEvent`. Available on JitPack.
- **PlaceholderAPI** placeholders, including `open_reports` and `client`.
- **Control tools:**
  - `/control gui` shows the player's inventory and ender chest (read-only);
  - `/control transfer` hands a control over to another staff member;
  - `/control evidence` saves the player's state as evidence;
  - `/control ask` sends prepared questions;
  - `/control freeze` freezes a player without teleporting;
  - `/control flag` marks a player for watching;
  - `/control alts` lists accounts on the same IP.
- Bossbar countdown, freeze effects and configurable sounds during a control.
- Silent mode: a control can be taken without broadcasting it.
- **SQLite / MySQL** storage for control history.
- **BungeeCord / Velocity** cross-server staff alerts.
- Selectable IP lookup provider, with a privacy section in the README.
- Usage statistics can be turned off in `config.yml`, and the README explains what is sent.

### Fixed
- VPN detection now uses a real lookup service. It used to guess.
- Country blocking (`blocked-countries` / `allowed-countries`) now actually blocks players.
- Notes added while a player was offline could not be read back.
- Ban durations written in minutes (`m`) were treated as the wrong unit.
- The time-limit auto-release did not always release the player.
- Discord embed settings in `webhook.yml` were ignored for movement, command, chat, damage and item events.
- Language keys named `yes` / `no` lost their custom values during migration and in placeholders.
- Servers running with a Turkish system language: the blindness freeze effect and the "time limit" transcript
  reason did not work (`i` / `İ` case conversion), and locations were written with decimal commas.
- `/control violations clear` did not clear anything, and violation lookups were case-sensitive.

### Removed
- Unused legacy classes.

## [1.4.1-Beta]

See the [GitHub release](https://github.com/xOrcun/AntiEscape/releases/tag/1.4.1-Beta).
