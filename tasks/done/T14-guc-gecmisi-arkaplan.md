---
model: sonnet
max_turns: 25
---
# Güç geçmişi: arka plan ölçümü (2/3)

Amaç: Uygulama kapalı ve ekran sönükken de geçmişe düzenli nokta eklensin.

Kotlin yolu: `app/src/main/java/com/myg/poweranalyzer/`

## Dosyalar
- GecmisAlici.kt: yeni BroadcastReceiver
- Motor.kt: `anlik(ctx): Olcum?` hazır tek ölçüm; `canliWidgetAyarla` örnek ayar deseni; `Durum` sınıfı
- MainActivity.kt: `onStart` (satır 75) ve `CanliWidgetKarti` (satır ~371) altına anahtar
- app/src/main/AndroidManifest.xml: alıcı kaydı
- GucGecmisi.kt: `GucGecmisi.ekle(GecmisNokta)` hazır, yalnız kullan

## Yapılacak
- `AlarmManager.setAndAllowWhileIdle(ELAPSED_REALTIME_WAKEUP, 5 dk)`; her tetiklemede tek ölçüm yaz, sonrakini kur. Kesin alarm izni, ön plan servisi ve bildirim KULLANMA.
- Motor döngüsü zaten çalışıyorsa ölçüm yazma (çift nokta olmasın), yalnız sonraki alarmı kur.
- `BOOT_COMPLETED` ve `MY_PACKAGE_REPLACED` ile yeniden kur; uygulama açılınca kurulu değilse kur.
- `goAsync` gerekirse kullan; alıcı 5 sn içinde bitsin. PendingIntent `FLAG_IMMUTABLE`.
- Ayar: "Arka planda geçmiş tut", varsayılan açık. Kapatınca alarm iptal. Alt yazı: "5 dakikada bir ölçer. Telefon derin uykudayken aralık uzayabilir."

## Kabul
- Android 7.1 (API 25) ve Android 16'da çalışır, `NewApi` lint hatası yok.
- Alıcı `exported="false"`.

## Verify
`powershell -ExecutionPolicy Bypass -File build.ps1`


## Result (2026-12-31 01:24, sonnet)
Local build: build.ps1 ok

STATUS: SUCCESS
Files changed: `app/src/main/java/com/myg/poweranalyzer/GecmisAlici.kt` (yeni), `Motor.kt`, `MainActivity.kt`, `app/src/main/AndroidManifest.xml`
Build/Test: not run (`powershell -ExecutionPolicy Bypass -File build.ps1` komutuna izin verilmedi)
Remaining: derleme ve lint doğrulanmadı; arka plan alarmı, yeniden başlatma ve güncelleme davranışı Android 7.1 ve 16'da donanimda dogrulanmadi
