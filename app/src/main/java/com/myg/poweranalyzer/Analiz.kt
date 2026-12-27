package com.myg.poweranalyzer

import kotlin.math.abs
import kotlin.math.max

/** Android'den bağımsız hesaplar. Akım işareti: + bataryaya giriyor, - bataryadan çıkıyor. */
data class Olcum(
    val zaman: Long, val sayac: Long,
    val mA: Double?, val mV: Int, val seviye: Int, val sicaklik: Double,
    val takili: Boolean, val kaynak: String, val durum: String, val ekranAcik: Boolean,) {
    val watt: Double? get() = mA?.let { it * mV / 1_000_000.0 }
}

/**
 * Üreticiler akımı farklı birimde (µA / mA) ve farklı işaretle verir; ikisi de ölçümden öğrenilir.
 * Ekran açık bir telefon her zaman 20 mA'den fazla çektiği için 20000'i hiç geçmeyen değer mA'dir.
 *
 * İşaret iki kesin durumdan öğrenilir (+1 / -1, 0 = henüz bilinmiyor):
 * [sarjYonu] güçlü şarjdan: telefon tek başına bu kadar akım çekemez, akım bataryaya giriyordur.
 * [bosYonu] fişsizken: akım bataryadan çıkıyordur. İkisi aynıysa telefon yön vermiyordur, yön şarj durumundan alınır.
 * Zayıf USB şarjı kanıt sayılmaz; orada akım iki yöne de akabilir.
 */
class AkimCozucu(var enBuyukHam: Long = 0, var sarjYonu: Int = 0, var bosYonu: Int = 0) {
    private var fissiz = 0
    private var bosSira = 0
    private var sarjSira = 0

    /** Aynı işaret art arda kaç kez geldi (+/-). */
    private fun say(sira: Int, mA: Double) = if (mA > 0) maxOf(sira, 0) + 1 else minOf(sira, 0) - 1

    fun coz(ham: Long, takili: Boolean, sarjda: Boolean): Double {
        enBuyukHam = max(enBuyukHam, abs(ham))
        val mA = if (enBuyukHam < 20_000) ham.toDouble() else ham / 1000.0
        if (!takili) {
            sarjSira = 0
            // Sensör fiş çekildikten sonra bir süre eski şarj akımını verebilir: ilk 20 ölçüm kanıt sayılmaz
            if (++fissiz > 20 && abs(mA) > 20) {
                bosSira = say(bosSira, mA)
                if (abs(bosSira) >= 10) bosYonu = if (bosSira > 0) 1 else -1
            }
            return -abs(mA) // fişsiz telefon şarj olamaz
        }
        fissiz = 0; bosSira = 0
        if (sarjda && abs(mA) >= 1500) {
            sarjSira = say(sarjSira, mA)
            if (abs(sarjSira) >= 5) sarjYonu = if (sarjSira > 0) 1 else -1
        } else sarjSira = 0
        val yon = if (sarjYonu != 0) sarjYonu else -bosYonu
        val yonsuz = sarjYonu != 0 && sarjYonu == bosYonu
        // Yön bilinmiyor ya da yalnız fişsizden tahmin ediliyorsa şarj durumuna güvenilir
        if (sarjda && (yonsuz || sarjYonu == 0)) return abs(mA)
        return if (yonsuz) -abs(mA) else if (yon == 0) mA else mA * yon
    }
}

/** Yüzde geçişleri arasında akan mAh'ten gerçek kapasite tahmini. */
class KapasiteOlcer {
    private var ilk = -1
    private var basla = -1
    private var mAh = 0.0
    var fark = 0; private set
    var tahmin: Double? = null; private set

    fun sifirla() { ilk = -1; basla = -1; mAh = 0.0; fark = 0; tahmin = null }

    fun ekle(seviye: Int, dilimMah: Double) {
        if (ilk < 0) { ilk = seviye; return }
        if (basla < 0) { if (seviye != ilk) basla = seviye; return }
        mAh += dilimMah
        val f = abs(seviye - basla)
        if (f > fark) { fark = f; if (f >= 10) tahmin = abs(mAh) / f * 100 }
    }
}

data class UyariAyar(
    val hedefAcik: Boolean = false, val hedef: Int = 80,
    val sicaklikAcik: Boolean = false, val sicaklik: Int = 43,
    val bosalmaAcik: Boolean = false,
)

enum class Uyari { HEDEF, SICAKLIK, BOSALMA }

/** Her uyarıyı koşul başına bir kez verir; koşul bitince (veya uyarı kapatılınca) yeniden kurulur. */
class UyariKarari {
    private val bildirilen = mutableSetOf<Uyari>()
    private var bosalmaBasi: Long? = null
    private var sonSayac = 0L

