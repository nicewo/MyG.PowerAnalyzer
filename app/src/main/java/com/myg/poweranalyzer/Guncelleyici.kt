package com.myg.poweranalyzer

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.provider.Settings
import androidx.core.content.edit
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.net.toUri
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest

private const val SON_SURUM = "https://api.github.com/repos/nicewo/MyG.PowerAnalyzer/releases/latest"
private const val APK_ADI = "myg-guc-analizi.apk"
private const val DENETIM_ARASI = 6 * 60 * 60 * 1000L

/** "build-42" → 42; başka her etiket null. */
fun surumCoz(etiket: String): Int? = Regex("build-(\\d+)").matchEntire(etiket)?.groupValues?.get(1)?.toIntOrNull()

/** versionCode 1 yerel derlemedir: imzası farklı olduğu için Release üstüne kurulamaz. */
fun guncellemeVarMi(uzak: Int, kurulu: Int) = kurulu > 1 && uzak > kurulu

/** İndirme ve her yönlendirme için: yalnızca https, yalnızca GitHub. */
fun adresUygun(adres: String): Boolean {
    val u = runCatching { URI(adres) }.getOrNull() ?: return false
    val host = u.host?.lowercase() ?: return false
    return u.scheme.equals("https", true) && u.userInfo == null && (u.port == -1 || u.port == 443) &&
        (host == "github.com" || host.endsWith(".githubusercontent.com"))
}

/** Saat geri alınmışsa da denetler. */
fun denetimZamani(son: Long, simdi: Long) = simdi < son || simdi - son >= DENETIM_ARASI

data class Surum(val no: Int, val adres: String, val boyut: Long, val ozet: String?)

data class GuncelDurum(
    val yeni: Surum? = null,
    /** null değilse indirme/hazırlık sürüyor. */
    val yuzde: Int? = null,
    val hata: String? = null,
    /** Elle denetimin sonucu. */
    val denetim: String? = null,
    /** Android'in kurulum onay ekranı; ekran öndeyken açılır. */
    val onay: Intent? = null,
)

@SuppressLint("StaticFieldLeak") // yalnızca applicationContext tutulur
object Guncelleyici {
    val durum = MutableStateFlow(GuncelDurum())
    private val kapsam = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var c: Context
    private val ayar by lazy { c.getSharedPreferences("guncelleme", Context.MODE_PRIVATE) }
    private var denetleniyor: Job? = null
    private var indirme: Job? = null

    fun kuruluSurum(ctx: Context) = PackageInfoCompat.getLongVersionCode(ctx.packageManager.getPackageInfo(ctx.packageName, 0)).toInt()

    /** Açılışta sessiz denetim ([elle] = false) ya da düğmeyle denetim. */
    @Synchronized fun denetle(ctx: Context, elle: Boolean = false) {
        c = ctx.applicationContext
        val kurulu = kuruluSurum(c)
        if (kurulu <= 1) {
            if (elle) durum.update { it.copy(denetim = "Yerel derleme: güncelleme denetlenmez.") }
            return
        }
        // Önceki denetimde bulunan sürüm, 6 saat dolmadan yeniden açılışta da görünsün
        if (durum.value.yeni == null) kayitli()?.takeIf { guncellemeVarMi(it.no, kurulu) }?.let { s -> durum.update { it.copy(yeni = s) } }
        if (denetleniyor?.isActive == true) return
        if (!elle && !denetimZamani(ayar.getLong("son", 0), System.currentTimeMillis())) return
        if (elle) durum.update { it.copy(denetim = "Denetleniyor…") }
        denetleniyor = kapsam.launch {
            val mesaj = try {
                val s = sonSurum()
                sakla(s)
                val yeni = s?.takeIf { guncellemeVarMi(it.no, kurulu) }
                durum.update { it.copy(yeni = yeni) }
                if (yeni != null) "Yeni sürüm 1.0.${yeni.no} var. Canlı sekmesinden güncelle." else "Uygulama güncel."
            } catch (e: Exception) {
                "Denetlenemedi. İnternet bağlantısını kontrol edip sonra yeniden dene."
            }
            if (elle) durum.update { it.copy(denetim = mesaj) }
        }
    }

    /** Yayın yoksa (404) null; ağ ya da sınır hatasında istisna. */
    private fun sonSurum(): Surum? {
        val b = URL(SON_SURUM).openConnection() as HttpURLConnection
        try {
            b.connectTimeout = 10_000; b.readTimeout = 15_000
            b.setRequestProperty("Accept", "application/vnd.github+json")
            b.setRequestProperty("User-Agent", "MyG-PowerAnalyzer")
            val kod = b.responseCode
            // Sunucu yanıt verdiyse (hata olsa da) 6 saat bekle; internetsizken sonraki açılışta yeniden dene
            ayar.edit { putLong("son", System.currentTimeMillis()) }
            if (kod == 404) return null
            if (kod != 200) throw IOException("HTTP $kod")
            val j = JSONObject(b.inputStream.bufferedReader().use { it.readText() })
            val no = surumCoz(j.getString("tag_name")) ?: return null
            val ekler = j.getJSONArray("assets")
            val ek = (0 until ekler.length()).map { ekler.getJSONObject(it) }.firstOrNull { it.getString("name") == APK_ADI } ?: return null
            return Surum(no, ek.getString("browser_download_url"), ek.getLong("size"), if (ek.isNull("digest")) null else ek.getString("digest"))
        } finally {
            b.disconnect()
        }
    }

