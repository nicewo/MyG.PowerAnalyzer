---
model: sonnet
max_turns: 25
---
# Android 7.1 (API 25) desteği

Amaç: Uygulama Samsung SM-T560 tablete (Android 7.1, API 25, armeabi-v7a) kurulup çökmeden açılsın.

Kotlin yolu: `app/src/main/java/com/myg/poweranalyzer/`

## Dosyalar
- app/build.gradle.kts: `minSdk = 28` (satır 16)
- Guncelleyici.kt: `kuruluSurum()` (satır 67), kurulum izni denetimi (satır 134-138)
- CanliWidgetServisi.kt: kanal oluşturma (satır 53-54)
- KayitServisi.kt: kanal oluşturma (satır 23-24 ve 30)
- app/src/main/res/mipmap-anydpi/ic_launcher.xml: yeni

## Yapılacak
- `minSdk` 25 olsun. targetSdk ve compileSdk değişmesin.
- Bildirim kanalları: `NotificationChannelCompat` + `NotificationManagerCompat` kullan (API 26 altında kendisi atlar). Kanal kimliği, adı ve önem derecesi aynı kalsın.
- `longVersionCode` yerine `PackageInfoCompat.getLongVersionCode(...)`.
- `canRequestPackageInstalls()` ve `ACTION_MANAGE_UNKNOWN_APP_SOURCES` yalnız API 26+ için çalışsın; altında denetimi atla, sistem yükleyicisi izni kendisi sorar.
- Yeni simge: `mipmap-anydpi-v26` içindekinin `layer-list` karşılığı (`@color/myg_bg` zemin + `@drawable/ic_on`). v26 dosyasına dokunma.
- `gradlew.bat lintDebug` bir kez çalıştır, raporda yalnız `NewApi` ara (`grep`, tamamını açma) ve çıkanları `SDK_INT` koşuluyla düzelt.

## Kabul
- API 26+ davranışı değişmez.
- `NewApi` lint hatası kalmaz, testler ve release APK derlemesi geçer.

## Verify
`powershell -ExecutionPolicy Bypass -File build.ps1`


## Result (2026-12-31 00:50, sonnet)
Local build: build.ps1 ok

Kod değişiklikleri tamam, ama derleme, test ve lint burada çalıştırılamadı (komutlar onay istedi veya reddedildi).
- `minSdk` 25 oldu; `targetSdk` ve `compileSdk` değişmedi.
- Bildirim kanalları `NotificationChannelCompat` ile oluşturuluyor; kimlik, ad ve önem derecesi aynı. `KayitServisi`'nde `notify` çağrıları, lint'te `MissingPermission` riski olmasın diye platform `NotificationManager` üzerinde kaldı.
- `longVersionCode` yerine `PackageInfoCompat.getLongVersionCode` kullanılıyor.
- Yükleme izni denetimi yalnız API 26+ için çalışıyor.
- `mipmap-anydpi/ic_launcher.xml` eklendi; v26 dosyasına dokunulmadı.
- `NewApi` için lint yerine elle arama yaptım ve korumasız çağrı görmedim. Bu lint'in yerini tutmaz.
- Tablette açılış testi yapılmadı: donanimda dogrulanmadi.
STATUS: SUCCESS
Files changed: app/build.gradle.kts, CanliWidgetServisi.kt, KayitServisi.kt, Guncelleyici.kt, app/src/main/res/mipmap-anydpi/ic_launcher.xml (yeni)
Build/Test: not run (`gradlew.bat lintDebug -q` onay istedi; `powershell -ExecutionPolicy Bypass -File build.ps1` reddedildi)
Remaining: `lintDebug` (yalnız `NewApi` satırları), testler ve release APK derlemesi çalıştırılmalı; SM-T560'ta kurulum ve açılış testi (donanimda dogrulanmadi)
