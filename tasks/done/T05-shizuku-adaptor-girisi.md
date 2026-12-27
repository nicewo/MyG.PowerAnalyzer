model: opus
max_turns: 60
# T05 İsteğe bağlı ayrıntılı mod: adaptör giriş voltajı ve akımı (Shizuku, root yok)

Android bu değerleri normal uygulamaya vermez, adb/shell kullanıcısına verir. TECNO LK7k'da shell ile okunan gerçek örnek:
- `/sys/class/power_supply/primary_dvchg/uevent`: `POWER_SUPPLY_VOLTAGE_NOW=8485000` (µV), `POWER_SUPPLY_CURRENT_NOW=1762000` (µA) → adaptörden yaklaşık 15 W
- `/sys/class/power_supply/primary_chg/uevent`: `INPUT_CURRENT_LIMIT=2000000`, `CONSTANT_CHARGE_CURRENT_MAX=3225000`
- `/sys/class/power_supply/battery/uevent`: `CYCLE_COUNT`, `VOLTAGE_NOW`

## Yapılacak
- Shizuku UserService + AIDL. Servis yalnızca `/sys/class/power_supply/*/uevent` OKUR; komut çalıştırma veya yazma arayüzü açma.
- Shizuku yoksa ya da izin yoksa uygulama bugünkü gibi çalışsın.
- Canlı ekrana "Adaptör girişi" kartı: V, A, W ve verim (bataryaya giren / adaptörden çekilen).
- Değer mantıksızsa (0, negatif, >30 V, >12 A) gösterme. uevent ayrıştırıcısına yukarıdaki örnekle birim testi yaz.

Bitti sayılır: `build.ps1` 0 ile çıkar.


## Result (2026-12-27 19:50, opus)
Local build: build.ps1 ok

Shizuku üzerinden adaptör girişi okuma, "Adaptör girişi" kartı ve birim testleri yazıldı. `.\build.ps1` bu oturumda onay istediği için çalışmadı; kod henüz derlenmedi, testler koşmadı.
- **Servis:** AIDL arayüzünde parametresiz tek bir okuma metodu ve Shizuku'nun kapatma çağrısı var. Yol, komut veya yazma kabul etmez.
- **Shizuku yoksa veya izin yoksa:** okuma ayrı döngüde çalışır, ana ölçüm etkilenmez ve kart görünmez. İzin düğmesi Batarya sekmesine eklendi.
- **Kaynak seçimi:** yalnızca `primary_dvchg`, `usb`, `ac`, `wireless` ve `dc` okunur. Diğer kaynakların akımı batarya tarafına ait olabileceği için kullanılmaz.
- **Verim:** %0–100 aralığı dışında çıkarsa "–" gösterilir.
STATUS: SUCCESS
Files changed: `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/aidl/com/myg/poweranalyzer/IGucOkuyucu.aidl` (yeni), `AdaptorGirisi.kt` (yeni), `AdaptorOkuyucu.kt` (yeni), `GucOkuyucuServisi.kt` (yeni), `Motor.kt`, `Analiz.kt`, `MainActivity.kt`, `UeventTest.kt` (yeni), `README.md`
Build/Test: not run (`.\build.ps1` izin istedi; runner çalıştıracak)
Remaining: `build.ps1` 0 çıkışı doğrulanmadı. Yeni bağımlılıklar `dev.rikka.shizuku:api` ve `provider` 13.1.5 ilk derlemede indirilecek. Shizuku bağlantısı, izin akışı ve LK7k'daki canlı değerler: donanimda dogrulanmadi.
