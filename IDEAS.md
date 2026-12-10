# AntiEscape — Eklenebilecek Özellikler

Kod tabanı incelenerek hazırlandı. Öncelik sırası: önce **yarım kalmış/kırık** olanlar, sonra kolay kazançlar, en sonda büyük özellikler.

> **Durum — hepsi uygulandı ve doğrulandı:**
> - **Bölüm 1:** gerçek VPN/proxy + ülke engelleme (ip-api.com), çevrimdışı not UUID fix.
> - **Bölüm 2:** PlaceholderAPI, freeze potion efekti, sesler config'e, bossbar sayaç, envanter GUI (`/control gui`), sessiz mod (`broadcast-take`), `/control freeze` hafif mod.
> - **Bölüm 3:** kontrol devretme (`/control transfer`), sessiz mod, `/control evidence` kanıt kaydı, `/control ask` hazır sorular.
> - **Bölüm 4:** `/control alts`, ban-evasion uyarısı, izleme işareti (`/control flag`).
> - **Bölüm 5:** SQLite/MySQL depolama (kontrol geçmişi, `storage.type`), BungeeCord/Velocity sunucular-arası staff uyarıları (`bungeecord.enabled`).
> - **Bölüm 6:** `DurationUtil` çıkarıldı + birim test (27 check), gizli "m=dakika" ban hatası düzeltildi.
> - Tüm proje `javac` ile derlendi (EXIT 0). Saf mantık (`DurationUtil`) ve SQLite round-trip **çalıştırılarak** doğrulandı.
>
> **Çalışma-zamanı doğrulaması yapılamayanlar** (bu ortamda canlı sunucu/DB/ağ yok, sadece derleme + tasarım doğru): MySQL bağlantısı (SQLite yolu gerçek test edildi, MySQL aynı standart SQL), BungeeCord çok-sunuculu aktarım. `git` deposu yok, commit atılmadı; JAR için `mvn package`.
>
> Notlar: DB sürücüleri (sqlite-jdbc 3.36, mysql-connector-j 8.0.33) shade ile JAR'a paketleniyor (~+12MB). Notlar/whitelist/flag/ip-history hâlâ YAML (küçük, nadir değişen veriler).

---

## 1. Kodda yarım/kırık kalmış olanlar (önce bunları bitir)

Bunlar zaten config'te var ama gerçekte çalışmıyor. Yeni özellik değil, mevcut vaadi tamamlama.

- **VPN tespiti sahte.** `AdvancedSecurityManager.checkVPNService()` gerçek bir API'ye bağlanmıyor; `api.vpn-detection-service.com` diye var olmayan bir adres var, API key boşsa `random 10%` ihtimalle VPN diyor. Gerçek bir servise bağla: **proxycheck.io** (ücretsiz kota var) veya **ip-api.com** (`proxy`, `hosting` alanları). Cevabı zaten `vpnCache`'liyorsun, altyapı hazır.
- **Ülke engelleme çalışmıyor.** `blocked-countries` / `allowed-countries` config'te var ama `checkIPAddress()` sadece debug log basıyor, kimseyi engellemiyor. Yukarıdaki IP API'si ülke kodunu da döndürür — aynı istekle hallolur.
- **Not sisteminde çevrimdışı UUID sorunu.** `AdvancedControlManager.saveNotes()` oyuncu çevrimdışıysa notu UUID string'iyle kaydediyor ama `getNotes(playerName)` isimle arıyor → çevrimdışı eklenen notlar geri okunamayabilir. UUID ↔ isim eşlemesini tek yerde tut.

---

## 2. Kolay kazançlar (küçük diff, yüksek fayda)

