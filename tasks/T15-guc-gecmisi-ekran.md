---
model: sonnet
max_turns: 30
---
# Güç geçmişi: grafik (3/3)

Amaç: Canlı sekmesinde son 5 saat / 24 saat güç grafiği görünsün.

Kotlin yolu: `app/src/main/java/com/myg/poweranalyzer/`

## Dosyalar
- GecmisKarti.kt: yeni (Compose kartı)
- GecmisOzet.kt: yeni, saf hesap
- MainActivity.kt: `Canli(d)` (satır ~157) içine kartı ekle; `Grafik` (~201) ve `CizgiGrafik` (~293) çizim örneği. `Kart` gibi private yardımcılar gerekirse `internal` olsun
- GucGecmisi.kt: `GucGecmisi.oku(sonMs)` hazır, yalnız kullan
- app/src/test/java/com/myg/poweranalyzer/GecmisOzetTest.kt: yeni

## Yapılacak
- "5 saat | 24 saat" seçimi hatırlansın. Veri arka iş parçacığında okunsun, dakikada bir yenilensin.
- Güç: sıfır çizgisinin üstü şarj, altı tüketim, iki ayrı renk. Üstüne ince çizgi: pil yüzdesi (sağ eksen 0-100).
- 20 dakikadan uzun boşluk çizgiyle birleştirilmez, "ölçüm yok" olarak soluk taranır.
- Dokununca o anın saati, W, %, V, °C değeri gösterilsin.
- 24 saatte noktaları seyrelt, tepe değerler kaybolmasın.
- Özet satırı: giren Wh, çıkan Wh, ortalama şarj W, ortalama tüketim W. Her nokta sonraki noktaya kadar (en çok 20 dk) geçerli sayılır.
- Watt yoksa (akım vermeyen cihaz) yalnız yüzde çizilsin ve bunu tek satırla yaz. Hiç veri yoksa: "Geçmiş birikiyor".

## Kabul
- Test: Wh hesabı, boşluk, watt null, boş liste.
- 800x1280 tablette ve telefonda taşma yok, yazılar Türkçe.

## Verify
`powershell -ExecutionPolicy Bypass -File build.ps1`
