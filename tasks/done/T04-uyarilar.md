model: sonnet
max_turns: 35
# T04 Şarj uyarıları

- Kayıt servisi çalışırken üç uyarı, her biri ayrı açılıp kapanır, varsayılan kapalı:
  hedef seviye (varsayılan %80), batarya sıcaklığı (varsayılan 43 °C), fiş takılıyken bataryanın boşalması (60 sn sürerse).
- Her uyarı koşul başına bir kez bildirilsin; koşul bitip yeniden oluşunca tekrar edebilsin. Karar mantığı `Analiz.kt` içinde, testli.
- Ayarlar Batarya sekmesindeki "Telefonun değerleri" kartının altına.

Bitti sayılır: `build.ps1` 0 ile çıkar.


## Result (2026-12-27 19:46, sonnet)
Local build: build.ps1 ok

Üç şarj uyarısını ekledim; derleme ve test çalıştırılamadı (`build.ps1` için izin yoktu), bu yüzden "0 ile çıkar" ölçütü doğrulanmadı.
- **Karar mantığı:** `Analiz.kt` içindeki `UyariKarari` sınıfında, yeni testleri `AnalizTest.kt` içinde.
- **Bildirim:** Kayıt servisi ayrı ve yüksek öncelikli bir kanaldan gönderiyor.
- **Ayarlar:** "Telefonun değerleri" kartının altında yeni bir "Uyarılar" kartı var. Üçü de varsayılan kapalı; hedef seviye ve sıcaklık −/+ ile ayarlanıyor.
İstenmeden verdiğim kararlar:
- Sıcaklık uyarısı, sıcaklık sınırın 1 °C'den fazla altına inmeden yeniden çalmaz.
- Boşalma uyarısı %100 seviyede çalışmaz.
- Ölçümler arasında 10 sn'den uzun boşluk olursa 60 sn'lik süre baştan sayılır.
STATUS: SUCCESS
Files changed: `Analiz.kt`, `KayitServisi.kt`, `Motor.kt`, `MainActivity.kt`, `AnalizTest.kt`
Build/Test: not run (`build.ps1` komutuna izin verilmedi)
Remaining: derleme ve testler çalıştırılmalı. Bildirimler ve arayüz donanimda dogrulanmadi. Fişte değilken telefon uyursa sıcaklık uyarısı gecikebilir, çünkü uyanık tutma kilidi yalnız fişteyken alınıyor.
