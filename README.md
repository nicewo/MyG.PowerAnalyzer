# MyG Güç Analizi
Telefonun şarj ve tüketim gücünü root olmadan ölçen Android uygulaması.
- **Canlı:** watt, akım, voltaj, sıcaklık, 5 dakikalık grafik, dolum süresi, yavaş şarj teşhisi
- **Test:** adaptör ve kabloları 30 saniyelik ölçümle karşılaştırma
- **Kayıt:** arka planda uzun kayıt, enerji, gerçek kapasite, ekran açık/kapalı tüketim, CSV
- **Batarya:** sağlık, döngü, ham değerler
- **Widget:** 2x2 özet kartı ve arkaplansız 1x1 mini güç/akım (isteğe bağlı canlı yenileme)
- **Saat ve güç widget'ı:** saydam 5x1 widget'ta solda saat ve tarih, sağda canlı güç/akım, ortada güneşin ya da ayın (gerçek evresiyle) yerini gösteren gök yayı ve hava durumu
- **Hava durumu:** Batarya sekmesindeki "Hava durumu" kartından şehir seçilir, konum izni istenmez (veri: Open-Meteo.com)
- **Ayrıntılı mod (isteğe bağlı):** Shizuku ile adaptör giriş voltajı, akımı, gücü ve verim

Derleme: `powershell -ExecutionPolicy Bypass -File .\build.ps1`
