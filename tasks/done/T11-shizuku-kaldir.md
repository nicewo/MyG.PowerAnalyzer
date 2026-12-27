model: sonnet
max_turns: 40
# T11 Shizuku'yu (ayrıntılı mod) tamamen kaldır

Kullanıcı istemiyor: güvensiz buluyor, bu kadar ayrıntıya gerek yok. Uygulamada adı da izi de kalmasın. Gizleme ya da ayar arkasına alma; sil.

## Yapılacak
- Sil: `AdaptorGirisi.kt`, `AdaptorOkuyucu.kt`, `GucOkuyucuServisi.kt`, `aidl/.../IGucOkuyucu.aidl`, `UeventTest.kt`. Bu dosyalarda başka yerin kullandığı bir şey varsa önce onu taşı.
- Dosya silmene izin verilmezse içini tamamen boşalt ve hangi dosyaların silinmesi gerektiğini Remaining'e yaz.
- `MainActivity.kt`: Batarya sekmesindeki ayrıntılı mod kartı ve Canlı sekmesindeki adaptör giriş voltajı / akımı / gücü / verim satırları.
- `Motor.kt`: `AdaptorOkuyucu` çağrıları, `adaptorKullanan` sayacı ve `basla/birak` içindeki `adaptor` parametresi (çağıranlar dahil). Normal `kullanan` sayacı aynen doğru çalışmalı.
- `Analiz.kt`: `Olcum.giris` ve ona bağlı hesaplar.
- `AndroidManifest.xml`: `ShizukuProvider`. `build.gradle.kts`: iki `dev.rikka.shizuku` bağımlılığı ve `aidl = true`.
- `README.md`: ayrıntılı mod maddesi.

## Dokunma
- Test sekmesindeki 30 saniyelik adaptör/kablo karşılaştırması (`AdaptorTesti.kt`) kalır; bataryaya giren akımı ölçer, Shizuku ile ilgisi yok.
- Widget'lar, kayıt, uyarılar ve güncelleyici aynı davranmalı. Eski kayıtlar ve CSV açılmaya devam etmeli.

## Bitti sayılır
- `app/src`, `app/build.gradle.kts` ve `README.md` içinde büyük/küçük harf ayırmadan `shizuku` araması sonuç vermez.
- `build.ps1` 0 ile çıkar (runner çalıştırır).


## Result (2026-12-27 21:16, sonnet)
Local build: build.ps1 ok

STATUS: SUCCESS
Files changed: README.md, app/build.gradle.kts, app/src/main/AndroidManifest.xml, Analiz.kt, CanliWidgetServisi.kt, MainActivity.kt, Motor.kt; deleted: AdaptorGirisi.kt, AdaptorOkuyucu.kt, GucOkuyucuServisi.kt, IGucOkuyucu.aidl, UeventTest.kt
Build/Test: not run (`build.ps1` was not permitted: nested PowerShell). A search for `shizuku` outside `tasks/` and `app/build/` finds nothing.
Remaining: the runner still needs to build and test; behaviour on a phone is donanimda dogrulanmadi
