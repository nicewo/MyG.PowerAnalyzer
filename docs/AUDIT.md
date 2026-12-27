# Durum
Android güç analiz uygulaması, root gerekmez. Görev sırası: `tasks/T01` → `T06`. Doğrulama: `build.ps1`.

## Bilinenler
- Bu PC'deki Android 37 platformu eksik kurulu (`package.xml` yok). O yüzden compileSdk 36 ve onunla uyumlu androidx sürümleri kullanılıyor. Platform onarılınca yükseltilebilir.
- LK7k şarj sayacını 10 kat küçük veriyor; `Analiz.sayacMah` düzeltiyor.
- Voltaj sistem yayınından gelir, birkaç saniye geriden gelebilir.
- Yayın imzası GitHub Secrets'tan gelir (`MYG_*`). Yerel derleme debug anahtarı kullanır; ikisi birbirinin üstüne kurulmaz.
