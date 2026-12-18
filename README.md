# BossDuel

Spigot / Paper 1.21.11 için 1v1 boss kapıştırma plugini (Java 21).

## Özellikler
- `/duel <oyuncu>` ile istek, `/duel onay` ile kabul
- 4 skill kategorisi: Buz, Alev, Boşluk, Uzay (her biri 4 skill)
- Düz arena, kırmızı camlı odalar, yerden çıkan golem bosslar
- Sıra tabanlı, animasyonlu skill savaşı (15 sn sıra süresi)
- `/boss` ile 3 boss görünümü (skin)

## Kurulum
1. [Actions](../../actions) sekmesinden son derlemenin `BossDuel` dosyasını indir (veya yerelde `mvn package`).
2. `BossDuel.jar` dosyasını sunucunun `plugins/` klasörüne at.
3. Sunucuyu yeniden başlat.

## Komutlar
| Komut | Açıklama |
|---|---|
| `/duel <oyuncu>` | Düello isteği gönderir |
| `/duel onay` | İsteği kabul eder |
| `/duel red` | İsteği reddeder |
| `/boss` | Boss görünümünü seçer (duel dışında) |

## Ayarlar
`plugins/BossDuel/config.yml`: boss canı, sıra süresi, seçim süresi, istek süresi.

## Derleme
```
mvn package
```
Çıktı: `target/BossDuel.jar`