    private fun sakla(s: Surum?) = ayar.edit {
        if (s == null) { remove("no"); remove("adres"); remove("boyut"); remove("ozet") }
        else { putInt("no", s.no); putString("adres", s.adres); putLong("boyut", s.boyut); putString("ozet", s.ozet) }
    }

    private fun kayitli(): Surum? {
        val adres = ayar.getString("adres", null) ?: return null
        return Surum(ayar.getInt("no", 0), adres, ayar.getLong("boyut", 0), ayar.getString("ozet", null))
    }

    /** "Güncelle" düğmesi: izin, indirme, doğrulama, kurulum oturumu. */
    @Synchronized fun guncelle(ctx: Context) {
        c = ctx.applicationContext
        val s = durum.value.yeni ?: return
        if (indirme?.isActive == true) return
        if (kayitSuruyor()) return
        // API 26 altında uygulama bazlı izin yok; sistem yükleyicisi kendisi sorar
        if (Build.VERSION.SDK_INT >= 26 && !c.packageManager.canRequestPackageInstalls()) {
            durum.update { it.copy(hata = "Bu uygulamaya yükleme izni ver, sonra yeniden Güncelle'ye bas.") }
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${c.packageName}".toUri()))
            return
        }
        durum.update { it.copy(yuzde = 0, hata = null, onay = null) }
        indirme = kapsam.launch {
            val dosya = File(c.cacheDir, "guncelleme.apk")
            try {
                indir(s, dosya)
                if (!kayitSuruyor()) kur(dosya)
            } catch (e: Exception) {
                durum.update { it.copy(hata = "Güncellenemedi: ${e.message ?: e.javaClass.simpleName}") }
            } finally {
                dosya.delete()
                durum.update { it.copy(yuzde = null) }
            }
        }
    }

    private fun kayitSuruyor(): Boolean {
        if (Motor.durum.value.kayit == null) return false
        durum.update { it.copy(hata = "Önce kaydı bitir") }
        return true
    }

    /** Yönlendirmeleri elle izler; her adres denetlenir. */
    private fun baglan(ilk: String): HttpURLConnection {
        var adres = ilk
        repeat(6) {
            if (!adresUygun(adres)) throw IOException("İzin verilmeyen adres")
            val b = URL(adres).openConnection() as HttpURLConnection
            b.instanceFollowRedirects = false
            b.connectTimeout = 10_000; b.readTimeout = 30_000
            b.setRequestProperty("User-Agent", "MyG-PowerAnalyzer")
            val kod = b.responseCode
            if (kod == 200) return b
            val hedef = b.getHeaderField("Location")
            b.disconnect()
            if (kod !in listOf(301, 302, 303, 307, 308) || hedef == null) throw IOException("HTTP $kod")
            adres = URL(URL(adres), hedef).toString()
        }
        throw IOException("Çok fazla yönlendirme")
    }

    private fun indir(s: Surum, dosya: File) {
        val ozet = MessageDigest.getInstance("SHA-256")
        var toplam = 0L
        val b = baglan(s.adres)
        try {
            b.inputStream.use { giris ->
                dosya.outputStream().use { cikis ->
                    val tampon = ByteArray(64 * 1024)
                    while (true) {
                        val n = giris.read(tampon)
                        if (n < 0) break
                        toplam += n
                        if (toplam > s.boyut) throw IOException("Dosya boyutu tutmuyor")
                        cikis.write(tampon, 0, n); ozet.update(tampon, 0, n)
                        val y = (toplam * 100 / s.boyut).toInt()
                        durum.update { it.copy(yuzde = y) }
                    }
                }
            }
        } finally {
            b.disconnect()
        }
        if (toplam != s.boyut) throw IOException("Dosya boyutu tutmuyor")
        val beklenen = s.ozet?.takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:") ?: return
        if (!ozet.digest().joinToString("") { "%02x".format(it) }.equals(beklenen, true)) throw IOException("Dosya özeti (sha256) tutmuyor")
    }

    private fun kur(dosya: File) {
        val yukleyici = c.packageManager.packageInstaller
        yukleyici.mySessions.forEach { runCatching { yukleyici.abandonSession(it.sessionId) } } // yarım kalanlar
        val p = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        p.setAppPackageName(c.packageName)
        val no = yukleyici.createSession(p)
        try {
            yukleyici.openSession(no).use { o ->
                o.openWrite(APK_ADI, 0, dosya.length()).use { cikis ->
                    dosya.inputStream().use { it.copyTo(cikis) }
                    o.fsync(cikis)
                }
                // Sistem sonucu bu niyete ekler, o yüzden MUTABLE (hedef açıkça belirtilmiş)
                val bayrak = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
                o.commit(PendingIntent.getBroadcast(c, no, Intent(c, KurulumAlicisi::class.java), bayrak).intentSender)
            }
        } catch (e: Exception) {
            runCatching { yukleyici.abandonSession(no) }
            throw e
        }
    }

    /** Onay ekranını açar; bu arada kayıt başladıysa açmaz. */
    fun onayla(ctx: Context, niyet: Intent) {
        durum.update { it.copy(onay = null) }
        if (kayitSuruyor()) return
        runCatching { ctx.startActivity(niyet) }.onFailure { durum.update { it.copy(hata = "Kurulum ekranı açılamadı.") } }
    }
}

class KurulumAlicisi : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION") val onay = i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                Guncelleyici.durum.update { it.copy(onay = onay) }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit
            PackageInstaller.STATUS_FAILURE_ABORTED -> Guncelleyici.durum.update { it.copy(hata = "Kurulum iptal edildi.") }
            else -> Guncelleyici.durum.update { it.copy(hata = "Kurulum başarısız: ${i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "bilinmeyen hata"}") }
        }
    }
}