- **PlaceholderAPI desteği.** `%antiescape_controlled%`, `%antiescape_violations%`, `%antiescape_whitelisted%` gibi placeholder'lar. Scoreboard/tab eklentileriyle entegrasyon için standart beklenti.
- **Kontrol sırasında görsel efekt.** Dondurulan oyuncuya `SLOWNESS` + `BLINDNESS` potion effect ver, çıkınca kaldır. Zaten hareketi iptal ediyorsun; efekt "donduruldum" hissini netleştirir.
- **Ses/başlık config'e taşınsın.** `showNotifications()` içinde ses adları (`entity.enderdragon.growl` vb.) sabit kodlanmış. Config'e al ki sunucu sahibi değiştirebilsin.
- **`control gui` — envanter menüsü.** Kontrol edilen oyuncunun envanterini/ender chest'ini salt-okunur gösteren bir GUI. Sorgu sırasında en çok istenen şey.
- **Bossbar sayaç.** `time-limits` süresi varken action-bar yerine (veya ek olarak) bossbar ile geri sayım. `warningTime` mantığı zaten mevcut.
- **`/control freeze` ışınlamasız mod.** Şu an kontrol = tam dondurma. Sadece "yerinde tut ama chat serbest" gibi hafif bir mod bazı sunucular için yeterli.

---

## 3. Sorgu/kontrol geliştirmeleri

- **Kontrol edeni de dondur (opsiyonel).** Staff yanına ışınla + ikisini de sabitle, klasik "yanıma gel sorgu" akışı.
- **Ekran görüntüsü/kanıt komutu.** `/control screenshot` → o anki envanter + konum + son X chat mesajını bir kanıt dosyasına/Discord'a dökme.
- **Hazır sorgu şablonları.** Config'ten "Neden X hile menüsü açtın?" gibi hızlı-soru butonları (chat tıklanabilir mesaj).
- **Kontrol devretme.** `/control transfer <staff>` — oturumu başka yetkiliye aktar (zaten `controllerMap` var).
- **Sessiz mod.** Kontrolü diğer oyunculara duyurmadan başlatma (spy mesajı zaten var, başlangıç duyurusunu kısma).

---

## 4. Güvenlik / anti-cheat tarafı

- **Alt hesap (alt) tespiti.** `ipToPlayers` eşlemesi zaten var — aynı IP'den giren hesapları `/control alts <oyuncu>` ile listele. Kod neredeyse hazır, sadece komut lazım.
- **Ban kaçırma (ban evasion) uyarısı.** Banlı bir oyuncuyla aynı IP'den yeni hesap girerse staff'a uyarı.
- **Geçici not/işaret (flag).** Şüpheli ama ban'lık olmayan oyuncuyu "izlemede" işaretle; sonra giriş yaptığında staff'a bildir.
- **Rate-limit'i whitelist dışına da uygula seçeneği.** Şu an `onPlayerAction` whitelist'liyi tümden atlıyor; log'lasa ama ban'lamasa daha esnek olur.

---

## 5. Veri / entegrasyon

- **SQLite/MySQL seçeneği.** Geçmiş ve notlar şu an YAML. Büyük sunucuda YAML yavaşlar ve BungeeCord ağında paylaşılmaz. Config'te `storage: yaml|sqlite|mysql` seçeneği.
- **BungeeCord/Velocity uyumu.** Ban ve kontrol durumunu ağ genelinde paylaş (MySQL + plugin messaging).
- **Discord webhook zenginleştirme.** Şu an düz mesaj; embed (renk, alan, oyuncu avatarı) ile daha okunur. `DiscordManager` genişletilebilir.

---

## 6. Kalite / bakım

- **Birim test yok.** En azından `escalateDuration` / `toSeconds` / `formatDuration` gibi saf mantık fonksiyonları için test — ban süresi hesabı yanlışsa sessizce yanlış banlarsın.
- **`config.yml` ↔ kod senkron kontrolü.** Config'te olup kodda kullanılmayan (veya tersi) anahtarları tespit et; ölü ayar temizliği.
- **Çoklu dil dosyaları.** `MessageFileManager` zaten dil destekli; hazır `tr.yml` / `en.yml` / `de.yml` paketleyip topluluğa aç.

---

### Önerilen ilk 3 adım
1. VPN tespitini gerçek API'ye bağla + ülke engellemeyi bitir (config zaten söz veriyor, tutmuyor).
2. PlaceholderAPI + kontrolde potion efekti (küçük, görünür kazanç).
3. `/control alts` ve envanter GUI'si (altyapı hazır, sorguyu ciddi güçlendirir).
