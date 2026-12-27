model: opus
max_turns: 60
# T07 Küçük, arkaplansız canlı widget

Mevcut `GucWidget` (2x2, koyu kart) kalsın. Yanına ikinci, çok küçük bir widget ekle: ana ekranda yalnızca **watt** ve **akım**.

## Görünüm
- Arkaplan yok (tamamen saydam), çerçeve yok. İki kısa satır: `12,3 W` (kalın, büyük) ve `3,17 A` (küçük). Başka yazı, simge, saat yok.
- En küçük boyut 1x1 hücre, yatay ve dikey büyütülebilir. Yazı hücreye sığmalı; `-` işareti ve iki haneli watt taşmamalı.
- Açık ve koyu duvar kâğıdında okunmalı: beyaz ya da renkli yazıya koyu gölge (`android:shadowColor`). RemoteViews + kendi layout'u kullan; Glance gölge vermiyor.
- Şarj olurken yeşil, değerler artı. Fişte değilken turuncu ve telefonun **harcaması**: `-1,8 W` / `-0,45 A`. Fişte olup batarya boşalıyorsa o da eksi ve turuncu.
- 1 A altında `mA` yaz (`450 mA`). Akım yoksa `—`.
- Dokununca uygulama açılır.

## Canlı yenileme
- Android widget'ı kendi başına en sık 30 dakikada bir yeniler. Canlı değer için ayrı bir ön plan servisi: `CanliWidgetServisi` (`specialUse`), sessiz ve en düşük önemde bildirim; bildirimde "Kapat" düğmesi.
- Batarya sekmesine "Canlı widget" anahtarı ekle, varsayılan kapalı. Kısa açıklama: açıkken ekran açıkken 3 saniyede bir yenilenir, bildirim görünür. Kapalıyken widget 30 dakikada bir yenilenir.
- Yalnız ekran açıkken ölç: `SCREEN_OFF` gelince döngü durur, `SCREEN_ON` gelince hemen bir ölçüm yapıp sürer. Wake lock ALMA; ölçüm aracı kendi tüketimiyle sonucu bozmasın.
- Son 3 ölçümün ortalamasını göster. Yazı değişmediyse RemoteViews gönderme.
- Son mini widget kaldırılınca servis durur. Anahtar açıksa telefon yeniden başlayınca (`BOOT_COMPLETED`) ve uygulama güncellenince (`MY_PACKAGE_REPLACED`) yeniden başlar. Servis başlatılamazsa çökme, bir sonraki uygulama açılışında dene.
- `Motor.basla/birak` sayacı `KayitServisi` ile birlikte doğru çalışmalı: biri kapanınca diğeri ölçmeye devam eder. Uzun kayıt açıkken ekran kapanınca kayıt sürmeli.

## Ayrıca
- Batarya sekmesinde "TECNO TECNO LK7k" yazıyor: `Build.MODEL` üretici adıyla başlıyorsa üreticiyi tekrar yazma.
- Widget metni ve renk kararı saf fonksiyon olsun (şarj, harcama, fişte boşalma, null, 0, mA/A sınırı) ve birim testi yaz.

## Bitti sayılır
`build.ps1` 0 ile çıkar (runner çalıştırır).


## Result (2026-12-27 20:20, opus)
Local build: build.ps1 ok

  - `CanliWidgetServisi.kt`: servis ve yeniden başlatma/güncelleme alıcısı
  - `res/layout/mini_widget.xml`
  - `res/xml/mini_widget_bilgi.xml`
  - `MiniYaziTest.kt`
- Değişen:
  - `Motor.kt`: canlı widget ayarı. Shizuku okuması ayrı sayılıyor, mini widget onu çalıştırmıyor.
  - `Analiz.kt`: `telefonAdi`, üretici adını tekrar yazmıyor
  - `MainActivity.kt`: Batarya sekmesinde "Canlı widget" anahtarı; açılışta servis yeniden deneniyor
  - `AndroidManifest.xml`
  - `README.md`
Build/Test: not run (`build.ps1` onay istedi). Kod ve testler henüz derlenmedi.
Remaining:
- `donanimda dogrulanmadi`: 1x1 hücrede yazının sığması, gölgenin okunurluğu, ekran aç/kapa döngüsü, yeniden başlatma ve güncelleme sonrası açılış.
- Fiş çekildikten sonra telefon birkaç saniye eski şarj akımını bildirebilir. O sırada değer eksi ve turuncu ama olduğundan büyük görünür.
- Android, ön plan servisi bildirimini en düşük önemden "düşük"e yükseltebilir; bildirim yine sessiz kalır.
