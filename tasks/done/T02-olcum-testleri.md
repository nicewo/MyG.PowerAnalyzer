model: sonnet
max_turns: 40
# T02 Çekirdek ölçümü sağlamlaştır

## Durum
İlk sürüm yazıldı: canlı ekran, adaptör testi, uzun kayıt, batarya sayfası. Kod `app/src/main/java/com/myg/poweranalyzer/`.
`Analiz.kt` saf hesap (testli), `Motor.kt` ölçüm ve saklama, `KayitServisi.kt` arka plan kaydı, `MainActivity.kt` arayüz.

## Yapılacak
- `Motor.kt` içindeki test ve kayıt hesaplarını Android'den bağımsız sınıflara ayır, birim testi yaz.
- Testte olması gereken durumlar: fiş testin ortasında çekilir; ölçümde 10 sn'den uzun boşluk; akım null; 0 mA.
- Davranışı ve ekran metinlerini değiştirme. Yeni kitaplık ekleme.

## Bitti sayılır
`build.ps1` 0 ile çıkar, yeni testler geçer.


## Result (2026-12-27 19:43, sonnet)
Local build: build.ps1 ok

Test ve kayıt hesapları Android'den bağımsız iki sınıfa ayrıldı (`AdaptorTesti.kt`, `KayitHesabi.kt`) ve birim testleri yazıldı. `.\build.ps1` için izin verilmediğinden derleme ve testler çalıştırılmadı.
- Davranış ve ekran metinleri değiştirilmedi. `TestSonucu` ve `Oturum` veri sınıfları `Motor.kt`'den yeni dosyalara taşındı.
- İstenen dört durum testlerde var: fişin testin ortasında çekilmesi, 10 sn'den uzun boşluk, akımın null olması ve 0 mA.
- Mevcut davranışta, test sırasında süreyi aşan bir boşluk olursa test tek örnekle "başarılı" bitiyor. Test bunu olduğu gibi belgeliyor; değiştirmek istersen ayrı bir iş olarak ele alınmalı.
- Cihaz üzerindeki çalışma donanimda dogrulanmadi.
STATUS: SUCCESS
Files changed: app/src/main/java/com/myg/poweranalyzer/Motor.kt, app/src/main/java/com/myg/poweranalyzer/AdaptorTesti.kt (yeni), app/src/main/java/com/myg/poweranalyzer/KayitHesabi.kt (yeni), app/src/test/java/com/myg/poweranalyzer/AdaptorTestiTest.kt (yeni), app/src/test/java/com/myg/poweranalyzer/KayitHesabiTest.kt (yeni)
Build/Test: not run (`.\build.ps1` izin gerektirdi)
Remaining: build/test runner tarafından doğrulanmalı; testteki uzun boşlukta tek örnekle sonuç üretilmesi (mevcut davranış, karar sana ait)
