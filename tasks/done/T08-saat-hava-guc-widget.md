model: opus
max_turns: 70
# T08 Birleşik widget: saat + tarih + gün + hava + güç

Üçüncü bir widget ekle: `PanoWidget`, etiketi "Saat ve güç". `GucWidget` ve `MiniWidget` aynen kalsın.
Kullanıcı telefonun hazır saat widget'ını kaldırıp bunu ana ekranın sol üstüne koyacak. Duvar kâğıdı bir aile resmi; hazır saatin gri kutusu yüzleri kapatıyor ve çirkin duruyor. Mini widget'ın saydam, gölgeli hâlini beğendi; birleşik widget onun devamı gibi görünmeli.

## Görünüm
- Kutu, çerçeve, buzlu cam, karartma YOK. Tamamen saydam; okunurluğu yalnız yazı gölgesi sağlar (`mini_widget.xml` ile aynı gölge).
- Varsayılan 3x1 hücre, yatay düzen, tek bakışta okunur:

```
20:29            │  -1,2 W
27 Ara Pazar  ☂ 4°  │  -313 mA
```

- Sol blok: saat en büyük öğe (beyaz, kalın, dar aile: `sans-serif-condensed`). Altında tek küçük satır: tarih, gün, hava simgesi, derece. Beyaz, yaklaşık %85 opak.
- Ortada 1dp dikey ince çizgi, beyaz yaklaşık %35 opak, satır yüksekliğinin %60'ı kadar.
- Sağ blok: watt (kalın) ve altında akım. Metin ve renk `miniYazi` fonksiyonundan gelir: şarjda yeşil, harcamada turuncu. Hesabı kopyalama.
- Saat ile watt'ın alt çizgileri hizalı, alt satırlar da kendi arasında hizalı olsun. İçerik sola yaslı; widget genişletilince boşluk sağda kalsın.
- Yeniden boyutlandırma: en az 2x1. İki satır yüksekliğe ve dar genişliğe getirilince dikey düzen: saat, tarih+gün, hava, altta güç satırı (`-1,2 W · -313 mA`). İki layout dosyası; Android 12+ için boyut eşlemeli `RemoteViews`, altı için `onAppWidgetOptionsChanged` ile seçim.
- `-12,3 W`, `-3,17 A`, `23 Eylül Çarşamba` gibi en uzun değerler ve `-12°` taşmamalı, üç noktayla kesilmemeli. Dar kalırsa önce gün adı kısalsın (`Çar`). Boyutlar dp, sistem yazı ölçeğinden etkilenmesin.
- Widget seçicide önizleme: Android 12+ `previewLayout`, örnek değerlerle.

## Saat ve tarih
- `TextClock` kullan; saat ve tarih için servis, alarm ya da dakikalık güncelleme YAZMA. 24/12 saat sistem ayarına uysun. Canlı widget anahtarı kapalıyken de saat doğru yürümeli.

## Hava durumu
- Kaynak Open-Meteo (anahtarsız): `api.open-meteo.com/v1/forecast` içinden `current=temperature_2m,weather_code,is_day`. Şehir arama: `geocoding-api.open-meteo.com/v1/search` (`language=tr`). Yeni kütüphane ekleme; `HttpURLConnection` + `org.json`, 5 sn zaman aşımı.
- KONUM İZNİ İSTEME. Batarya sekmesindeki "Canlı widget" kartının altına "Hava durumu" kartı: şehir yaz, sonuç listesinden seç (ad, il, ülke). Şehir adı ve koordinat ayarda saklanır. Kartta küçük "Hava verisi: Open-Meteo.com" yazısı olsun (lisans gereği).
- Şehir seçilmemişse hava alanı tamamen gizli, boşluk bırakmaz.
- En sık 30 dakikada bir iste; `onUpdate` ve ekran açıkken canlı servis tetikler, arada önbellek kullanılır. Güç döngüsünü ağ beklemesi durdurmamalı. Şehir seçilince hemen bir kez çek.
- İnternet yoksa son değer kalsın; 3 saatten eskiyse gizle. Hata çökme ya da bildirim üretmesin.
- WMO kodu -> simge: açık (gündüz güneş, gece ay), parçalı bulutlu, bulutlu, sis, yağmur, kar, fırtına. Kendi beyaz vektör çizimlerin, tek çizgi kalınlığı, açık duvar kâğıdında da seçilsin diye altında koyu yarı saydam kopya. Emoji kullanma. Simgeye Türkçe `contentDescription` ver.

