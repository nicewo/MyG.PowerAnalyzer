model: sonnet
max_turns: 35
# T04 Şarj uyarıları

- Kayıt servisi çalışırken üç uyarı, her biri ayrı açılıp kapanır, varsayılan kapalı:
  hedef seviye (varsayılan %80), batarya sıcaklığı (varsayılan 43 °C), fiş takılıyken bataryanın boşalması (60 sn sürerse).
- Her uyarı koşul başına bir kez bildirilsin; koşul bitip yeniden oluşunca tekrar edebilsin. Karar mantığı `Analiz.kt` içinde, testli.
- Ayarlar Batarya sekmesindeki "Telefonun değerleri" kartının altına.

Bitti sayılır: `build.ps1` 0 ile çıkar.
