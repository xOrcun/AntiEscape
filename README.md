<div align="center">

# 🛡️ AntiEscape

**Advanced player control, interrogation & anti‑cheat security suite for Minecraft.**

Freeze suspects, interrogate them in an isolated chat, inspect their inventory, capture evidence — and shut down alts, VPNs and ban evaders before they hurt your server.

[![Release](https://img.shields.io/github/v/release/xOrcun/AntiEscape?style=flat-square)](https://github.com/xOrcun/AntiEscape/releases)
[![License](https://img.shields.io/github/license/xOrcun/AntiEscape?style=flat-square)](LICENSE)
[![Stars](https://img.shields.io/github/stars/xOrcun/AntiEscape?style=flat-square)](https://github.com/xOrcun/AntiEscape/stargazers)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.16.5%E2%80%9326.x-brightgreen?style=flat-square)](https://www.spigotmc.org/) [![Folia](https://img.shields.io/badge/Folia-supported-blue?style=flat-square)](https://papermc.io/software/folia)
[![Discord](https://img.shields.io/badge/Discord-Join-7289DA?style=flat-square&logo=discord&logoColor=white)](https://orcunozturk.com/discord)

**🌍 Language:** **English** · [Türkçe](README_TR.md)

</div>

---

## 🎯 What is AntiEscape?

AntiEscape is a **staff moderation & security toolkit**. When a player is suspected of cheating, a staff member takes them into **control** — the suspect is frozen, isolated in a private chat, and questioned. If they log out to escape, they get auto‑banned. Around this core, AntiEscape adds a full **anti‑cheat security layer**: alt detection, VPN/proxy & country blocking, ban‑evasion alerts, and suspicious‑activity monitoring.

Everything is **configurable**, **multi‑language (EN/TR)**, and integrates with **Discord, PlaceholderAPI, SQLite/MySQL and BungeeCord/Velocity**.

---

<!-- Preview is hidden until real screenshots are in assets/ (file names: assets/README.md).
## 📸 Preview

> _The images below are placeholders. Drop your own screenshots into the `assets/` folder (keeping these names), or replace the links._

|  |  |
|:---:|:---:|
| ![Taking a suspect into control](assets/preview-control.png)<br>**Taking a suspect into control** | ![Private control chat](assets/preview-chat.png)<br>**Private interrogation chat** |
| ![Read-only inventory viewer](assets/preview-gui.png)<br>**Read‑only inventory viewer** | ![Boss-bar countdown](assets/preview-bossbar.png)<br>**Boss‑bar countdown & auto‑release** |
| ![Discord webhook embeds](assets/preview-discord.png)<br>**Discord webhook embeds** | ![Alt & IP detection](assets/preview-alts.png)<br>**Alt & IP detection** |
-->

## ✨ Features

### 🔒 Control & Interrogation
- **Full control** — freeze movement, teleport, flight, sneaking, sprinting, item drops, commands and combat all at once
- **Lightweight freeze** (`/control freeze`) — pin a player in place without full control (chat stays free)
- **Isolated control chat** — a private channel between staff and suspect, with a spy view for other staff
- **Inventory viewer** (`/control gui`) — read‑only look at a player's inventory, armor & off‑hand
- **Evidence snapshots** (`/control evidence`) — dump inventory, location, health & IP to a timestamped file
- **Control transcripts** — every session's chat, questions and outcome saved to `transcripts/` and posted to Discord as a file
- **Preset questions** (`/control ask`) — fire configurable interrogation questions at the suspect
- **Session transfer** (`/control transfer`) — hand an active session to another staff member
- **Time limits** — auto‑release after a set duration, with a **boss‑bar countdown** and warning title/sound
- **Freeze effects** — optional blindness/slowness while controlled (configurable)
- **Notes, history & stats** per player

### 🛡️ Security & Anti‑Alt
- **Persistent IP history** — remembers every account seen on each IP, across restarts
- **Alt detection** (`/control ip <player/ip>`) — list every account that has shared an IP
- **Ban‑evasion alerts** — warns staff when a joining player shares an IP with a banned account; sees vanilla, **LiteBans** and **AdvancedBan** bans
- **Real VPN / proxy detection** — via [ip‑api.com](https://ip-api.com/) or [proxycheck.io](https://proxycheck.io/), your choice ([privacy](#-ip-lookups--privacy))
- **Country blocking** — allow‑list or block by country code
- **Watch flags** (`/control flag`) — mark a suspicious player; staff are alerted when they rejoin
- **Staff menu** — plain `/control` opens one GUI for active controls, reports, flagged, suspicious and all players, with one-click take / teleport / inventory / evidence
- **Player reports** — `/report <player> <reason>` for everyone; staff get a clickable alert and a GUI queue (`/control reports`), also posted to Discord
- **Client detection** — see the client brand (vanilla, Fabric, Forge, Lunar…) and mod channels in `/control gui`, evidence and transcripts; optional alerts for brands/channels you list
- **Grim & Vulcan integration** — when a player racks up anti-cheat flags, staff get a clickable **[Take into control]** alert
- **Suspicious activity** — rapid movement / command / chat / combat detection
- **Auto‑ban with escalation** — repeat offenders get progressively longer bans
- **Whitelist** — trusted players bypass security checks
- **Max accounts per IP** limiting

### 🗄️ Storage & Network
- **Flexible storage** — control history in **YAML**, **SQLite** (zero setup) or **MySQL** (`storage.type`)
- **BungeeCord / Velocity** — relay auto‑ban, ban‑evasion and flagged‑join alerts to staff on **all** servers

### 🔗 Integrations
- **Discord webhooks** — rich, fully customizable embeds for control, security & activity events
- **PlaceholderAPI** — expose control/security status anywhere
- **bStats & mStats** — anonymous usage statistics, can be turned off ([details](#-usage-statistics)) · **Update checker** built in

### 🌍 Localization
- **English & Turkish** out of the box, every message editable
- **Dynamic command aliases** — add your own (`/ae`, `/anti`, `/kontrol` …)

---

## 🚀 Quick Start

**Requirements**
- Spigot / Paper **1.16.5 – 26.x**, and **Folia** (every build is started on Paper 1.16.5, 1.21.11, 26.4 and Folia 26.3 in CI)
- **Java 8+**
- *Optional:* PlaceholderAPI, a ban plugin (for custom `tempban` commands), MySQL (for networks)

**Install**
1. Download the latest JAR from [Releases](https://github.com/xOrcun/AntiEscape/releases)
2. Drop it into your server's `plugins/` folder
3. Restart the server
4. Set the control area & return point:
   ```
   /control set area       # stand where suspects should be held
   /control set return     # stand where they return after release
   ```
5. Edit `config.yml` / `lang/` to taste, then `/control reload`

**Updating:** replace the JAR and restart. New settings and messages are added to your `config.yml`, language file and `webhook.yml` automatically; your own values are kept and the old files are backed up to `plugins/AntiEscape/backups/`.

---

## 🎮 Commands

Main command: `/control` — aliases `/anti`, `/antiescape`, `/ae` (and `/kontrol` in Turkish).

### Control & Interrogation
| Command | Description |
|---|---|
| `/control` · `/control menu` | Staff main menu (GUI). Set `staff-menu.open-on-empty-command: false` to show help instead |
| `/control take <player>` | Put a player under full control |
| `/control end <player> [ban]` | Release, or ban the player |
| `/control freeze <player>` | Lightweight freeze (no teleport) |
| `/control chat [join <player>\|leave]` | Join/leave control chat |
| `/control gui <player>` | Read‑only inventory view |
| `/control evidence <player>` | Save a state snapshot to file |
| `/control ask <player> [number]` | Send a preset interrogation question |
| `/control transfer <staff>` | Transfer your session to another staff |
| `/control reports` | Queue of open player reports (GUI) |
| `/report <player> <reason>` | **Players:** report someone to staff (alias `/aereport`) |

### Records
| Command | Description |
|---|---|
| `/control history <player>` | Control history |
| `/control notes <player> [add/clear/list] [note]` | Manage notes |
| `/control stats [player]` | Player / global statistics |

### Security
| Command | Description |
|---|---|
| `/control ip <player/ip>` | Accounts sharing an IP (by player **or** IP) |
| `/control flag <player/list/remove> [reason]` | Watch‑flag a player |
| `/control whitelist <player> [add/remove/list] [reason]` | Manage whitelist |
| `/control suspicious <player> [clear]` | Suspicious‑activity count |
| `/control violations <player> [clear]` | Violation count |

### Locations & System
| Command | Description |
|---|---|
| `/control set <area/return>` · `/control delete <area/spawn>` | Manage control locations |
| `/control logs <list/clear/clear-all>` | Manage log files |
| `/control discord test` | Test the Discord webhook |
| `/control reload` · `/control version` · `/control help` | System commands |

---

## 🔐 Permissions

| Node | Grants |
|---|---|
| `antiescape.general` | All staff commands |
| `antiescape.chat` | Access to control chat |
| `antiescape.update.notify` | Update notifications on join |
| `antiescape.bypass.cooldown` | Bypass the control command cooldown |
| `antiescape.report` | Use `/report` (everyone by default) |

---

## 🧩 PlaceholderAPI

| Placeholder | Returns |
|---|---|
| `%antiescape_controlled%` | Yes/No — under control |
| `%antiescape_whitelisted%` | Yes/No — security whitelisted |
| `%antiescape_violations%` | Security violation count |
| `%antiescape_suspicious%` | Suspicious activity count |
| `%antiescape_escape_attempts%` | Escape attempts during control |
| `%antiescape_client%` | Client brand the player reported (e.g. `vanilla`, `fabric`) |
| `%antiescape_open_reports%` | Number of open player reports |

---

## 🗄️ Storage

```yaml
storage:
  type: "yaml"   # yaml | sqlite | mysql
  mysql:
    host: "localhost"
    port: 3306
    database: "antiescape"
    username: "root"
    password: ""
```
- **yaml** — zero setup (default)
- **sqlite** — single `data/antiescape.db` file, no server needed
- **mysql** — shared database, recommended for BungeeCord/Velocity networks

> SQLite and MySQL drivers are downloaded by the server on first start (Spigot/Paper **1.16.5+**, internet needed once). If they can't be loaded, AntiEscape falls back to YAML and tells you in the console.

## 🌐 BungeeCord / Velocity

```yaml
bungeecord:
  enabled: false   # set true on each backend server
```
When enabled, **auto‑ban**, **ban‑evasion** and **flagged‑join** alerts are broadcast to staff across your entire network.

---

## 🔗 Discord

Configure `webhook.yml` with your webhook URL to receive fully customizable embeds for control start/end, escapes, security bans and player activity. Delivery is asynchronous — no lag on your main thread.

---

## 📊 Usage Statistics

AntiEscape sends anonymous usage statistics so the developer can see how many servers use it and on which versions. It goes to two services: [bStats](https://bstats.org/) and **mStats**, AntiEscape's own statistics service.

| Sent | Never sent |
|---|---|
| Plugin version, Minecraft version, server software | Player names or UUIDs |
| Online player count | IP addresses |
| OS name & architecture, CPU core count, Java version | Chat, commands or config values |
| A random server ID (stored in `data/mstats.yml`) | |

mStats sends once every 30 minutes. To turn either off, set it to `false` in `config.yml` and restart:

```yaml
metrics:
    bstats: false
    mstats: false
```

---

## 🌍 IP Lookups & Privacy

VPN/proxy detection and country blocking need to look up a player's IP address with an outside service. **Both are off by default**, so out of the box no IP address leaves your server. When you turn either on, each joining player's IP is sent to the service you choose (once per IP; results are cached).

| `ip-lookup.provider` | Notes |
|---|---|
| `ip-api` (default) | [ip-api.com](https://ip-api.com/) — free, no key, 45 lookups/min. HTTP only and **non-commercial use only**. |
| `proxycheck` | [proxycheck.io](https://proxycheck.io/) — HTTPS, commercial use allowed. 100 lookups/day without a key, 1000/day with a free key. |
| `none` | Never sends IP addresses anywhere. VPN detection and country blocking stay off. |

```yaml
advanced-security:
    ip-lookup:
        provider: "proxycheck"
        api-key: "your-free-key"
```

If your server has a privacy policy, mention that player IPs are checked with this service.

**Control transcripts** contain the chat between staff and the suspect. They are saved in `plugins/AntiEscape/transcripts/` and, if a webhook is set, posted to your Discord channel. Turn either off under `advanced-control.transcripts` in `config.yml`.

---

## 🛡️ Anti-Cheat Integration

AntiEscape works **alongside** your anti-cheat: the anti-cheat catches suspects, AntiEscape interrogates them. With [Grim](https://grim.ac) or Vulcan installed, AntiEscape counts their flags; when a player gets too many in a short time, staff see:

```
⚠ Steve got 12 anti-cheat flags in 60s (Grim: Timer ×7, Reach ×5)
[Take into control]  [Teleport]
```

```yaml
anticheat-hooks:
    enabled: true
    providers:
        grim: true
        vulcan: true
    threshold: 10          # flags...
    time-window: 60        # ...within this many seconds
    alert-cooldown: 300    # at most one alert per player per 5 minutes
    auto-flag: true        # also add them to the watch list (/control flag)
    alert-permission: "antiescape.general"
    ignored-checks: []     # e.g. ["BadPacketsN"]
```

No extra setup: anti-cheats that aren't installed are skipped, and the console says which ones were hooked. Players already under control or on the whitelist never trigger alerts.

---

## 📣 Player Reports

Players report suspects with `/report <player> <reason>` (or `/aereport` if another plugin already owns `/report`). Staff with `reports.notify-permission` get a clickable **[Take into control] [Teleport]** alert, and the report is posted to Discord if `discord.events.reports` is on in `webhook.yml`.

`/control reports` opens the queue: one head per reported player, most reported first, with the reasons and who reported them.

- **Left click:** take into control
- **Right click:** teleport
- **Shift click:** close the reports

Several reports about the same player are merged, and one player can't report the same person twice. Reports close by themselves when a control on that player ends, and expire after `reports.expire-hours`. They are kept in `data/reports.yml` across restarts. Settings are under `reports` in `config.yml`.

## 🖥️ Client Detection

AntiEscape reads the **client brand** a player reports when joining (`vanilla`, `fabric`, `forge`, `lunarclient:…`) and the **plugin channels** their mods register. Staff see this in `/control gui` (the name tag in the bottom-right corner), in `/control evidence` files and at the top of control transcripts.

> ⚠️ The client reports this itself, and cheat clients usually pretend to be vanilla or Fabric. Use it as a hint during an interrogation, not as proof.

To get alerts, add text to look for under `client-detection` in `config.yml`. Matching is case-insensitive and checks whether the brand or channel name **contains** your text:

```yaml
client-detection:
    suspicious-brands: ["somecheat"]
    suspicious-channels: ["somecheat:"]
    auto-flag: false
```

The lists are empty by default. Fill them with brands and channels you've actually seen on your server (check `/control gui` on a suspect) so innocent players aren't flagged.

## 🧑‍💻 Developer API

Other plugins can read AntiEscape's state and react to its events. Add AntiEscape to `depend` or `softdepend` in your `plugin.yml`, then:

```java
// Is this player being interrogated right now?
if (AntiEscapeAPI.isUnderControl(player.getUniqueId())) { ... }

// Put a player on the watch list from your own plugin
AntiEscapeAPI.flagPlayer(player.getName(), "Reach 3.4 (MyAntiCheat)", "MyAntiCheat");

@EventHandler
public void onControlEnd(ControlEndEvent event) {
    if (event.getReason() == ControlEndEvent.Reason.ESCAPED) {
        // the player logged out during control
    }
}
```

| Event | When | Cancellable |
|---|---|---|
| `ControlStartEvent` | A staff member is about to put a player under control | ✅ |
| `ControlEndEvent` | A control ended — `getReason()`: `RELEASED`, `BANNED`, `TIME_LIMIT` or `ESCAPED` | ❌ |
| `PlayerFlaggedEvent` | A player is about to be flagged (the reason can be changed) | ✅ |
| `PlayerReportEvent` | A player is reporting another with `/report` (the reason can be changed) | ✅ |

`AntiEscapeAPI` also has `getController`, `getPlayersUnderControl`, `isFrozen`, `isFlagged`, `getFlagReason`, `isWhitelisted` and `getClientBrand`. Everything lives in the `org.xorcun.antiescape.api` package; call it from the main thread.

From 2.0.0 you can add it as a Maven dependency via [JitPack](https://jitpack.io/#xOrcun/AntiEscape):

```xml
<repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
</repository>

<dependency>
    <groupId>com.github.xOrcun</groupId>
    <artifactId>AntiEscape</artifactId>
    <version>2.0.0</version>
    <scope>provided</scope>
</dependency>
```

---

## ⚙️ Building from Source

```bash
git clone https://github.com/xOrcun/AntiEscape.git
cd AntiEscape
mvn clean package     # output: target/AntiEscape-<version>.jar
```
Database drivers (SQLite/MySQL) are not bundled in the JAR. On Spigot/Paper 1.16.5+ the server downloads them automatically on first start (needs internet once). They are only used when `storage.type` is `sqlite` or `mysql`.

---

## 💬 Support & Links

- 🐙 **GitHub:** [github.com/xOrcun/AntiEscape](https://github.com/xOrcun/AntiEscape)
- 💬 **Discord:** [orcunozturk.com/discord](https://orcunozturk.com/discord)
- 🌐 **Website:** [orcunozturk.com](https://orcunozturk.com)
- 🐛 **Bugs & features:** [GitHub Issues](https://github.com/xOrcun/AntiEscape/issues)
- 📝 **Changelog:** [CHANGELOG.md](CHANGELOG.md)

---

<div align="center">

**Made with ❤️ by [xOrcun](https://github.com/xOrcun)** · Licensed under the [MIT License](LICENSE)

If AntiEscape helps your server, consider leaving a ⭐ — it really helps!

</div>
