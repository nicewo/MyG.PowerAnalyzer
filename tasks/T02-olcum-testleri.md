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
