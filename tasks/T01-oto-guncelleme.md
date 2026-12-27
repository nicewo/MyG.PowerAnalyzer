model: sonnet
max_turns: 45
# T01 Uygulama içi otomatik güncelleme

GitHub Actions her `main` gönderiminde `build-<n>` etiketli Release açar; ekinde `myg-guc-analizi.apk` vardır, `versionCode = n`.

## Yapılacak
- Yeni dosya `Guncelleyici.kt`: `https://api.github.com/repos/nicewo/MyG.PowerAnalyzer/releases/latest` okunur (HttpURLConnection + org.json, yeni kitaplık yok). Etiketteki numara `versionCode`'dan büyükse güncelleme var.
- Açılışta en çok 6 saatte bir sessizce denetle. İnternet yoksa, 404 veya sınır hatasında kullanıcıyı rahatsız etme.
- Güncelleme varsa Canlı ekranın üstünde kart: sürüm, "Güncelle" düğmesi. Batarya sekmesinin altında kurulu sürüm ve "Güncellemeyi denetle".
- İndirme yalnızca https ve yalnızca `github.com` / `*.githubusercontent.com` (yönlendirmeler dahil). Dosya boyutu Release'teki `size` ile, varsa `digest` (sha256) ile karşılaştırılır; tutmazsa sil ve hata göster.
- İndirme `cacheDir` içine, ilerleme yüzdesi görünür. Kurulum `PackageInstaller` oturumu ile; Android'in kurulum onayı kullanıcıya gösterilir. "Bilinmeyen uygulama yükleme" izni yoksa ilgili ayar sayfası açılır.
- Uzun kayıt sürerken kurulum başlatma; "Önce kaydı bitir" yaz.
- Manifest: `INTERNET`, `REQUEST_INSTALL_PACKAGES`.
- Yerel derlemede (`versionCode` 1) güncelleme önerme: imza farklı olduğu için kurulmaz.
- Etiket ayrıştırma, sürüm karşılaştırma ve adres denetimi saf fonksiyon olsun, birim testi yaz.

Bitti sayılır: `build.ps1` 0 ile çıkar.
