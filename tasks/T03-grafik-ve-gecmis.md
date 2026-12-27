model: sonnet
max_turns: 40
# T03 Kayıt ayrıntı sayfası ve grafik

- Kayıt sekmesinde bir kayda dokununca ayrıntı açılsın: CSV'den güç, sıcaklık ve seviye grafikleri.
- Her grafik kendi ekseninde ayrı çizilsin (çift y ekseni yok). Eksende birim ve zaman yazsın.
- Uykuda ölçülmeyen aralıklar çizgiyle birleştirilmesin.
- Uzun kayıtlarda en çok 600 nokta çiz; seyreltirken en küçük ve en büyük değerler kaybolmasın. Seyreltmeye birim testi yaz.
- Renkler `MainActivity.kt` başındaki MyG paletinden. Geri tuşu listeye dönsün.

Bitti sayılır: `build.ps1` 0 ile çıkar.
