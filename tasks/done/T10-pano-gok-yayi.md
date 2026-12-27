model: opus
max_turns: 70
# T10 "Saat ve güç" widget'ı: tam genişlik ve ortada gök yayı

`PanoWidget` yatay düzenini yeniden kur. Kullanıcı mevcut yazı stilini ve saydamlığı çok beğendi; onlar değişmez. İstediği: saat en solda, güç en sağda, ortada görenin "nereden buldun" diyeceği bir hava bölümü.

## Düzen (yatay)
- Üç bölüm: solda saat + tarih (sola yaslı), sağda watt + akım (SAĞA yaslı), ortada gök yayı. Yay, sol ve sağ bloğun arasındaki boşluğa ortalanır (widget'ın ortasına değil).
- Dikey ayırıcı çizgi kalkar. Tarih satırındaki hava simgesi ve derece yatay düzende kalkar, ortaya taşınır.
- Saat ile watt'ın alt çizgisi, tarih ile akımın alt çizgisi hizalı kalır.
- Varsayılan boyut 5x1 (`targetCellWidth=5`); küçültülebilir. Ekranda ekli widget kullanıcı büyütünce doğru yayılmalı.
- Orta bölümün ALTI, tarih satırının hizasında boş kalır: duvar kâğıdındaki kişinin başı tam oraya geliyor. Yay ve derece saat satırının alt çizgisinin altına inmez. Hava adını yazıyla yazma; yalnız `contentDescription`.
- Yer yetmezse sırayla: tarih kısalır, yay küçülür, yay kalkıp yalnız simge + derece kalır, sonra o da kalkar. Saat ve güç hiçbir zaman kesilmez. `panoPlan` testlerini buna göre güncelle.
- Dikey düzende yer varsa yay saatin üstüne değil, tarih ile güç satırının arasına konur; yer yoksa bugünkü gibi kalır.

## Gök yayı
Onaylanan taslağın ölçüleri (1080 px genişlikte, 3 px = 1 dp; plan boyutuna oranla):
- Yarım elips: yarı genişlik 150, yükseklik 104, tabanı saatin alt çizgisinde.
- Kalan yol: beyaz %38 noktalar, çap 4, aralık 13; ışıktan biraz sonra başlar.
- Geçilen yol: 7 kalınlıkta, yuvarlak uçlu, soldan sağa renk geçişli. Gündüz `#FF7A1A` %25 -> `#FFE08A`; gece `#5B7CFF` %25 -> `#C9D8FF`.
- Yayın ucunda gök cismi: gündüz güneş (yarıçap 18, `#FFE9A8`), gece AYIN GERÇEK EVRESİ (yarıçap 20, aydınlık `#F3F0DF`, karanlık yüz `#2B3550`; büyürken sağ, küçülürken sol taraf aydınlık). Çevresinde yarıçap 52 yumuşak hale. Hale bitmap kenarında kesilmemeli.
- Yayın içinde, yan yana ve birlikte ortalı: hava simgesi (yaklaşık 74x66) ve derece (66, kalın, dar). Arada 12 boşluk.
- Simgeler dolu ve beyaz, hava rengini küçük ayrıntı taşır: yağmur damlası `#6FC3FF`, şimşek `#FFC940`, kar beyaz, sis yatay çizgiler. Açık havada güneş/ay zaten yayda olduğu için simge yerine yalnız derece ortalanır. Parçalı bulutlu ile bulutlu ayırt edilsin.
- Hepsinin altında yazılarla aynı koyu gölge. Açık renkli duvar kâğıdında da seçilmeli.

Konum: gündüz gün doğumu->batımı, gece batım->ertesi doğum arasındaki oran, soldan sağa. Doğum/batım ve ay evresini telefonda hesapla (seçili şehrin koordinatı, bilinen NOAA formülü), API'den isteme; internetsiz de yürüsün. Gece/gündüz bu hesaptan gelsin. Kutup günü/gecesinde çökme.

Şehir seçilmemişse ortada yay yerine küçük, soluk "Şehir seç" yazısı olsun; dokununca uygulama Batarya sekmesindeki "Hava durumu" kartına gitsin. Şehir var ama hava verisi yok/eskiyse yay yine görünür, içi boş kalır.

## Teknik
- Yayı `Canvas` ile bitmap'e çiz, `ImageView`'a gönder. Çizim fonksiyonu Android dışı hesaptan ayrı olsun. Bitmap yalnız yay alanı kadar; tüm boyutların toplamı RemoteViews bellek sınırını aşmamalı.
- Yalnız görünen konum en az 1 px değiştiğinde ya da hava/şehir/ay değiştiğinde yeniden çiz ve gönder. 3 saniyelik güç güncellemesi yayı göndermez, saat titremez. Yeni servis, alarm, animasyon ya da wake lock yok.
- `pano_onizleme.xml` yeni görünümü göstersin (yay için vektör çizim olabilir).

## Test
Saf fonksiyon testleri: Kütahya (39.42, 29.98) 27 Aralık 2026 doğum/batım bilinen değerlere 5 dk içinde (yaklaşık 08:16 / 17:39 değerlerini kendi hesabınla doğrula, körü körüne yazma), yay oranı (tam doğum, öğle, batım, gece yarısını aşma), kutup durumu, ay evresi (24 Aralık 2026 dolunay civarı, 9 Aralık 2026 yeniay civarı), düzenin hiçbir boyutta taşmaması.

README'deki widget cümlesini güncelle. Kişisel fotoğraf ya da ekran görüntüsünü depoya koyma (depo herkese açık).

## Bitti sayılır
`build.ps1` 0 ile çıkar (runner çalıştırır). Görülmeyeni `donanimda dogrulanmadi` diye yaz.


## Result (2026-12-27 21:14, opus)
Local build: build.ps1 ok

- Yeni: `Gok.kt` (güneş/ay hesabı, yay geometrisi), `GokCizer.kt` (Canvas çizimi), `GokTest.kt`, `drawable/hava_parcali_gece.xml`, `drawable/pano_yay_onizleme.xml`
- Değişen kod: `PanoPlan.kt`, `PanoWidget.kt`, `Hava.kt`, `MainActivity.kt`
- Değişen kaynak: `pano_widget.xml`, `pano_widget_dikey.xml`, `pano_onizleme.xml`, `pano_widget_bilgi.xml`, 8 adet `hava_*.xml`
- Değişen test ve belge: `PanoPlanTest.kt`, `HavaTest.kt`, `README.md`
- Silinen: `drawable/pano_cizgi.xml`
Build/Test: not run. `build.ps1` bu oturumda izin almadı; kod derlenmedi, testler çalıştırılmadı.
Remaining:
- `donanimda dogrulanmadi`:
  - Görünüm: yay, hale ve gölge, saat/watt hizası, simgelerin açık duvar kâğıdında seçilmesi, seçici önizlemesi.
  - Davranış: yeniden boyutlandırma, 3 saniyelik güncellemede saatin titrememesi, "Şehir seç" dokunuşunun karta gitmesi.
- Kütahya, 27 Aralık 2026: ayrı bir Python hesabı (aynı NOAA formülü) 08:19 / 17:43 verdi. Görevdeki 08:16 / 17:39 değerlerinden 3-4 dk farklı, 5 dk sınırı içinde. Test 08:19 / 17:43 değerine göre yazıldı.
- Yay konumu ya da hava değişince widget'ın tamamı gönderilir (yay için yaklaşık 2 dakikada bir). Ekran her açıldığında da bir kez tamamı gider, bu eskiden de böyleydi. Aradaki 3 saniyelik güncellemeler yalnız gücü gönderir.
- 5 sütunu olmayan ana ekranda widget'ın 4x1 eklenmesi beklenir (`minWidth` 250dp); launcher'a bağlı.
- Alçak widget'ta hale, üst kenarda kesilmesin diye küçülür.
- Dikey düzende yer yoksa ve şehir seçilmemişse küçük hava satırının yerinde "Şehir seç" yazar.
