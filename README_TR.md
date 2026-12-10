<div align="center">

# 🛡️ AntiEscape

**Minecraft için gelişmiş oyuncu kontrol, sorgu ve anti‑cheat güvenlik paketi.**

Şüphelileri dondur, özel bir sohbette sorgula, envanterini incele, kanıt topla — ve alt hesapları, VPN'leri ve ban kaçıranları sunucuna zarar vermeden durdur.

[![Release](https://img.shields.io/github/v/release/xOrcun/AntiEscape?style=flat-square)](https://github.com/xOrcun/AntiEscape/releases)
[![License](https://img.shields.io/github/license/xOrcun/AntiEscape?style=flat-square)](LICENSE)
[![Stars](https://img.shields.io/github/stars/xOrcun/AntiEscape?style=flat-square)](https://github.com/xOrcun/AntiEscape/stargazers)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.16.5%E2%80%9326.x-brightgreen?style=flat-square)](https://www.spigotmc.org/) [![Folia](https://img.shields.io/badge/Folia-supported-blue?style=flat-square)](https://papermc.io/software/folia)
[![Discord](https://img.shields.io/badge/Discord-Kat%C4%B1l-7289DA?style=flat-square&logo=discord&logoColor=white)](https://orcunozturk.com/discord)

**🌍 Dil:** [English](README_EN.md) · **Türkçe**

</div>

---

## 🎯 AntiEscape Nedir?

AntiEscape bir **yetkili moderasyon & güvenlik aracıdır**. Bir oyuncu hileden şüphelenildiğinde, yetkili onu **kontrole** alır — şüpheli dondurulur, özel bir sohbette izole edilir ve sorgulanır. Kaçmak için oyundan çıkarsa otomatik yasaklanır. Bu çekirdeğin etrafında AntiEscape tam bir **anti‑cheat güvenlik katmanı** sunar: alt hesap tespiti, VPN/proxy ve ülke engelleme, ban kaçırma uyarıları ve şüpheli aktivite izleme.

Her şey **yapılandırılabilir**, **çift dilli (TR/EN)** ve **Discord, PlaceholderAPI, SQLite/MySQL ve BungeeCord/Velocity** ile entegre.

---

<!-- Preview is hidden until real screenshots are in assets/ (file names: assets/README.md).
## 📸 Önizleme

> _Aşağıdaki görseller yer tutucudur. Kendi ekran görüntülerini `assets/` klasörüne (bu isimlerle) koy ya da linkleri değiştir._

|  |  |
|:---:|:---:|
| ![Şüpheliyi kontrole alma](assets/preview-control.png)<br>**Şüpheliyi kontrole alma** | ![Özel kontrol sohbeti](assets/preview-chat.png)<br>**Özel sorgu sohbeti** |
| ![Salt-okunur envanter](assets/preview-gui.png)<br>**Salt‑okunur envanter görüntüleyici** | ![Boss-bar geri sayımı](assets/preview-bossbar.png)<br>**Boss‑bar geri sayımı & otomatik bırakma** |
| ![Discord webhook embed](assets/preview-discord.png)<br>**Discord webhook embed'leri** | ![Alt & IP tespiti](assets/preview-alts.png)<br>**Alt & IP tespiti** |
-->

## ✨ Özellikler

### 🔒 Kontrol & Sorgu
- **Tam kontrol** — hareket, ışınlanma, uçuş, eğilme, koşma, eşya atma, komut ve savaşı aynı anda dondurur
- **Hafif dondurma** (`/control freeze`) — oyuncuyu tam kontrole almadan yerinde tutar (sohbet serbest)
- **İzole kontrol sohbeti** — yetkili ile şüpheli arasında özel kanal, diğer yetkililer için casus (spy) görünümü
- **Envanter görüntüleyici** (`/control gui`) — oyuncunun envanterini, zırhını ve off‑hand'ini salt‑okunur gösterir
- **Kanıt anlık kaydı** (`/control evidence`) — envanter, konum, can ve IP'yi zaman damgalı bir dosyaya döker
- **Kontrol dökümleri** — her oturumun sohbeti, soruları ve sonucu `transcripts/` klasörüne kaydedilir ve Discord'a dosya olarak gönderilir
- **Hazır sorular** (`/control ask`) — yapılandırılabilir sorgu sorularını şüpheliye gönderir
- **Oturum devretme** (`/control transfer`) — aktif oturumu başka bir yetkiliye aktarır
- **Süre limitleri** — belirli süre sonunda otomatik bırakma, **boss‑bar geri sayımı** ve uyarı başlığı/sesi
- **Dondurma efektleri** — kontrol sırasında isteğe bağlı körlük/yavaşlık (yapılandırılabilir)
- **Not, geçmiş & istatistik** (oyuncu bazlı)

### 🛡️ Güvenlik & Anti‑Alt
- **Kalıcı IP geçmişi** — her IP'de görülen tüm hesapları yeniden başlatmalar arasında hatırlar
- **Alt hesap tespiti** (`/control ip <oyuncu/ip>`) — aynı IP'yi paylaşan tüm hesapları listeler
- **Ban kaçırma uyarıları** — giren oyuncu yasaklı bir hesapla aynı IP'yi paylaşınca yetkilileri uyarır; vanilla, **LiteBans** ve **AdvancedBan** banlarını görür
- **Gerçek VPN / proxy tespiti** — [ip‑api.com](https://ip-api.com/) veya [proxycheck.io](https://proxycheck.io/), seçim senin (gizlilik notu aşağıda)
- **Ülke engelleme** — ülke koduna göre izin listesi veya engelleme
- **İzleme işaretleri** (`/control flag`) — şüpheli oyuncuyu işaretle; tekrar girince yetkililer uyarılır
- **Yetkili menüsü** — tek başına `/control` aktif kontroller, raporlar, flag'liler, şüpheliler ve tüm oyuncular için tek bir GUI açar; tek tıkla kontrole al / ışınlan / envanter / kanıt
- **Oyuncu raporları** — herkes için `/report <oyuncu> <sebep>`; yetkililere tıklanabilir uyarı ve GUI kuyruğu (`/control reports`), Discord'a da gider
- **İstemci tespiti** — istemci markasını (vanilla, Fabric, Forge, Lunar…) ve mod kanallarını `/control gui`, kanıt ve dökümlerde gör; listelediğin marka/kanallar için isteğe bağlı uyarı
- **Grim & Vulcan entegrasyonu** — bir oyuncu çok sayıda anti-cheat uyarısı aldığında yetkililere tıklanabilir **[Kontrole Al]** uyarısı gider
- **Şüpheli aktivite** — hızlı hareket / komut / sohbet / savaş tespiti
- **Kademeli oto‑ban** — tekrar eden ihlallerde ban süresi giderek artar
- **Whitelist** — güvenilir oyuncular güvenlik kontrollerini atlar
- **IP başına maksimum hesap** sınırı

### 🗄️ Depolama & Ağ
- **Esnek depolama** — kontrol geçmişi **YAML**, **SQLite** (kurulum yok) veya **MySQL** (`storage.type`)
- **BungeeCord / Velocity** — oto‑ban, ban kaçırma ve işaretli‑giriş uyarılarını **tüm** sunuculardaki yetkililere aktarır

### 🔗 Entegrasyonlar
- **Discord webhook** — kontrol, güvenlik ve aktivite olayları için zengin, tam özelleştirilebilir embed'ler
- **PlaceholderAPI** — kontrol/güvenlik durumunu her yerde göster
- **bStats & mStats** — anonim kullanım istatistikleri, kapatılabilir (detaylar aşağıda) · yerleşik **güncelleme kontrolü**

### 🌍 Yerelleştirme
- **Türkçe & İngilizce** hazır, her mesaj düzenlenebilir
- **Dinamik komut alias'ları** — kendininkini ekle (`/ae`, `/anti`, `/kontrol` …)

---

## 🚀 Hızlı Başlangıç

**Gereksinimler**
- Spigot / Paper **1.16.5 – 26.x** ve **Folia** (her build CI'da Paper 1.16.5, 1.21.11, 26.4 ve Folia 26.3 üzerinde açılıp test edilir)
- **Java 8+**
- *İsteğe bağlı:* PlaceholderAPI, bir ban eklentisi (özel `tempban` komutları için), MySQL (ağlar için)

**Kurulum**
1. En son JAR'ı [Releases](https://github.com/xOrcun/AntiEscape/releases) sayfasından indir
2. Sunucunun `plugins/` klasörüne at
3. Sunucuyu yeniden başlat
4. Kontrol alanını ve dönüş noktasını ayarla:
   ```
   /control set area       # şüphelilerin tutulacağı yerde dur
   /control set return      # bırakıldıktan sonra dönecekleri yerde dur
   ```
5. `config.yml` / `lang/` dosyalarını zevkine göre düzenle, ardından `/control reload`

**Güncelleme:** JAR'ı değiştirip sunucuyu yeniden başlat. Yeni ayarlar ve mesajlar `config.yml`, dil dosyan ve `webhook.yml` dosyasına otomatik eklenir; kendi değerlerin korunur ve eski dosyalar `plugins/AntiEscape/backups/` klasörüne yedeklenir.

---

## 🎮 Komutlar

Ana komut: `/control` — alias'lar `/anti`, `/antiescape`, `/ae` (ve Türkçe `/kontrol`).

### Kontrol & Sorgu
| Komut | Açıklama |
|---|---|
| `/control` · `/control menu` | Yetkili ana menüsü (GUI). Yerine yardımı göstermek için `staff-menu.open-on-empty-command: false` |
| `/control take <oyuncu>` | Oyuncuyu tam kontrole al |
| `/control end <oyuncu> [ban]` | Serbest bırak veya yasakla |
| `/control freeze <oyuncu>` | Hafif dondurma (ışınlama yok) |
| `/control chat [join <oyuncu>\|leave]` | Kontrol sohbetine katıl/ayrıl |
| `/control gui <oyuncu>` | Salt‑okunur envanter görünümü |
| `/control evidence <oyuncu>` | Durum anlık kaydını dosyaya al |
| `/control ask <oyuncu> [numara]` | Hazır bir sorgu sorusu gönder |
| `/control transfer <yetkili>` | Oturumunu başka yetkiliye devret |
| `/control reports` | Açık oyuncu raporları kuyruğu (GUI) |
| `/report <oyuncu> <sebep>` | **Oyuncular:** birini yetkililere raporla (alias `/aereport`) |

### Kayıtlar
| Komut | Açıklama |
|---|---|
| `/control history <oyuncu>` | Kontrol geçmişi |
| `/control notes <oyuncu> [add/clear/list] [not]` | Notları yönet |
| `/control stats [oyuncu]` | Oyuncu / genel istatistik |

### Güvenlik
| Komut | Açıklama |
|---|---|
| `/control ip <oyuncu/ip>` | Aynı IP'yi paylaşan hesaplar (oyuncu **veya** IP ile) |
| `/control flag <oyuncu/list/remove> [sebep]` | Oyuncuyu izlemeye al |
| `/control whitelist <oyuncu> [add/remove/list] [sebep]` | Whitelist'i yönet |
| `/control suspicious <oyuncu> [clear]` | Şüpheli aktivite sayısı |
| `/control violations <oyuncu> [clear]` | İhlal sayısı |

### Konumlar & Sistem
| Komut | Açıklama |
|---|---|
| `/control set <area/return>` · `/control delete <area/spawn>` | Kontrol konumlarını yönet |
| `/control logs <list/clear/clear-all>` | Log dosyalarını yönet |
| `/control discord test` | Discord webhook'unu test et |
| `/control reload` · `/control version` · `/control help` | Sistem komutları |

---

## 🔐 İzinler

| Node | Verdiği |
|---|---|
| `antiescape.general` | Tüm yetkili komutları |
| `antiescape.chat` | Kontrol sohbetine erişim |
| `antiescape.update.notify` | Girişte güncelleme bildirimi |
| `antiescape.bypass.cooldown` | Kontrol komutu bekleme süresini atla |
| `antiescape.report` | `/report` kullanımı (varsayılan olarak herkes) |

---

## 🧩 PlaceholderAPI

| Placeholder | Döndürür |
|---|---|
| `%antiescape_controlled%` | Evet/Hayır — kontrolde mi |
| `%antiescape_whitelisted%` | Evet/Hayır — whitelist'te mi |
| `%antiescape_violations%` | Güvenlik ihlali sayısı |
| `%antiescape_suspicious%` | Şüpheli aktivite sayısı |
| `%antiescape_escape_attempts%` | Kontrol sırasındaki kaçış denemeleri |
| `%antiescape_client%` | Oyuncunun bildirdiği istemci markası (ör. `vanilla`, `fabric`) |
| `%antiescape_open_reports%` | Açık oyuncu raporu sayısı |

---

## 🗄️ Depolama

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
- **yaml** — kurulum gerekmez (varsayılan)
- **sqlite** — tek `data/antiescape.db` dosyası, sunucu gerekmez
- **mysql** — paylaşımlı veritabanı, BungeeCord/Velocity ağları için önerilir

> SQLite ve MySQL sürücülerini sunucu ilk açılışta kendisi indirir (Spigot/Paper **1.16.5+**, bir kereliğine internet gerekir). Yüklenemezlerse AntiEscape YAML'a döner ve konsolda bildirir.

## 🌐 BungeeCord / Velocity

```yaml
bungeecord:
  enabled: false   # her alt sunucuda true yap
```
Etkinleştirildiğinde **oto‑ban**, **ban kaçırma** ve **işaretli‑giriş** uyarıları tüm ağdaki yetkililere yayınlanır.

---

## 🔗 Discord

`webhook.yml` dosyasına webhook URL'ini gir; kontrol başlangıç/bitiş, kaçışlar, güvenlik banları ve oyuncu aktivitesi için tam özelleştirilebilir embed'ler al. Gönderim asenkron — ana thread'de takılma olmaz.

---

## 📊 Kullanım İstatistikleri

AntiEscape, kaç sunucunun hangi sürümlerde kullandığını görebilmek için anonim kullanım istatistikleri gönderir. Veriler iki servise gider: [bStats](https://bstats.org/) ve AntiEscape'in kendi istatistik servisi **mStats**.

| Gönderilenler | Asla gönderilmeyenler |
|---|---|
| Plugin sürümü, Minecraft sürümü, sunucu yazılımı | Oyuncu isimleri veya UUID'leri |
| Çevrimiçi oyuncu sayısı | IP adresleri |
| İşletim sistemi ve mimarisi, CPU çekirdek sayısı, Java sürümü | Sohbet, komutlar veya config değerleri |
| Rastgele bir sunucu kimliği (`data/mstats.yml` içinde saklanır) | |

mStats 30 dakikada bir gönderim yapar. Herhangi birini kapatmak için `config.yml`'de `false` yap ve sunucuyu yeniden başlat:

```yaml
metrics:
    bstats: false
    mstats: false
```

---

## 🌍 IP Sorguları & Gizlilik

VPN/proxy tespiti ve ülke engelleme, oyuncunun IP adresini dış bir serviste sorgulamak zorundadır. **İkisi de varsayılan olarak kapalıdır**, yani kurulumdan sonra hiçbir IP adresi sunucundan çıkmaz. Birini açtığında, giren her oyuncunun IP'si seçtiğin servise gönderilir (her IP için bir kez; sonuçlar önbelleğe alınır).

| `ip-lookup.provider` | Notlar |
|---|---|
| `ip-api` (varsayılan) | [ip-api.com](https://ip-api.com/) — ücretsiz, anahtar gerekmez, dakikada 45 sorgu. Yalnızca HTTP ve **yalnızca ticari olmayan kullanım**. |
| `proxycheck` | [proxycheck.io](https://proxycheck.io/) — HTTPS, ticari kullanım serbest. Anahtarsız günde 100, ücretsiz anahtarla günde 1000 sorgu. |
| `none` | IP adresleri hiçbir yere gönderilmez. VPN tespiti ve ülke engelleme kapalı kalır. |

```yaml
advanced-security:
    ip-lookup:
        provider: "proxycheck"
        api-key: "ucretsiz-anahtarin"
```

Sunucunun bir gizlilik politikası varsa, oyuncu IP'lerinin bu serviste kontrol edildiğini belirt.

**Kontrol dökümleri** yetkili ile şüpheli arasındaki sohbeti içerir. `plugins/AntiEscape/transcripts/` klasörüne kaydedilir ve webhook ayarlıysa Discord kanalına gönderilir. İkisini de `config.yml` → `advanced-control.transcripts` altından kapatabilirsin.

---

## 🛡️ Anti-Cheat Entegrasyonu

AntiEscape anti-cheat'inle **birlikte** çalışır: anti-cheat şüpheliyi yakalar, AntiEscape sorgular. Sunucunda [Grim](https://grim.ac) veya Vulcan varsa AntiEscape onların uyarılarını sayar; bir oyuncu kısa sürede çok uyarı alırsa yetkililer şunu görür:

```
⚠ Steve 60 sn içinde 12 anti-cheat uyarısı aldı (Grim: Timer ×7, Reach ×5)
[Kontrole Al]  [Işınlan]
```

```yaml
anticheat-hooks:
    enabled: true
    providers:
        grim: true
        vulcan: true
    threshold: 10          # bu kadar uyarı...
    time-window: 60        # ...bu kadar saniye içinde gelirse
    alert-cooldown: 300    # aynı oyuncu için en fazla 5 dakikada bir uyarı
    auto-flag: true        # oyuncuyu izleme listesine de ekle (/control flag)
    alert-permission: "antiescape.general"
    ignored-checks: []     # ör. ["BadPacketsN"]
```

Ekstra kurulum gerekmez: kurulu olmayan anti-cheat'ler atlanır, hangilerine bağlanıldığı konsolda yazar. Zaten kontrolde ya da whitelist'te olan oyuncular uyarı tetiklemez.

---

## 📣 Oyuncu Raporları

Oyuncular şüphelileri `/report <oyuncu> <sebep>` ile raporlar (başka bir plugin `/report`'u kullanıyorsa `/aereport`). `reports.notify-permission` iznine sahip yetkililere tıklanabilir **[Kontrole Al] [Işınlan]** uyarısı gider; `webhook.yml`'de `discord.events.reports` açıksa rapor Discord'a da gönderilir.

`/control reports` kuyruğu açar: raporlanan her oyuncu için bir kafa, en çok raporlanan en üstte; sebepler ve raporlayanlar açıklamada görünür.

- **Sol tık:** kontrole al
- **Sağ tık:** ışınlan
- **Shift + tık:** raporları kapat

Aynı oyuncu hakkındaki raporlar birleştirilir; bir oyuncu aynı kişiyi iki kez raporlayamaz. O oyuncunun kontrolü bitince raporları kendiliğinden kapanır, `reports.expire-hours` sonra da düşer. Raporlar `data/reports.yml`'de saklanır, yeniden başlatmada kaybolmaz. Ayarlar `config.yml` → `reports` altında.

## 🖥️ İstemci Tespiti

AntiEscape, oyuncunun girişte bildirdiği **istemci markasını** (`vanilla`, `fabric`, `forge`, `lunarclient:…`) ve modlarının kaydettiği **eklenti kanallarını** okur. Yetkililer bunu `/control gui`'de (sağ alt köşedeki isim etiketi), `/control evidence` dosyalarında ve kontrol dökümlerinin başında görür.

> ⚠️ Bu bilgiyi istemcinin kendisi bildirir; hile istemcileri genelde kendini vanilla ya da Fabric gibi gösterir. Sorguda ipucu olarak kullan, kanıt olarak değil.

Uyarı almak için `config.yml` → `client-detection` altına aranacak metinleri ekle. Eşleşme büyük/küçük harfe duyarsızdır ve marka ya da kanal adının metni **içerip içermediğine** bakar:

```yaml
client-detection:
    suspicious-brands: ["somecheat"]
    suspicious-channels: ["somecheat:"]
    auto-flag: false
```

Listeler varsayılan olarak boştur. Masum oyuncular işaretlenmesin diye, sunucunda gerçekten gördüğün marka ve kanallarla doldur (şüphelide `/control gui` ile bakabilirsin).

## 🧑‍💻 Geliştirici API'si

Diğer eklentiler AntiEscape'in durumunu okuyabilir ve event'lerine tepki verebilir. `plugin.yml` dosyanda AntiEscape'i `depend` veya `softdepend` listesine ekle, sonra:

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

| Event | Ne zaman | İptal edilebilir |
|---|---|---|
| `ControlStartEvent` | Bir yetkili bir oyuncuyu kontrole almak üzereyken | ✅ |
| `ControlEndEvent` | Bir kontrol bittiğinde — `getReason()`: `RELEASED`, `BANNED`, `TIME_LIMIT` veya `ESCAPED` | ❌ |
| `PlayerFlaggedEvent` | Bir oyuncu flag'lenmek üzereyken (neden değiştirilebilir) | ✅ |
| `PlayerReportEvent` | Bir oyuncu `/report` ile başkasını raporlarken (sebep değiştirilebilir) | ✅ |

`AntiEscapeAPI` ayrıca `getController`, `getPlayersUnderControl`, `isFrozen`, `isFlagged`, `getFlagReason`, `isWhitelisted` ve `getClientBrand` metotlarını sunar. Hepsi `org.xorcun.antiescape.api` paketinde; ana thread'den çağır.

2.0.0'dan itibaren [JitPack](https://jitpack.io/#xOrcun/AntiEscape) üzerinden Maven bağımlılığı olarak ekleyebilirsin:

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

## ⚙️ Kaynaktan Derleme

```bash
git clone https://github.com/xOrcun/AntiEscape.git
cd AntiEscape
mvn clean package     # çıktı: target/AntiEscape-<sürüm>.jar
```
Veritabanı sürücüleri (SQLite/MySQL) JAR'a gömülmez. Spigot/Paper 1.16.5+ sunucular ilk açılışta bunları otomatik indirir (bir kereliğine internet gerekir). Sadece `storage.type` `sqlite` veya `mysql` olduğunda kullanılırlar.

---

## 💬 Destek & Bağlantılar

- 🐙 **GitHub:** [github.com/xOrcun/AntiEscape](https://github.com/xOrcun/AntiEscape)
- 💬 **Discord:** [orcunozturk.com/discord](https://orcunozturk.com/discord)
- 🌐 **Web sitesi:** [orcunozturk.com](https://orcunozturk.com)
- 🐛 **Hata & öneri:** [GitHub Issues](https://github.com/xOrcun/AntiEscape/issues)
- 📝 **Değişiklikler:** [CHANGELOG.md](CHANGELOG.md) (İngilizce)

---

<div align="center">

**[xOrcun](https://github.com/xOrcun) tarafından ❤️ ile yapıldı** · [MIT Lisansı](LICENSE) altında

AntiEscape sunucuna faydalı olduysa bir ⭐ bırakmayı düşün — çok yardımcı oluyor!

</div>