## Canlı güç
- `CanliWidgetServisi` artık iki widget'a da hizmet eder: `gerekli()` MiniWidget VEYA PanoWidget varsa doğru. Birinin `onDisabled`'ı, diğeri ekrandayken servisi durdurmamalı.
- Döngü tek ölçümle ikisini de günceller. `sonYazi` karşılaştırması widget başına ayrı. Yalnız değişen parça gönderilsin (`partiallyUpdateAppWidget`); saat titrememeli.
- Kart metnindeki "Mini güç" açıklamasını iki widget'ı da anlatacak şekilde güncelle.

## Dokunma
- Saat: telefonun saat/alarm uygulaması (`AlarmClock.ACTION_SHOW_ALARMS`, gereken izin manifest'e; açılamıyorsa uygulama açılır). Hava ve güç: MyG Güç Analizi açılır.

## Test
Saf fonksiyon ve birim testi: WMO kodu/gece -> simge, derece yazımı (`-0,4` -> `0°`, `-12°`), eskilik sınırı, 30 dk istek sınırı, hava ve şehir JSON'unun ayrıştırılması (eksik alan, boş sonuç dahil), servis gerekli kararı (yalnız mini, yalnız pano, ikisi, hiçbiri). `org.json` birim testte sahte sınıf döndürür; gerekirse yalnız `testImplementation("org.json:json:...")` ekle.

README'ye yeni widget'ı ve şehir seçimini birer cümleyle ekle.

## Bitti sayılır
`build.ps1` 0 ile çıkar (runner çalıştırır). Telefonda görülmeyen her şeyi `donanimda dogrulanmadi` diye yaz.


## Result (2026-12-27 20:50, opus)
Local build: build.ps1 ok

"Saat ve güç" widget'ının kodu tamam ama henüz derlenmedi. `build.ps1` bu oturumda izin almadı, derlemeyi ve testleri runner yapacak.
STATUS: SUCCESS
Files changed:
- Yeni kod: `PanoWidget.kt` (widget ve saat uygulamasını açan `SaatAcici`), `PanoPlan.kt` (düzen ve yazı boyutu hesabı), `Hava.kt`
- Yeni kaynaklar: `layout/pano_widget.xml`, `layout/pano_widget_dikey.xml`, `layout/pano_onizleme.xml`, `xml/pano_widget_bilgi.xml`, `drawable/pano_cizgi.xml`, 8 adet `drawable/hava_*.xml`
- Yeni testler: `HavaTest.kt`, `PanoPlanTest.kt`
- Değişen: `CanliWidgetServisi.kt`, `MiniWidget.kt` (ölçüm ortak fonksiyona ayrıldı, görünüm aynı), `MainActivity.kt`, `AndroidManifest.xml`, `app/build.gradle.kts` (yalnız test için `org.json`), `README.md`
Build/Test: not run (`build.ps1` komutuna izin verilmedi)
Remaining:
- `donanimda dogrulanmadi`: widget'ın görünümü, satır hizası, gölge ve simgelerin okunurluğu, seçici önizlemesi, yeniden boyutlandırma, saate dokunma, canlı yenilemede saatin titrememesi, gerçek Open-Meteo yanıtı.
- Tarih yer varsa `27 Aralık Pazar` yazılır. Yer daralınca önce gün, sonra ay kısalır (`27 Aralık Paz`, `27 Ara Paz`), yani görevdeki `27 Ara Pazar` biçimi yalnız önizlemede var.
- 2x1'de hava da açıkken alt satır küçülür: hesaba göre 170dp genişlikte yaklaşık 10dp, 110dp genişlikte yaklaşık 6dp. 110dp'de okunması zor olabilir.
- Başarısız hava isteği de 30 dakika sınırına sayılır. İnternet yeni geldiyse hava en geç bir sonraki denemede yenilenir.
