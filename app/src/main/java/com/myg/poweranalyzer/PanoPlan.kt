package com.myg.poweranalyzer

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Widget ölçüsü, dp. */
data class Boyut(val genislik: Float, val yukseklik: Float)

/** Uzundan kısaya: yer daralınca önce gün, sonra ay adı kısalır. */
val TARIH_BICIMLERI = listOf("d MMMM EEEE", "d MMMM EEE", "d MMM EEE")

/** En uzun metinlerin genişliği, yazı boyutunun katı olarak. [tarih] sırası [TARIH_BICIMLERI] ile aynı. */
data class PanoOran(
    val saat: Float, val tarih: List<Float>,
    /** Kalın "-20°". */
    val derece: Float,
    /** "Şehir seç". */
    val sehir: Float,
    val watt: Float, val akim: Float,
    /** Dikey düzendeki tek satır: "-12,3 W · -999 mA". */
    val guc: Float,
    /** Bir satırın yüksekliği. */
    val satir: Float,
    /** Satırın üstünden yazının alt çizgisine. */
    val ust: Float,
)

/** Hava bölümünde ne var. Dikey düzende [SIMGE] ince yazılı küçük satırdır. */
enum class Orta { YOK, YAY, SIMGE, SEHIR }

/**
 * Yazı boyutları dp. [alt] tarih ve (yatayda) akım satırının boyutu. [olcek] gök çiziminin taslağa oranı, [hale] dp.
 * [taban] yatayda saatin alt çizgisinin, yazı bloğunun ortasından aşağı uzaklığı (dp).
 */
data class PanoPlan(
    val dikey: Boolean, val saat: Float, val alt: Float, val guc: Float, val tarih: String,
    val orta: Orta, val olcek: Float = 0f, val hale: Float = 0f, val taban: Float = 0f,
)

/** Dikey küçük satırdaki simgenin kenarı, satır yazısının katı. Satır yüksekliğini aşmamalı. */
const val SIMGE_ORANI = 1.1f

// pano_widget.xml ve pano_widget_dikey.xml içindeki boşluklarla aynı olmalı
private const val KENAR = 2f
private const val PAY = 0.98f

/** Yatayda sol ve sağ bloğun arasında en az bu kadar boşluk kalır. */
const val BLOK_ARA = 12f
private const val ORTA_ARA = 8f
private const val EN_KUCUK_OLCEK = 0.6f
private const val TASLAK_SAAT = 48f
private const val TASLAK_DP = 3f

private const val HALE = HALE_R / TASLAK_DP
const val YAY_EN_DP = 2 * (YAY_YARI_EN + HALE_R) / TASLAK_DP
const val YAY_BOY_DP = (YAY_BOY + 2 * HALE_R) / TASLAK_DP

/** Yaysız simge + derecenin 1 ölçekte genişliği, dp. */
fun simgeEnDp(derece: Float) = (SIMGE_EN + SIMGE_ARA + DERECE_BOY * derece) / TASLAK_DP

/** İki satır yüksekliğinde ve dar ise dikey. */
fun panoDikey(b: Boyut) = b.yukseklik >= 110 && b.genislik < 200

/** [sehir]: hava için şehir seçilmiş mi. */
fun panoPlan(b: Boyut, o: PanoOran, sehir: Boolean): PanoPlan {
    val en = (b.genislik - 2 * KENAR) * PAY
    val boy = (b.yukseklik - 2 * KENAR) / o.satir
    return if (panoDikey(b)) dikeyPlan(en, boy, o, sehir) else yatayPlan(b, en, boy, o, sehir)
}

private fun yatayPlan(b: Boyut, en: Float, boy: Float, o: PanoOran, sehir: Boolean): PanoPlan {
    val alt = min(15f, boy * 0.25f)
    val guc = min(24f, (boy - alt) * 0.6f)
    val saat = min(TASLAK_SAAT, boy - alt)
    val sag = max(guc * o.watt, alt * o.akim)
    fun kalan(n: Int) = en - sag - max(saat * o.saat, alt * o.tarih[n])
    // Saat tarihten genişse tarihi daha da kısaltmak yer açmaz
    val son = o.tarih.indices.first { kalan(it) >= kalan(o.tarih.lastIndex) }
    val taban = o.ust * saat - (saat + alt) * o.satir / 2
    fun plan(n: Int, orta: Orta, olcek: Float = 0f, hale: Float = 0f) =
        PanoPlan(false, saat, alt, guc, TARIH_BICIMLERI[n], orta, olcek, hale, taban)

    if (sehir) {
        val tam = saat / TASLAK_SAAT
        val enAz = min(tam, EN_KUCUK_OLCEK)
        fun yay(n: Int, k: Float): PanoPlan {
            // Hale widget'ın üst kenarında da kesilmemeli
            val ustBos = b.yukseklik / 2 + taban - YAY_BOY / TASLAK_DP * k
            return plan(n, Orta.YAY, k, min(HALE * k, ustBos))
        }
        o.tarih.indices.firstOrNull { kalan(it) >= YAY_EN_DP * tam }?.let { return yay(it, tam) }
        val k = min(tam, kalan(son) / YAY_EN_DP)
        if (k >= enAz) return yay(son, k)
        val s = min(tam, (kalan(son) - 2 * ORTA_ARA) / simgeEnDp(o.derece))
        if (s >= enAz) return plan(son, Orta.SIMGE, s)
    } else {
        o.tarih.indices.firstOrNull { kalan(it) >= alt * o.sehir + 2 * ORTA_ARA }?.let { return plan(it, Orta.SEHIR) }
    }
    if (kalan(son) >= BLOK_ARA) return plan(son, Orta.YOK)

    // Saat ve güç kesilmez, küçülür. Alt satır daralınca saat kalan yeri kullanır
    val bos = en - BLOK_ARA
    val k = min(1f, bos / (alt * o.tarih.last() + sag))
    return PanoPlan(false, min(saat, (bos - sag * k) / o.saat), alt * k, guc * k, TARIH_BICIMLERI.last(), Orta.YOK)
}

private fun dikeyPlan(en: Float, boy: Float, o: PanoOran, sehir: Boolean): PanoPlan {
    val alt0 = min(17f, boy * 0.14f)
    fun olcek(n: Int) = en / (alt0 * max(o.tarih[n], o.guc))
    val n = o.tarih.indices.firstOrNull { olcek(it) >= 1 } ?: o.tarih.lastIndex
    val alt = alt0 * min(1f, olcek(n))
    fun saat(satir: Int) = minOf(56f, boy - alt * satir, en / o.saat)
    if (sehir) {
        val s = saat(2)
        val k = minOf(1f, (boy - s - 2 * alt) * o.satir / YAY_BOY_DP, en / YAY_EN_DP)
        if (k >= EN_KUCUK_OLCEK) return PanoPlan(true, s, alt, alt, TARIH_BICIMLERI[n], Orta.YAY, k, HALE * k)
    }
    return PanoPlan(true, saat(3), alt, alt, TARIH_BICIMLERI[n], if (sehir) Orta.SIMGE else Orta.SEHIR)
}

/**
 * RemoteViews'taki bitmap'lerin toplamı ekranın 6 baytlık katını aşamaz (sistem sınırı); 4 baytta tutulur.
 * [adet] boyuttan her birinin çizim ölçeği; sığıyorsa 1.
 */
fun bitmapOlcegi(en: Float, boy: Float, adet: Int, ekranPx: Long): Float =
    min(1f, sqrt(ekranPx.toFloat() / adet.coerceAtLeast(1) / (en * boy).coerceAtLeast(1f)))
