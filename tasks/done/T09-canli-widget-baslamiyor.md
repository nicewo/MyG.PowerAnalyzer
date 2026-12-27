model: sonnet
max_turns: 35
# T09 Canlı widget servisi sonradan eklenen widget'ta başlamıyor olabilir

Emülatörde (Android 16) görülen: "Canlı widget" anahtarı önce açıldı, sonra ana ekrana Mini güç eklendi. Fiş çekildikten 30 sn sonra bile widget yeşil `4,5 W` olarak kaldı, yani yenilenmedi.

Olası neden (koddan, kesinleşmedi): widget `onEnabled` olduğunda uygulama arka planda; `CanliWidgetServisi.dene` içindeki `startForegroundService` engelleniyor ve hata sessizce yutuluyor. Servis ancak uygulama yeniden açılınca başlıyor.

## Yapılacak
- Önce T08 sonrası güncel kodu oku; sorun orada çözüldüyse yalnız bunu yaz ve bitir.
- Uygulama ön plandayken (`MainActivity.onStart` ve anahtar açılırken) anahtar açıksa servisi, ana ekranda widget olmasa da başlat; widget eklenince zaten çalışıyor olsun. Uygulama arka plana geçtikten 2 dakika sonra hâlâ hiç widget yoksa servis kendini kapatsın.
- Servis çalışmıyorken widget'ın kendi `onUpdate`'i yine taze ölçüm göstersin.
- Servis başlatılamadıysa Batarya sekmesindeki kartta kısa not: "Canlı yenileme başlamadı. Uygulamayı bir kez aç." Başlayınca not kalkar.
- Başlat/durdur kararını saf fonksiyona al, birim testi yaz. Wake lock ve tam alarm ekleme.

Bitti sayılır: `build.ps1` 0 ile çıkar. Telefonda görülmeyeni `donanimda dogrulanmadi` diye yaz.


## Result (2026-12-27 20:51, sonnet)
Local build: build.ps1 ok

T08 bu sorunu çözmemişti. Servis artık uygulama ön plana gelince ve anahtar açılınca, ana ekranda widget olmasa da başlıyor.
- **Kapanma:** Uygulama arka plana geçtikten 2 dakika sonra hâlâ widget yoksa servis kapanıyor. Bu süre içinde sistem bildirimi widget olmadan da görünür.
- **Uyarı notu:** Servis başlatılamazsa Batarya sekmesindeki kartta "Canlı yenileme başlamadı. Uygulamayı bir kez aç." çıkıyor, servis başlayınca kalkıyor.
- **`onUpdate`:** Servis çalışmıyorken widget'ın taze ölçüm göstermesi mevcut kodda zaten sağlanıyordu, değiştirmedim.
- **Test:** Başlat/durdur kararı `canliGerekli` saf fonksiyonunda, `PanoPlanTest` içine birim testi ekledim. Wake lock veya tam alarm eklemedim.
`build.ps1` çalıştırmasına izin verilmediği için derleme ve testler çalışmadı. Sorunun düzeldiği de donanimda dogrulanmadi.
STATUS: SUCCESS
Files changed: app/src/main/java/com/myg/poweranalyzer/CanliWidgetServisi.kt, app/src/main/java/com/myg/poweranalyzer/MainActivity.kt, app/src/test/java/com/myg/poweranalyzer/PanoPlanTest.kt
Build/Test: not run (`.\build.ps1` için izin verilmedi)
Remaining: build/test runner'da çalıştırılmalı; telefonda widget'ı sonradan ekleme, 2 dakikada kapanma ve uyarı notu donanimda dogrulanmadi
