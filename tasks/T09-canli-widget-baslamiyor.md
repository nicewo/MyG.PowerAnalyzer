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
