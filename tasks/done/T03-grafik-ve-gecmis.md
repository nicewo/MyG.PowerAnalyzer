model: sonnet
max_turns: 40
# T03 Kayıt ayrıntı sayfası ve grafik

- Kayıt sekmesinde bir kayda dokununca ayrıntı açılsın: CSV'den güç, sıcaklık ve seviye grafikleri.
- Her grafik kendi ekseninde ayrı çizilsin (çift y ekseni yok). Eksende birim ve zaman yazsın.
- Uykuda ölçülmeyen aralıklar çizgiyle birleştirilmesin.
- Uzun kayıtlarda en çok 600 nokta çiz; seyreltirken en küçük ve en büyük değerler kaybolmasın. Seyreltmeye birim testi yaz.
- Renkler `MainActivity.kt` başındaki MyG paletinden. Geri tuşu listeye dönsün.

Bitti sayılır: `build.ps1` 0 ile çıkar.


## Result (2026-12-27 19:45, sonnet)
Local build: build.ps1 ok

STATUS: SUCCESS
Files changed: `app/src/main/java/com/myg/poweranalyzer/MainActivity.kt`, `app/src/main/java/com/myg/poweranalyzer/KayitVerisi.kt` (yeni), `app/src/test/java/com/myg/poweranalyzer/KayitVerisiTest.kt` (yeni)
Build/Test: not run (`.\build.ps1` izin istedi ve çalıştırılmadı; derleme ve testler doğrulanmadı)
Remaining: `build.ps1` çıkış kodu runner'da doğrulanmalı. Ayrıntı sayfası, grafikler ve geri tuşu cihazda denenmedi (donanimda dogrulanmadi).
