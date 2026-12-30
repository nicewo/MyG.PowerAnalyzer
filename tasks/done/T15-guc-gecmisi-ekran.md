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


## Result (2026-12-31 01:26, sonnet)
Local build: build.ps1 ok

`Canli(d)` ekranına, 5 dakikalık grafiğin altına "Güç geçmişi" kartını ekledim. Build ve testler çalıştırılmadı çünkü komuta izin verilmedi, yani kod derlenerek doğrulanmadı. Tablet ve telefonda taşma olup olmadığı da donanimda dogrulanmadi.
Görevde açıkça belirtilmeyen noktalarda şunları seçtim:
- **Son nokta:** Wh hesabında yalnız kendi 1 dakikası kadar sayılıyor.
- **Güç ekseni:** Sıfır çizgisi ortada kalacak şekilde simetrik.
- **Dokunma:** En yakın noktanın değeri gösteriliyor. 10 dakika içinde nokta yoksa "ölçüm yok" yazıyor.
- **Ortak yardımcılar:** `MainActivity.kt` içindeki `Kart`, `Not` ve renkler `internal` oldu.
STATUS: SUCCESS
Files changed: `app/src/main/java/com/myg/poweranalyzer/GecmisKarti.kt` (yeni), `app/src/main/java/com/myg/poweranalyzer/GecmisOzet.kt` (yeni), `app/src/main/java/com/myg/poweranalyzer/MainActivity.kt`, `app/src/test/java/com/myg/poweranalyzer/GecmisOzetTest.kt` (yeni)
Build/Test: not run (`powershell -ExecutionPolicy Bypass -File build.ps1` komutuna izin verilmedi)
Remaining: build ve testin çalıştırılması; 800x1280 tablet ve telefonda görünüm kontrolü (donanimda dogrulanmadi)