    fun ekle(o: Olcum, a: UyariAyar): List<Uyari> {
        val yeni = mutableListOf<Uyari>()
        fun denetle(u: Uyari, kosul: Boolean) {
            if (!kosul) bildirilen -= u else if (bildirilen.add(u)) yeni += u
        }
        denetle(Uyari.HEDEF, a.hedefAcik && o.takili && o.seviye >= a.hedef)
        // 1 °C pay: sınırda oynayan sıcaklık aynı uyarıyı tekrar tekrar çaldırmasın
        val sinir = if (Uyari.SICAKLIK in bildirilen) a.sicaklik - 1 else a.sicaklik
        denetle(Uyari.SICAKLIK, a.sicaklikAcik && o.sicaklik >= sinir)
        // %100'de küçük eksi akım normal. Ölçüm arası açıldıysa (uyku) süre baştan sayılır.
        val bosaliyor = a.bosalmaAcik && o.takili && o.seviye < 100 && o.mA != null && o.mA < 0
        if (!bosaliyor) bosalmaBasi = null
        else if (bosalmaBasi == null || o.sayac - sonSayac > 10_000) bosalmaBasi = o.sayac
        sonSayac = o.sayac
        denetle(Uyari.BOSALMA, bosalmaBasi?.let { o.sayac - it >= 60_000 } == true)
        return yeni
    }
}

object Analiz {
    /** Bazı telefonlar şarj sayacını yanlış ölçekte verir (LK7k: 10 kat küçük). */
    fun sayacMah(sayacUah: Long, seviye: Int, tasarimMah: Int): Pair<Double, Int>? {
        if (sayacUah <= 0 || seviye < 3) return null
        val ham = sayacUah / 1000.0
        if (tasarimMah <= 0) return ham to 1
        val oran = tasarimMah * seviye / 100.0 / ham
        val kat = when { oran in 7.0..14.0 -> 10; oran in 700.0..1400.0 -> 1000; else -> 1 }
        return ham * kat to kat
    }

    /** Dakika. %80 sonrası akım düştüğü için yarı hız varsayılır. */
    fun dolumDk(seviye: Int, hedef: Int, mA: Double, kapasite: Int): Int? {
        if (mA < 50 || kapasite <= 0 || seviye >= hedef) return null
        val hizli = (minOf(hedef, 80) - seviye).coerceAtLeast(0)
        val yavas = (hedef - max(80, seviye)).coerceAtLeast(0)
        return ((hizli + yavas * 2) / 100.0 * kapasite / mA * 60).toInt()
    }

    fun bitisDk(seviye: Int, mA: Double, kapasite: Int): Int? =
        if (mA > -20 || kapasite <= 0) null else (seviye / 100.0 * kapasite / -mA * 60).toInt()

    fun hizAdi(w: Double) = when {
        w <= 0 -> "Şarj etmiyor"; w < 5 -> "Çok yavaş"; w < 10 -> "Normal"; w < 25 -> "Hızlı"; else -> "Çok hızlı"
    }

    fun teshis(o: Olcum, ortW: Double, enCokW: Int, isiDurumu: Int): List<String> {
        val s = mutableListOf<String>()
        if (!o.takili) {
            if (ortW < -4) s += "Tüketim yüksek (${(-ortW).tr(1)} W). Ekran parlaklığına ve arka plandaki uygulamalara bak."
        } else when {
            o.seviye >= 100 -> s += "Batarya dolu, akımın düşmesi normal."
            ortW < 0 -> s += "Fiş takılı ama batarya boşalıyor: kaynak, telefonun tüketimini karşılamıyor."
            o.sicaklik >= 42 -> s += "Batarya ${o.sicaklik.tr(1)} °C. Telefon ısı yüzünden şarjı kısıyor olabilir."
            o.seviye >= 80 -> s += "%80 üstünde şarj gücünün azalması normal."
            enCokW > 0 && ortW < enCokW * 0.4 ->
                s += "Telefonun sınırının ($enCokW W) çok altında. Kablo, adaptör veya şarj protokolü sınırlıyor olabilir."
            enCokW > 0 && ortW >= enCokW * 0.6 -> s += "Hızlı şarj tam çalışıyor."
        }
        if (isiDurumu >= 2) s += "Sistem ısı nedeniyle performansı kısıyor."
        return s
    }
}

private val TR = java.util.Locale.forLanguageTag("tr")
fun Double.tr(hane: Int): String = String.format(TR, "%.${hane}f", this)
/** Bazı telefonların model adı zaten üreticiyle başlar. */
fun telefonAdi(uretici: String, model: String) = if (model.startsWith(uretici, ignoreCase = true)) model else "$uretici $model"
fun sureYaz(dk: Int) = if (dk < 60) "$dk dk" else "${dk / 60} sa ${dk % 60} dk"
