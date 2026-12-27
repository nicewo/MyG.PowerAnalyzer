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
